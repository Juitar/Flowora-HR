package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceOverviewServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceOverviewServiceTests {
    @Test
    void aggregatesOnlyBackendMonthlyAndDailySources() {
        MonthlySummaryMapper monthlyMapper = mock(MonthlySummaryMapper.class);
        DailySummaryMapper dailyMapper = mock(DailySummaryMapper.class);
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        MonthlySummary monthly = new MonthlySummary();
        monthly.setActualWorkDays(new BigDecimal("18.50"));
        monthly.setLateCount(2);
        monthly.setEarlyLeaveCount(1);
        monthly.setAbsenceDays(new BigDecimal("1.00"));
        monthly.setLeaveDays(new BigDecimal("2.00"));
        monthly.setOvertimeHours(new BigDecimal("4.50"));
        DailySummary normal = daily(LocalDate.of(2026, 7, 15), "NORMAL");
        DailySummary late = daily(LocalDate.of(2026, 7, 16), "LATE");
        when(monthlyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(monthly));
        when(dailyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(normal, late));

        var result = new AttendanceOverviewServiceImpl(monthlyMapper, dailyMapper, leaveMapper)
                .overview(List.of(7L), "2026-07");

        assertEquals(1, result.monthlyEmployeeCount());
        assertEquals(new BigDecimal("18.50"), result.actualWorkDays());
        assertEquals(2, result.statusDistribution().size());
        assertEquals(1L, result.anomalyTrend().stream()
                .filter(item -> "2026-07-16".equals(item.date()))
                .findFirst().orElseThrow().value());
    }

    private DailySummary daily(LocalDate date, String result) {
        DailySummary value = new DailySummary();
        value.setWorkDate(date);
        value.setAttendanceResult(result);
        return value;
    }
}
