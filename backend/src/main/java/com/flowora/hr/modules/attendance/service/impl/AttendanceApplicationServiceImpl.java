package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.attendance.dto.OvertimeApplicationCommand;
import com.flowora.hr.modules.attendance.dto.RepairApplicationCommand;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalGateway;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalStartRequest;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalStartResult;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import com.flowora.hr.modules.attendance.service.AttendanceApplicationService;
import com.flowora.hr.modules.attendance.service.AttendanceDurationAllocator;
import com.flowora.hr.modules.attendance.service.LeaveBalanceService;
import com.flowora.hr.modules.attendance.service.RepairRequestPolicy;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class AttendanceApplicationServiceImpl implements AttendanceApplicationService {
    private static final Set<String> LEAVE_TYPES = Set.of(
            "ANNUAL", "SICK", "PERSONAL", "MARRIAGE", "MATERNITY", "BEREAVEMENT", "COMP_TIME");
    private static final Set<String> BALANCE_TYPES = Set.of("ANNUAL", "COMP_TIME");
    private static final Set<String> CONVERT_TYPES = Set.of("PAY", "COMP_TIME");
    private static final Set<String> CHECK_TYPES = Set.of("ON_DUTY", "OFF_DUTY");
    private static final DateTimeFormatter CODE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final LeaveRequestMapper leaveMapper;
    private final OvertimeRequestMapper overtimeMapper;
    private final RepairRequestMapper repairMapper;
    private final LeaveBalanceService balanceService;
    private final RepairRequestPolicy repairPolicy;
    private final AttendanceDurationAllocator durationAllocator;
    private final WorkCalendarQueryService calendarService;
    private final FileAttachmentApplicationService attachments;
    private final ObjectProvider<AttendanceApprovalGateway> approvalGatewayProvider;

    public AttendanceApplicationServiceImpl(LeaveRequestMapper leaveMapper,
                                            OvertimeRequestMapper overtimeMapper,
                                            RepairRequestMapper repairMapper,
                                            LeaveBalanceService balanceService,
                                            RepairRequestPolicy repairPolicy,
                                            AttendanceDurationAllocator durationAllocator,
                                            WorkCalendarQueryService calendarService,
                                            FileAttachmentApplicationService attachments,
                                            ObjectProvider<AttendanceApprovalGateway> approvalGatewayProvider) {
        this.leaveMapper = leaveMapper;
        this.overtimeMapper = overtimeMapper;
        this.repairMapper = repairMapper;
        this.balanceService = balanceService;
        this.repairPolicy = repairPolicy;
        this.durationAllocator = durationAllocator;
        this.calendarService = calendarService;
        this.attachments = attachments;
        this.approvalGatewayProvider = approvalGatewayProvider;
    }

    @Override
    @Transactional
    public LeaveRequest submitLeave(Long employeeId, Long applicantUserId, LeaveApplicationCommand command) {
        validateIdentity(employeeId, applicantUserId);
        if (command == null || !LEAVE_TYPES.contains(command.leaveType())
                || !validPeriod(command.startTime(), command.endTime(), command.durationHours())
                || invalidReason(command.reason()) || invalidRequestId(command.requestId())) {
            throw invalid("请假申请参数不合法");
        }
        if (requiresProof(command.leaveType(), command.durationHours()) && command.attachmentId() == null) {
            throw invalid("超过一天的病假、婚假和产假必须上传证明材料");
        }
        if (command.startTime().getYear() != command.endTime().getYear()) {
            throw invalid("V1 请假申请不能跨自然年度");
        }
        durationAllocator.allocateLeave(command.startTime(), command.endTime(), command.durationHours(),
                calendarService::isWorkday);
        LeaveRequest duplicate = leaveMapper.selectOne(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getRequestId, command.requestId()));
        if (duplicate != null) return duplicateLeave(duplicate, employeeId, command);
        if (leaveMapper.selectCount(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getEmployeeId, employeeId)
                .in(LeaveRequest::getApprovalStatus, "APPROVING", "APPROVED")
                .lt(LeaveRequest::getStartTime, command.endTime())
                .gt(LeaveRequest::getEndTime, command.startTime())) > 0) {
            throw invalid("请假时间与已有申请重叠");
        }
        LeaveRequest request = new LeaveRequest();
        request.setEmployeeId(employeeId);
        request.setLeaveType(command.leaveType());
        request.setStartTime(command.startTime());
        request.setEndTime(command.endTime());
        request.setDurationHours(money(command.durationHours()));
        request.setReason(command.reason().trim());
        request.setAttachmentId(command.attachmentId());
        request.setRequestId(command.requestId().trim());
        request.setBusinessCode(code("LEAVE"));
        request.setApprovalStatus("DRAFT");
        request.setIsDeleted(0);
        leaveMapper.insert(request);
        if (BALANCE_TYPES.contains(command.leaveType())) {
            balanceService.freeze(employeeId, command.leaveType(), command.startTime().getYear(),
                    command.durationHours());
        }
        AttendanceApprovalStartResult result = startApproval(new AttendanceApprovalStartRequest(
                "LEAVE_APPROVAL", "ATTENDANCE", request.getId(), request.getBusinessCode(), "请假申请",
                applicantUserId, "attendanceLeaveCallback",
                Map.of("duration", command.durationHours().divide(new BigDecimal("8"), 2, RoundingMode.HALF_UP),
                        "leaveType", command.leaveType()), command.requestId(), 1));
        request.setProcessInstanceId(result.processInstanceId());
        request.setApprovalStatus("APPROVING");
        request.setSubmitTime(LocalDateTime.now());
        leaveMapper.updateById(request);
        if (command.attachmentId() != null) {
            attachments.bind(command.attachmentId(), "PROCESS_INSTANCE", result.processInstanceId());
        }
        return request;
    }

    @Override
    @Transactional
    public OvertimeRequest submitOvertime(Long employeeId, Long applicantUserId,
                                          OvertimeApplicationCommand command) {
        validateIdentity(employeeId, applicantUserId);
        if (command == null || !CONVERT_TYPES.contains(command.convertType())
                || !validPeriod(command.startTime(), command.endTime(), command.durationHours())
                || invalidReason(command.reason()) || invalidRequestId(command.requestId())) {
            throw invalid("加班申请参数不合法");
        }
        BigDecimal elapsedHours = BigDecimal.valueOf(Duration.between(command.startTime(), command.endTime())
                .toMinutes()).divide(new BigDecimal("60"), 2, RoundingMode.DOWN);
        if (command.durationHours().compareTo(elapsedHours) > 0) {
            throw invalid("加班小时数不能超过申请起止时间跨度");
        }
        OvertimeRequest duplicate = overtimeMapper.selectOne(new LambdaQueryWrapper<OvertimeRequest>()
                .eq(OvertimeRequest::getRequestId, command.requestId()));
        if (duplicate != null) return duplicateOvertime(duplicate, employeeId, command);
        if (overtimeMapper.selectCount(new LambdaQueryWrapper<OvertimeRequest>()
                .eq(OvertimeRequest::getEmployeeId, employeeId)
                .in(OvertimeRequest::getApprovalStatus, "APPROVING", "APPROVED")
                .lt(OvertimeRequest::getStartTime, command.endTime())
                .gt(OvertimeRequest::getEndTime, command.startTime())) > 0) {
            throw invalid("加班时间与已有申请重叠");
        }
        OvertimeRequest request = new OvertimeRequest();
        request.setEmployeeId(employeeId);
        request.setStartTime(command.startTime());
        request.setEndTime(command.endTime());
        request.setDurationHours(money(command.durationHours()));
        request.setConvertType(command.convertType());
        request.setReason(command.reason().trim());
        request.setRequestId(command.requestId().trim());
        request.setBusinessCode(code("OT"));
        request.setApprovalStatus("DRAFT");
        request.setIsDeleted(0);
        overtimeMapper.insert(request);
        AttendanceApprovalStartResult result = startApproval(new AttendanceApprovalStartRequest(
                "OVERTIME_APPROVAL", "ATTENDANCE", request.getId(), request.getBusinessCode(), "加班申请",
                applicantUserId, "attendanceOvertimeCallback", Map.of(), command.requestId(), 1));
        request.setProcessInstanceId(result.processInstanceId());
        request.setApprovalStatus("APPROVING");
        request.setSubmitTime(LocalDateTime.now());
        overtimeMapper.updateById(request);
        return request;
    }

    @Override
    @Transactional
    public RepairRequest submitRepair(Long employeeId, Long applicantUserId, RepairApplicationCommand command) {
        validateIdentity(employeeId, applicantUserId);
        if (command == null || command.workDate() == null || command.repairTime() == null
                || !CHECK_TYPES.contains(command.checkType()) || invalidReason(command.reason())
                || invalidRequestId(command.requestId())
                || !command.repairTime().toLocalDate().equals(command.workDate())) {
            throw invalid("补卡申请参数不合法");
        }
        String repairMonth = YearMonth.from(command.workDate()).toString();
        RepairRequest duplicate = repairMapper.selectOne(new LambdaQueryWrapper<RepairRequest>()
                .eq(RepairRequest::getRequestId, command.requestId()));
        if (duplicate != null) return duplicateRepair(duplicate, employeeId, command);
        repairPolicy.validateCanSubmit(employeeId, repairMonth);
        RepairRequest request = new RepairRequest();
        request.setEmployeeId(employeeId);
        request.setWorkDate(command.workDate());
        request.setCheckType(command.checkType());
        request.setRepairTime(command.repairTime());
        request.setRepairMonth(repairMonth);
        request.setReason(command.reason().trim());
        request.setRequestId(command.requestId().trim());
        request.setBusinessCode(code("REPAIR"));
        request.setApprovalStatus("DRAFT");
        request.setIsDeleted(0);
        repairMapper.insert(request);
        AttendanceApprovalStartResult result = startApproval(new AttendanceApprovalStartRequest(
                "CHECKIN_FIX_APPROVAL", "ATTENDANCE", request.getId(), request.getBusinessCode(), "补卡申请",
                applicantUserId, "attendanceRepairCallback", Map.of(), command.requestId(), 1));
        request.setProcessInstanceId(result.processInstanceId());
        request.setApprovalStatus("APPROVING");
        request.setSubmitTime(LocalDateTime.now());
        repairMapper.updateById(request);
        return request;
    }

    private AttendanceApprovalStartResult startApproval(AttendanceApprovalStartRequest request) {
        AttendanceApprovalGateway gateway = approvalGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("审批中心创建流程契约尚未装配");
        AttendanceApprovalStartResult result = gateway.start(request);
        if (result == null || result.processInstanceId() == null || !"RUNNING".equals(result.status())) {
            throw new IllegalStateException("审批中心返回的流程实例不完整");
        }
        return result;
    }

    private LeaveRequest duplicateLeave(LeaveRequest existing, Long employeeId,
                                        LeaveApplicationCommand command) {
        if (!Objects.equals(existing.getEmployeeId(), employeeId)
                || !Objects.equals(existing.getLeaveType(), command.leaveType())
                || !Objects.equals(existing.getStartTime(), command.startTime())
                || !Objects.equals(existing.getEndTime(), command.endTime())
                || !same(existing.getDurationHours(), command.durationHours())
                || !Objects.equals(existing.getReason(), command.reason().trim())
                || !Objects.equals(existing.getAttachmentId(), command.attachmentId())) {
            throw invalid("请假申请 requestId 已被其他请求使用");
        }
        return existing;
    }

    private OvertimeRequest duplicateOvertime(OvertimeRequest existing, Long employeeId,
                                               OvertimeApplicationCommand command) {
        if (!Objects.equals(existing.getEmployeeId(), employeeId)
                || !Objects.equals(existing.getStartTime(), command.startTime())
                || !Objects.equals(existing.getEndTime(), command.endTime())
                || !same(existing.getDurationHours(), command.durationHours())
                || !Objects.equals(existing.getConvertType(), command.convertType())
                || !Objects.equals(existing.getReason(), command.reason().trim())) {
            throw invalid("加班申请 requestId 已被其他请求使用");
        }
        return existing;
    }

    private RepairRequest duplicateRepair(RepairRequest existing, Long employeeId,
                                           RepairApplicationCommand command) {
        if (!Objects.equals(existing.getEmployeeId(), employeeId)
                || !Objects.equals(existing.getWorkDate(), command.workDate())
                || !Objects.equals(existing.getCheckType(), command.checkType())
                || !Objects.equals(existing.getRepairTime(), command.repairTime())
                || !Objects.equals(existing.getReason(), command.reason().trim())) {
            throw invalid("补卡申请 requestId 已被其他请求使用");
        }
        return existing;
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private boolean validPeriod(LocalDateTime start, LocalDateTime end, BigDecimal hours) {
        return start != null && end != null && end.isAfter(start) && hours != null && hours.signum() > 0;
    }

    private boolean invalidReason(String value) {
        return value == null || value.isBlank() || value.length() > 500;
    }

    private boolean invalidRequestId(String value) {
        return value == null || value.isBlank() || value.length() > 64 || !value.equals(value.trim());
    }

    private boolean requiresProof(String leaveType, BigDecimal durationHours) {
        return ("SICK".equals(leaveType) && durationHours.compareTo(new BigDecimal("8")) > 0)
                || "MARRIAGE".equals(leaveType) || "MATERNITY".equals(leaveType);
    }

    private void validateIdentity(Long employeeId, Long userId) {
        if (employeeId == null || userId == null) throw invalid("当前登录用户未关联员工档案");
    }

    private String code(String prefix) {
        return prefix + CODE_TIME.format(LocalDateTime.now())
                + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_005, message);
    }
}
