package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttendanceMonthlySummaryQueryServiceImpl implements AttendanceMonthlySummaryQueryService {
    private final MonthlySummaryMapper monthlySummaryMapper;

    public AttendanceMonthlySummaryQueryServiceImpl(MonthlySummaryMapper monthlySummaryMapper) {
        this.monthlySummaryMapper = monthlySummaryMapper;
    }

    @Override
    public List<ConfirmedMonthlySummary> queryConfirmed(ConfirmedMonthlySummaryQuery query) {
        return monthlySummaryMapper.selectList(new LambdaQueryWrapper<MonthlySummary>()
                        .in(MonthlySummary::getEmployeeId, query.getEmployeeIds())
                        .eq(MonthlySummary::getSummaryMonth, query.getSummaryMonth())
                        .in(MonthlySummary::getStatus, List.of("CONFIRMED", "LOCKED")))
                .stream()
                .map(this::toDto)
                .toList();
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
