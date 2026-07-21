package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDurationAllocator;
import com.flowora.hr.modules.attendance.service.AttendanceOverviewService;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import com.flowora.hr.modules.attendance.vo.AttendanceOverviewView;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceOverviewServiceImpl implements AttendanceOverviewService {
    private static final List<String> STATUS_ORDER =
            List.of("NORMAL", "LATE", "EARLY_LEAVE", "MIXED", "ABSENCE_HALF", "ABSENCE",
                    "MISSING_ON_DUTY", "MISSING_OFF_DUTY", "LEAVE", "FIELD");

    private final MonthlySummaryMapper monthlyMapper;
    private final DailySummaryMapper dailyMapper;
    private final LeaveRequestMapper leaveMapper;
    private final AttendanceDurationAllocator durationAllocator;
    private final WorkCalendarQueryService calendarService;

    public AttendanceOverviewServiceImpl(MonthlySummaryMapper monthlyMapper, DailySummaryMapper dailyMapper,
                                         LeaveRequestMapper leaveMapper, AttendanceDurationAllocator durationAllocator,
                                         WorkCalendarQueryService calendarService) {
        this.monthlyMapper = monthlyMapper;
        this.dailyMapper = dailyMapper;
        this.leaveMapper = leaveMapper;
        this.durationAllocator = durationAllocator;
        this.calendarService = calendarService;
    }

    @Override
    public AttendanceOverviewView overview(List<Long> employeeIds, String month) {
        YearMonth value = parseMonth(month);
        if (employeeIds == null || employeeIds.isEmpty()) return empty(value);
        List<MonthlySummary> monthly = monthlyMapper.selectList(new LambdaQueryWrapper<MonthlySummary>()
                .in(MonthlySummary::getEmployeeId, employeeIds)
                .eq(MonthlySummary::getSummaryMonth, value.toString()));
        LocalDate monthStart = value.atDay(1);
        LocalDate monthEnd = value.atEndOfMonth();
        List<DailySummary> daily = dailyMapper.selectList(new LambdaQueryWrapper<DailySummary>()
                .in(DailySummary::getEmployeeId, employeeIds)
                .ge(DailySummary::getWorkDate, monthStart)
                .le(DailySummary::getWorkDate, monthEnd)
                .orderByAsc(DailySummary::getWorkDate));
        List<LeaveRequest> approvedLeaves = leaveMapper.selectList(new LambdaQueryWrapper<LeaveRequest>()
                .in(LeaveRequest::getEmployeeId, employeeIds)
                .eq(LeaveRequest::getApprovalStatus, "APPROVED")
                .lt(LeaveRequest::getStartTime, monthEnd.plusDays(1).atStartOfDay())
                .gt(LeaveRequest::getEndTime, monthStart.atStartOfDay()));
        return new AttendanceOverviewView(value.toString(), monthly.size(),
                sum(monthly, Metric.ACTUAL_WORK), sumInt(monthly, Metric.LATE),
                sumInt(monthly, Metric.EARLY), sum(monthly, Metric.ABSENCE),
                sum(monthly, Metric.LEAVE), sum(monthly, Metric.OVERTIME),
                statusDistribution(daily), anomalyTrend(daily, value), leaveTypeDistribution(approvedLeaves, value));
    }

    private AttendanceOverviewView empty(YearMonth month) {
        return new AttendanceOverviewView(month.toString(), 0, BigDecimal.ZERO, 0, 0,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of(), trendDates(month).stream()
                .map(date -> new AttendanceOverviewView.DailyAnomalyValue(date.toString(), 0)).toList(), List.of());
    }

    private List<AttendanceOverviewView.StatusValue> statusDistribution(List<DailySummary> daily) {
        Map<String, Long> counts = new LinkedHashMap<>();
        STATUS_ORDER.forEach(status -> counts.put(status, 0L));
        daily.forEach(item -> counts.merge(item.getAttendanceResult() == null ? "UNKNOWN" : item.getAttendanceResult(), 1L, Long::sum));
        return counts.entrySet().stream().filter(entry -> entry.getValue() > 0)
                .map(entry -> new AttendanceOverviewView.StatusValue(entry.getKey(), entry.getValue())).toList();
    }

    private List<AttendanceOverviewView.DailyAnomalyValue> anomalyTrend(List<DailySummary> daily, YearMonth month) {
        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        trendDates(month).forEach(date -> counts.put(date, 0L));
        daily.stream().filter(item -> counts.containsKey(item.getWorkDate()) && isAnomaly(item.getAttendanceResult()))
                .forEach(item -> counts.merge(item.getWorkDate(), 1L, Long::sum));
        return counts.entrySet().stream()
                .map(entry -> new AttendanceOverviewView.DailyAnomalyValue(entry.getKey().toString(), entry.getValue()))
                .toList();
    }

    private List<AttendanceOverviewView.LeaveTypeValue> leaveTypeDistribution(List<LeaveRequest> leaves, YearMonth month) {
        Map<String, BigDecimal> hours = new LinkedHashMap<>();
        leaves.forEach(item -> durationAllocator.allocateLeave(item.getStartTime(), item.getEndTime(),
                        item.getDurationHours(), calendarService::isWorkday).forEach((date, allocatedHours) -> {
                    if (YearMonth.from(date).equals(month)) {
                        hours.merge(item.getLeaveType() == null ? "OTHER" : item.getLeaveType(), allocatedHours,
                                BigDecimal::add);
                    }
                }));
        return hours.entrySet().stream().map(entry -> new AttendanceOverviewView.LeaveTypeValue(
                entry.getKey(), entry.getValue())).toList();
    }

    private List<LocalDate> trendDates(YearMonth month) {
        LocalDate end = month.equals(YearMonth.now()) ? LocalDate.now() : month.atEndOfMonth();
        LocalDate start = end.minusDays(13).isBefore(month.atDay(1)) ? month.atDay(1) : end.minusDays(13);
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) dates.add(date);
        return dates;
    }

    private boolean isAnomaly(String result) {
        return "LATE".equals(result) || "EARLY_LEAVE".equals(result)
                || "MIXED".equals(result) || "ABSENCE_HALF".equals(result) || "ABSENCE".equals(result)
                || "MISSING_ON_DUTY".equals(result) || "MISSING_OFF_DUTY".equals(result);
    }

    private BigDecimal sum(List<MonthlySummary> values, Metric metric) {
        return values.stream().map(item -> decimal(item, metric)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private int sumInt(List<MonthlySummary> values, Metric metric) {
        return values.stream().mapToInt(item -> integer(item, metric)).sum();
    }

    private BigDecimal decimal(MonthlySummary item, Metric metric) {
        BigDecimal result = switch (metric) {
            case ACTUAL_WORK -> item.getActualWorkDays();
            case ABSENCE -> item.getAbsenceDays();
            case LEAVE -> item.getLeaveDays();
            case OVERTIME -> item.getOvertimeHours();
            default -> BigDecimal.ZERO;
        };
        return result == null ? BigDecimal.ZERO : result;
    }

    private int integer(MonthlySummary item, Metric metric) {
        Integer result = metric == Metric.LATE ? item.getLateCount() : item.getEarlyLeaveCount();
        return result == null ? 0 : result;
    }

    private YearMonth parseMonth(String month) {
        try { return YearMonth.parse(month); }
        catch (RuntimeException exception) { throw new BusinessException(2_07_005, "月份格式不合法"); }
    }

    private enum Metric { ACTUAL_WORK, LATE, EARLY, ABSENCE, LEAVE, OVERTIME }
}
