package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;

@Service
public class AttendanceMonthlySummaryQueryServiceImpl implements AttendanceMonthlySummaryQueryService {
    private final MonthlySummaryMapper monthlySummaryMapper;

    public AttendanceMonthlySummaryQueryServiceImpl(MonthlySummaryMapper monthlySummaryMapper) {
        this.monthlySummaryMapper = monthlySummaryMapper;
    }

    @Override
    public List<ConfirmedMonthlySummary> queryConfirmed(ConfirmedMonthlySummaryQuery query) {
        validate(query);
        if (query.getEmployeeIds().isEmpty()) return List.of();
        return monthlySummaryMapper.selectList(new LambdaQueryWrapper<MonthlySummary>()
                        .in(MonthlySummary::getEmployeeId, query.getEmployeeIds())
                        .eq(MonthlySummary::getSummaryMonth, query.getSummaryMonth())
                        .in(MonthlySummary::getStatus, List.of("CONFIRMED", "LOCKED")))
                .stream()
                .map(this::toDto)
                .toList();
    }

    private void validate(ConfirmedMonthlySummaryQuery query) {
        if (query == null || query.getEmployeeIds() == null || query.getSummaryMonth() == null) {
            throw new BusinessException(2_07_005, "考勤月报查询条件不完整");
        }
        try {
            YearMonth.parse(query.getSummaryMonth());
        } catch (DateTimeParseException exception) {
            throw new BusinessException(2_07_005, "月份格式不合法");
        }
        if (query.getEmployeeIds().stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(query.getEmployeeIds()).size() != query.getEmployeeIds().size()) {
            throw new BusinessException(2_07_001, "员工范围不合法");
        }
    }

    private ConfirmedMonthlySummary toDto(MonthlySummary source) {
        return ConfirmedMonthlySummary.builder()
                .sourceId(source.getId())
                .employeeId(source.getEmployeeId())
                .summaryMonth(source.getSummaryMonth())
                .status(source.getStatus())
                .workDays(source.getWorkDays())
                .actualWorkDays(source.getActualWorkDays())
                .absenceDays(source.getAbsenceDays())
                .leaveDays(source.getLeaveDays())
                .paidLeaveDays(source.getPaidLeaveDays())
                .unpaidLeaveDays(source.getUnpaidLeaveDays())
                .overtimeHours(source.getOvertimeHours())
                .compTimeHours(source.getCompTimeHours())
                .payableOvertimeHours(source.getPayableOvertimeHours())
                .lateCount(source.getLateCount())
                .lateMinutes(source.getLateMinutes())
                .earlyLeaveCount(source.getEarlyLeaveCount())
                .earlyLeaveMinutes(source.getEarlyLeaveMinutes())
                .build();
    }
}
