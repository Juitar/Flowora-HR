package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceQueryServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceQueryServiceTests {
    private final MonthlySummaryMapper monthlyMapper = mock(MonthlySummaryMapper.class);
    private final AttendanceQueryService service = new AttendanceQueryServiceImpl(
            mock(AttendanceRecordMapper.class), mock(LeaveRequestMapper.class),
            mock(LeaveBalanceMapper.class), monthlyMapper, mock(EmployeeShiftCalendarMapper.class));

    @Test
    void returnsOnlyTheRequestedEmployeesMonthlySummary() {
        MonthlySummary summary = new MonthlySummary();
        summary.setId(10L);
        summary.setEmployeeId(7L);
        summary.setSummaryMonth("2026-07");
        summary.setStatus("CONFIRMED");
        when(monthlyMapper.selectOne(any())).thenReturn(summary);

        var result = service.myMonthlySummary(7L, "2026-07");

        assertEquals(7L, result.employeeId());
        assertEquals("2026-07", result.summaryMonth());
        assertEquals("CONFIRMED", result.status());
    }

    @Test
    void rejectsMissingEmployeeContextForPersonalQueries() {
        assertThrows(BusinessException.class, () -> service.myMonthlySummary(null, "2026-07"));
        assertThrows(BusinessException.class, () -> service.myBalances(0L, 2026));
    }
}
