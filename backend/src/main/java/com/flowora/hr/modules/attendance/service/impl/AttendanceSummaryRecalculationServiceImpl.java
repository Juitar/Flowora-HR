package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.entity.SummaryRecalcPending;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.SummaryRecalcPendingMapper;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceSummaryRecalculationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class AttendanceSummaryRecalculationServiceImpl implements AttendanceSummaryRecalculationService {
    private final MonthlySummaryMapper monthlyMapper;
    private final SummaryRecalcPendingMapper pendingMapper;
    private final AttendanceDailySummaryService dailyService;
    private final AttendanceMonthlySummaryService monthlyService;

    public AttendanceSummaryRecalculationServiceImpl(MonthlySummaryMapper monthlyMapper,
                                                      SummaryRecalcPendingMapper pendingMapper,
                                                      AttendanceDailySummaryService dailyService,
                                                      AttendanceMonthlySummaryService monthlyService) {
        this.monthlyMapper = monthlyMapper;
        this.pendingMapper = pendingMapper;
        this.dailyService = dailyService;
        this.monthlyService = monthlyService;
    }

    @Override
    @Transactional
    public void recalculateOrPend(String eventId, String businessType, Long businessId, Long employeeId,
                                  LocalDate startDate, LocalDate endDate) {
        if (eventId == null || businessType == null || businessId == null || employeeId == null
                || startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BusinessException(2_07_005, "考勤汇总重算参数不完整");
        }
        YearMonth month = YearMonth.from(startDate);
        YearMonth lastMonth = YearMonth.from(endDate);
        while (!month.isAfter(lastMonth)) {
            LocalDate monthStart = month.atDay(1);
            LocalDate monthEnd = month.atEndOfMonth();
            LocalDate affectedStart = startDate.isAfter(monthStart) ? startDate : monthStart;
            LocalDate affectedEnd = endDate.isBefore(monthEnd) ? endDate : monthEnd;
            MonthlySummary summary = monthlyMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                    .eq(MonthlySummary::getEmployeeId, employeeId)
                    .eq(MonthlySummary::getSummaryMonth, month.toString()));
            if (summary != null && "LOCKED".equals(summary.getStatus())) {
                SummaryRecalcPending pending = new SummaryRecalcPending();
                pending.setEventId(eventId);
                pending.setBusinessType(businessType);
                pending.setBusinessId(businessId);
                pending.setEmployeeId(employeeId);
                pending.setSummaryMonth(month.toString());
                pending.setAffectedStartDate(affectedStart);
                pending.setAffectedEndDate(affectedEnd);
                pending.setReason("月报已被薪资批次锁定，待解除锁定后重算");
                pending.setStatus("PENDING");
                pending.setCreateTime(LocalDateTime.now());
                pendingMapper.insert(pending);
            } else {
                recalculateRange(employeeId, month, affectedStart, affectedEnd);
            }
            month = month.plusMonths(1);
        }
    }

    @Override
    @Transactional
    public void processPending(Long employeeId, String summaryMonth) {
        YearMonth month;
        try {
            month = YearMonth.parse(summaryMonth);
        } catch (RuntimeException exception) {
            throw new BusinessException(2_07_007, "待重算月报月份不合法");
        }
        List<SummaryRecalcPending> pendingItems = pendingMapper.selectList(
                new LambdaQueryWrapper<SummaryRecalcPending>()
                        .eq(SummaryRecalcPending::getEmployeeId, employeeId)
                        .eq(SummaryRecalcPending::getSummaryMonth, summaryMonth)
                        .eq(SummaryRecalcPending::getStatus, "PENDING")
                        .orderByAsc(SummaryRecalcPending::getId));
        if (pendingItems.isEmpty()) return;
        LocalDate start = pendingItems.stream().map(SummaryRecalcPending::getAffectedStartDate)
                .min(LocalDate::compareTo).orElseThrow();
        LocalDate end = pendingItems.stream().map(SummaryRecalcPending::getAffectedEndDate)
                .max(LocalDate::compareTo).orElseThrow();
        recalculateRange(employeeId, month, start, end);
        LocalDateTime now = LocalDateTime.now();
        for (SummaryRecalcPending pending : pendingItems) {
            pending.setStatus("RESOLVED");
            pending.setResolvedTime(now);
            pendingMapper.updateById(pending);
        }
    }

    private void recalculateRange(Long employeeId, YearMonth month, LocalDate start, LocalDate end) {
        start.datesUntil(end.plusDays(1)).forEach(date -> dailyService.recalculate(employeeId, date));
        monthlyService.generate(employeeId, month.toString());
    }
}
