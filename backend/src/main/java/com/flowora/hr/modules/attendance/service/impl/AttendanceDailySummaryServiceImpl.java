package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDailyResultCalculator;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceDurationAllocator;
import com.flowora.hr.modules.attendance.service.AttendanceRuleResolver;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceDailySummaryServiceImpl implements AttendanceDailySummaryService {
    private final AttendanceRecordMapper recordMapper;
    private final DailySummaryMapper dailySummaryMapper;
    private final LeaveRequestMapper leaveRequestMapper;
    private final OvertimeRequestMapper overtimeRequestMapper;
    private final WorkCalendarQueryService workCalendarQueryService;
    private final AttendanceRuleResolver attendanceRuleResolver;
    private final AttendanceDailyResultCalculator calculator;
    private final AttendanceDurationAllocator durationAllocator;

    public AttendanceDailySummaryServiceImpl(AttendanceRecordMapper recordMapper,
                                             DailySummaryMapper dailySummaryMapper,
                                             LeaveRequestMapper leaveRequestMapper,
                                             OvertimeRequestMapper overtimeRequestMapper,
                                             WorkCalendarQueryService workCalendarQueryService,
                                             AttendanceRuleResolver attendanceRuleResolver,
                                             AttendanceDailyResultCalculator calculator,
                                             AttendanceDurationAllocator durationAllocator) {
        this.recordMapper = recordMapper;
        this.dailySummaryMapper = dailySummaryMapper;
        this.leaveRequestMapper = leaveRequestMapper;
        this.overtimeRequestMapper = overtimeRequestMapper;
        this.workCalendarQueryService = workCalendarQueryService;
        this.attendanceRuleResolver = attendanceRuleResolver;
        this.calculator = calculator;
        this.durationAllocator = durationAllocator;
    }

    @Override
    @Transactional
    public DailySummary recalculate(Long employeeId, LocalDate workDate) {
        var rule = attendanceRuleResolver.resolve(employeeId, workDate);
        List<AttendanceRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getEmployeeId, employeeId)
                .eq(AttendanceRecord::getWorkDate, workDate));
        LocalDateTime onDuty = records.stream().filter(record -> "ON_DUTY".equals(record.getCheckType()))
                .map(AttendanceRecord::getCheckTime).findFirst().orElse(null);
        LocalDateTime offDuty = records.stream().filter(record -> "OFF_DUTY".equals(record.getCheckType()))
                .map(AttendanceRecord::getCheckTime).findFirst().orElse(null);
        var result = calculator.calculate(workCalendarQueryService.isWorkday(workDate), rule, onDuty, offDuty);
        BigDecimal leaveHours = approvedLeaveHours(employeeId, workDate);
        BigDecimal overtimeHours = approvedOvertimeHours(employeeId, workDate);
        DailySummary summary = dailySummaryMapper.selectOne(new LambdaQueryWrapper<DailySummary>()
                .eq(DailySummary::getEmployeeId, employeeId).eq(DailySummary::getWorkDate, workDate));
        if (summary == null) {
            summary = new DailySummary();
            summary.setEmployeeId(employeeId);
            summary.setWorkDate(workDate);
        }
        applyComputedFields(summary, result, leaveHours, overtimeHours, workDate);
        if (summary.getId() == null) {
            try {
                dailySummaryMapper.insert(summary);
            } catch (DuplicateKeyException e) {
                // 并发写入冲突：另一线程已插入该日报，重新查询后更新
                summary = dailySummaryMapper.selectOne(new LambdaQueryWrapper<DailySummary>()
                        .eq(DailySummary::getEmployeeId, employeeId)
                        .eq(DailySummary::getWorkDate, workDate));
                applyComputedFields(summary, result, leaveHours, overtimeHours, workDate);
                summary.setCalcTime(LocalDateTime.now());
                dailySummaryMapper.updateById(summary);
            }
        } else {
            dailySummaryMapper.updateById(summary);
        }
        return summary;
    }

    private void applyComputedFields(DailySummary summary,
                                     AttendanceDailyResultCalculator.DailyResult result,
                                     BigDecimal leaveHours, BigDecimal overtimeHours, LocalDate workDate) {
        summary.setOnDutyTime(result.onDutyTime());
        summary.setOffDutyTime(result.offDutyTime());
        boolean fullDayLeave = workCalendarQueryService.isWorkday(workDate)
                && leaveHours.compareTo(new BigDecimal("8.00")) >= 0;
        summary.setLateMinutes(fullDayLeave ? 0 : result.lateMinutes());
        summary.setEarlyLeaveMinutes(fullDayLeave ? 0 : result.earlyLeaveMinutes());
        summary.setAttendanceResult(fullDayLeave ? "LEAVE" : result.attendanceResult());
        BigDecimal absenceHours = "ABSENCE".equals(result.attendanceResult())
                ? new BigDecimal("8.00").subtract(leaveHours).max(BigDecimal.ZERO)
                : BigDecimal.ZERO.setScale(2);
        summary.setAbsenceHours(absenceHours.setScale(2));
        summary.setLeaveHours(leaveHours.setScale(2));
        summary.setOvertimeHours(overtimeHours.setScale(2));
        summary.setCalcTime(LocalDateTime.now());
    }

    private BigDecimal approvedLeaveHours(Long employeeId, LocalDate workDate) {
        LocalDateTime dayStart = workDate.atStartOfDay();
        LocalDateTime dayEnd = workDate.plusDays(1).atStartOfDay();
        return leaveRequestMapper.selectList(new LambdaQueryWrapper<LeaveRequest>()
                        .eq(LeaveRequest::getEmployeeId, employeeId)
                        .eq(LeaveRequest::getApprovalStatus, "APPROVED")
                        .lt(LeaveRequest::getStartTime, dayEnd)
                        .gt(LeaveRequest::getEndTime, dayStart))
                .stream()
                .map(request -> approvedLeaveHours(request, workDate))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal approvedLeaveHours(LeaveRequest request, LocalDate workDate) {
        try {
            return durationAllocator.allocateLeave(request.getStartTime(), request.getEndTime(),
                    request.getDurationHours(), workCalendarQueryService::isWorkday)
                    .getOrDefault(workDate, BigDecimal.ZERO);
        } catch (com.flowora.hr.common.exception.BusinessException exception) {
            if (!"请假时长超过起止区间内可分配的工作日时长".equals(exception.getMessage())) throw exception;
            // 工作日历在审批后被调整时，不让历史请假数据阻断排班保存；按当前有效工作日容量收敛。
            long workdays = request.getStartTime().toLocalDate().datesUntil(
                            request.getEndTime().toLocalDate().plusDays(1))
                    .filter(workCalendarQueryService::isWorkday).count();
            if (workdays == 0 || !workCalendarQueryService.isWorkday(workDate)) return BigDecimal.ZERO;
            BigDecimal capped = request.getDurationHours().min(new BigDecimal("8.00")
                    .multiply(BigDecimal.valueOf(workdays)));
            return durationAllocator.allocateLeave(request.getStartTime(), request.getEndTime(), capped,
                            workCalendarQueryService::isWorkday)
                    .getOrDefault(workDate, BigDecimal.ZERO);
        }
    }

    private BigDecimal approvedOvertimeHours(Long employeeId, LocalDate workDate) {
        LocalDateTime dayStart = workDate.atStartOfDay();
        LocalDateTime dayEnd = workDate.plusDays(1).atStartOfDay();
        return overtimeRequestMapper.selectList(new LambdaQueryWrapper<OvertimeRequest>()
                        .eq(OvertimeRequest::getEmployeeId, employeeId)
                        .eq(OvertimeRequest::getApprovalStatus, "APPROVED")
                        .lt(OvertimeRequest::getStartTime, dayEnd)
                        .gt(OvertimeRequest::getEndTime, dayStart))
                .stream()
                .map(request -> durationAllocator.allocateElapsed(request.getStartTime(), request.getEndTime(),
                                request.getDurationHours()).getOrDefault(workDate, BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
