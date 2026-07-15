package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDurationAllocator;
import com.flowora.hr.modules.attendance.service.AttendanceLeavePayPolicy;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class AttendanceMonthlySummaryServiceImpl implements AttendanceMonthlySummaryService {
    private final DailySummaryMapper dailySummaryMapper;
    private final MonthlySummaryMapper monthlySummaryMapper;
    private final LeaveRequestMapper leaveRequestMapper;
    private final OvertimeRequestMapper overtimeRequestMapper;
    private final WorkCalendarQueryService workCalendarQueryService;
    private final AttendanceDurationAllocator durationAllocator;
    private final AttendanceLeavePayPolicy leavePayPolicy;

    public AttendanceMonthlySummaryServiceImpl(DailySummaryMapper dailySummaryMapper,
                                               MonthlySummaryMapper monthlySummaryMapper,
                                               LeaveRequestMapper leaveRequestMapper,
                                               OvertimeRequestMapper overtimeRequestMapper,
                                               WorkCalendarQueryService workCalendarQueryService,
                                               AttendanceDurationAllocator durationAllocator,
                                               AttendanceLeavePayPolicy leavePayPolicy) {
        this.dailySummaryMapper = dailySummaryMapper;
        this.monthlySummaryMapper = monthlySummaryMapper;
        this.leaveRequestMapper = leaveRequestMapper;
        this.overtimeRequestMapper = overtimeRequestMapper;
        this.workCalendarQueryService = workCalendarQueryService;
        this.durationAllocator = durationAllocator;
        this.leavePayPolicy = leavePayPolicy;
    }

    @Override
    @Transactional
    public MonthlySummary generate(Long employeeId, String summaryMonth) {
        YearMonth month = YearMonth.parse(summaryMonth);
        MonthlySummary summary = monthlySummaryMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, employeeId).eq(MonthlySummary::getSummaryMonth, summaryMonth));
        if (summary != null && "LOCKED".equals(summary.getStatus())) {
            throw new BusinessException(2_07_007, "已锁定月报不能重算");
        }
        LocalDate start = month.atDay(1);
        LocalDate endExclusive = month.plusMonths(1).atDay(1);
        List<DailySummary> daily = dailySummaryMapper.selectList(new LambdaQueryWrapper<DailySummary>()
                .eq(DailySummary::getEmployeeId, employeeId)
                .ge(DailySummary::getWorkDate, start)
                .lt(DailySummary::getWorkDate, endExclusive));
        List<LeaveRequest> leaves = approvedLeaves(employeeId, start, endExclusive);
        List<OvertimeRequest> overtime = approvedOvertime(employeeId, start, endExclusive);
        BigDecimal paidLeaveHours = sumLeaveHours(leaves, start, endExclusive, true);
        BigDecimal unpaidLeaveHours = sumLeaveHours(leaves, start, endExclusive, false);
        BigDecimal compTimeHours = sumOvertimeHours(overtime, start, endExclusive, "COMP_TIME");
        BigDecimal payableOvertimeHours = sumOvertimeHours(overtime, start, endExclusive, "PAY");
        if (summary == null) {
            summary = new MonthlySummary();
            summary.setEmployeeId(employeeId);
            summary.setSummaryMonth(summaryMonth);
        }
        summary.setWorkDays(BigDecimal.valueOf(countWorkdays(month)));
        summary.setActualWorkDays(BigDecimal.valueOf(daily.stream().filter(item -> isActualWork(item.getAttendanceResult())).count()));
        summary.setLateCount((int) daily.stream().filter(item -> "LATE".equals(item.getAttendanceResult()) || "MIXED".equals(item.getAttendanceResult())).count());
        summary.setLateMinutes(daily.stream().mapToInt(DailySummary::getLateMinutes).sum());
        summary.setEarlyLeaveCount((int) daily.stream().filter(item -> "EARLY_LEAVE".equals(item.getAttendanceResult()) || "MIXED".equals(item.getAttendanceResult())).count());
        summary.setEarlyLeaveMinutes(daily.stream().mapToInt(DailySummary::getEarlyLeaveMinutes).sum());
        summary.setAbsenceDays(toDays(daily.stream().map(DailySummary::getAbsenceHours)
                .filter(value -> value != null).reduce(BigDecimal.ZERO, BigDecimal::add)));
        summary.setLeaveDays(toDays(paidLeaveHours.add(unpaidLeaveHours)));
        summary.setPaidLeaveDays(toDays(paidLeaveHours));
        summary.setUnpaidLeaveDays(toDays(unpaidLeaveHours));
        summary.setOvertimeHours(compTimeHours.add(payableOvertimeHours).setScale(2, RoundingMode.HALF_UP));
        summary.setCompTimeHours(compTimeHours.setScale(2, RoundingMode.HALF_UP));
        summary.setPayableOvertimeHours(payableOvertimeHours.setScale(2, RoundingMode.HALF_UP));
        summary.setStatus("GENERATED");
        summary.setReviewerId(null);
        summary.setReviewTime(null);
        if (summary.getId() == null) {
            monthlySummaryMapper.insert(summary);
        } else {
            monthlySummaryMapper.updateById(summary);
        }
        return summary;
    }

    private long countWorkdays(YearMonth month) {
        return month.atDay(1).datesUntil(month.plusMonths(1).atDay(1))
                .filter(workCalendarQueryService::isWorkday)
                .count();
    }

    private boolean isActualWork(String attendanceResult) {
        return "NORMAL".equals(attendanceResult) || "LATE".equals(attendanceResult)
                || "EARLY_LEAVE".equals(attendanceResult) || "MIXED".equals(attendanceResult)
                || "FIELD".equals(attendanceResult);
    }

    private List<LeaveRequest> approvedLeaves(Long employeeId, LocalDate start, LocalDate endExclusive) {
        return leaveRequestMapper.selectList(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getEmployeeId, employeeId)
                .eq(LeaveRequest::getApprovalStatus, "APPROVED")
                .lt(LeaveRequest::getStartTime, endExclusive.atStartOfDay())
                .gt(LeaveRequest::getEndTime, start.atStartOfDay()));
    }

    private List<OvertimeRequest> approvedOvertime(Long employeeId, LocalDate start, LocalDate endExclusive) {
        return overtimeRequestMapper.selectList(new LambdaQueryWrapper<OvertimeRequest>()
                .eq(OvertimeRequest::getEmployeeId, employeeId)
                .eq(OvertimeRequest::getApprovalStatus, "APPROVED")
                .lt(OvertimeRequest::getStartTime, endExclusive.atStartOfDay())
                .gt(OvertimeRequest::getEndTime, start.atStartOfDay()));
    }

    private BigDecimal sumLeaveHours(List<LeaveRequest> requests, LocalDate start, LocalDate endExclusive,
                                     boolean paid) {
        return requests.stream()
                .filter(request -> leavePayPolicy.isPaid(request.getLeaveType()) == paid)
                .map(request -> durationAllocator.allocateLeave(request.getStartTime(), request.getEndTime(),
                        request.getDurationHours(), workCalendarQueryService::isWorkday))
                .flatMap(allocation -> allocation.entrySet().stream())
                .filter(entry -> !entry.getKey().isBefore(start) && entry.getKey().isBefore(endExclusive))
                .map(java.util.Map.Entry::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumOvertimeHours(List<OvertimeRequest> requests, LocalDate start,
                                        LocalDate endExclusive, String convertType) {
        return requests.stream()
                .filter(request -> convertType.equals(request.getConvertType()))
                .map(request -> durationAllocator.allocateElapsed(request.getStartTime(), request.getEndTime(),
                        request.getDurationHours()))
                .flatMap(allocation -> allocation.entrySet().stream())
                .filter(entry -> !entry.getKey().isBefore(start) && entry.getKey().isBefore(endExclusive))
                .map(java.util.Map.Entry::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal toDays(BigDecimal hours) {
        return hours.divide(new BigDecimal("8.00"), 2, RoundingMode.HALF_UP);
    }
}
