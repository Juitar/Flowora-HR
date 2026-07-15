package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceCallbackEventConsumption;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.mapper.AttendanceCallbackEventConsumptionMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.AttendanceLeaveOvertimeApprovalEventHandler;
import com.flowora.hr.modules.attendance.service.AttendanceSummaryRecalculationService;
import com.flowora.hr.modules.attendance.service.LeaveBalanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.Map;
import java.util.Set;

@Service
public class AttendanceLeaveOvertimeApprovalEventHandlerImpl
        implements AttendanceLeaveOvertimeApprovalEventHandler {
    private static final Map<String, String> RESULT_STATUS = Map.of(
            "APPROVED", "APPROVED", "REJECTED", "REJECTED",
            "CANCELLED", "CANCELED", "TERMINATED", "TERMINATED");
    private static final Set<String> BALANCE_TYPES = Set.of("ANNUAL", "COMP_TIME");

    private final AttendanceCallbackEventConsumptionMapper consumptionMapper;
    private final LeaveRequestMapper leaveMapper;
    private final OvertimeRequestMapper overtimeMapper;
    private final LeaveBalanceService balanceService;
    private final AttendanceSummaryRecalculationService recalculationService;

    public AttendanceLeaveOvertimeApprovalEventHandlerImpl(
            AttendanceCallbackEventConsumptionMapper consumptionMapper,
            LeaveRequestMapper leaveMapper, OvertimeRequestMapper overtimeMapper,
            LeaveBalanceService balanceService,
            AttendanceSummaryRecalculationService recalculationService) {
        this.consumptionMapper = consumptionMapper;
        this.leaveMapper = leaveMapper;
        this.overtimeMapper = overtimeMapper;
        this.balanceService = balanceService;
        this.recalculationService = recalculationService;
    }

    @Override
    @Transactional
    public boolean handle(AttendanceApprovalCompletedEvent event) {
        validateEnvelope(event);
        if (consumptionMapper.selectCount(new LambdaQueryWrapper<AttendanceCallbackEventConsumption>()
                .eq(AttendanceCallbackEventConsumption::getEventId, event.eventId())) > 0) return false;
        return "LEAVE_APPROVAL".equals(event.processType()) ? handleLeave(event) : handleOvertime(event);
    }

    private boolean handleLeave(AttendanceApprovalCompletedEvent event) {
        LeaveRequest request = leaveMapper.selectById(event.businessId());
        validateBusiness(event, request == null ? null : request.getProcessInstanceId(),
                request == null ? null : request.getBusinessCode(),
                request == null ? null : request.getApprovalStatus(), "请假");
        insertConsumption(event, "LEAVE");
        String target = RESULT_STATUS.get(event.result());
        request.setApprovalStatus(target);
        request.setApproveTime(event.occurredAt());
        if (leaveMapper.updateById(request) != 1) throw invalid("请假审批结果回写失败");
        if (BALANCE_TYPES.contains(request.getLeaveType())) {
            if ("APPROVED".equals(target)) {
                balanceService.approveFrozen(request.getEmployeeId(), request.getLeaveType(),
                        request.getStartTime().getYear(), request.getDurationHours());
            } else {
                balanceService.releaseFrozen(request.getEmployeeId(), request.getLeaveType(),
                        request.getStartTime().getYear(), request.getDurationHours());
            }
        }
        if ("APPROVED".equals(target)) {
            recalculationService.recalculateOrPend(event.eventId(), "LEAVE", request.getId(),
                    request.getEmployeeId(), request.getStartTime().toLocalDate(), request.getEndTime().toLocalDate());
        }
        return true;
    }

    private boolean handleOvertime(AttendanceApprovalCompletedEvent event) {
        OvertimeRequest request = overtimeMapper.selectById(event.businessId());
        validateBusiness(event, request == null ? null : request.getProcessInstanceId(),
                request == null ? null : request.getBusinessCode(),
                request == null ? null : request.getApprovalStatus(), "加班");
        insertConsumption(event, "OVERTIME");
        String target = RESULT_STATUS.get(event.result());
        request.setApprovalStatus(target);
        request.setApproveTime(event.occurredAt());
        if (overtimeMapper.updateById(request) != 1) throw invalid("加班审批结果回写失败");
        if ("APPROVED".equals(target)) {
            if ("COMP_TIME".equals(request.getConvertType())) {
                balanceService.grantCompTime(request.getEmployeeId(), request.getId(), request.getDurationHours(),
                        YearMonth.from(request.getStartTime()));
            }
            recalculationService.recalculateOrPend(event.eventId(), "OVERTIME", request.getId(),
                    request.getEmployeeId(), request.getStartTime().toLocalDate(), request.getEndTime().toLocalDate());
        }
        return true;
    }

    private void insertConsumption(AttendanceApprovalCompletedEvent event, String businessType) {
        AttendanceCallbackEventConsumption consumption = new AttendanceCallbackEventConsumption();
        consumption.setEventId(event.eventId());
        consumption.setProcessInstanceId(event.processInstanceId());
        consumption.setBusinessType(businessType);
        consumption.setBusinessId(event.businessId());
        consumption.setProcessedTime(event.occurredAt());
        consumptionMapper.insert(consumption);
    }

    private void validateEnvelope(AttendanceApprovalCompletedEvent event) {
        boolean leave = event != null && "LEAVE_APPROVAL".equals(event.processType())
                && "attendanceLeaveCallback".equals(event.callbackKey());
        boolean overtime = event != null && "OVERTIME_APPROVAL".equals(event.processType())
                && "attendanceOvertimeCallback".equals(event.callbackKey());
        if (event == null || event.eventId() == null || event.eventId().isBlank()
                || event.processInstanceId() == null || event.businessId() == null
                || event.businessCode() == null || event.occurredAt() == null
                || !"ATTENDANCE".equals(event.businessModule()) || !RESULT_STATUS.containsKey(event.result())
                || !leave && !overtime) {
            throw invalid("考勤审批完成事件不合法");
        }
    }

    private void validateBusiness(AttendanceApprovalCompletedEvent event, Long processInstanceId,
                                  String businessCode, String status, String type) {
        if (!event.processInstanceId().equals(processInstanceId) || !event.businessCode().equals(businessCode)) {
            throw invalid(type + "审批事件与业务申请不匹配");
        }
        if (!"APPROVING".equals(status)) throw invalid(type + "申请状态不允许消费审批结果");
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_005, message);
    }
}
