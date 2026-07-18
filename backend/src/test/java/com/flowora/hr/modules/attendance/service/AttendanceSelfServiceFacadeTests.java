package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.impl.AttendanceSelfServiceFacadeImpl;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceSelfServiceFacadeTests {
    @Test
    void readsOnlyTheCurrentEmployeesMonthlySummary() {
        AttendanceQueryService queries = mock(AttendanceQueryService.class);
        AttendanceCurrentUserGateway currentUser = mock(AttendanceCurrentUserGateway.class);
        when(currentUser.currentEmployeeId()).thenReturn(7L);
        when(queries.myMonthlySummary(7L, "2026-07")).thenReturn(summary());

        var result = facade(queries, currentUser).queryMyMonthlySummary(YearMonth.of(2026, 7));

        assertEquals(new BigDecimal("22"), result.orElseThrow().workDays());
        assertEquals(new BigDecimal("3"), result.orElseThrow().overtimeHours());
        assertEquals("CONFIRMED", result.orElseThrow().status());
        verify(queries).myMonthlySummary(7L, "2026-07");
    }

    @Test
    void returnsEmptyWhenTheCurrentEmployeeHasNoMonthlySummary() {
        AttendanceQueryService queries = mock(AttendanceQueryService.class);
        AttendanceCurrentUserGateway currentUser = mock(AttendanceCurrentUserGateway.class);
        when(currentUser.currentEmployeeId()).thenReturn(7L);
        when(queries.myMonthlySummary(7L, "2026-07")).thenReturn(null);

        assertFalse(facade(queries, currentUser).queryMyMonthlySummary(YearMonth.of(2026, 7)).isPresent());
    }

    @Test
    void convertsTheExistingUnboundEmployeeForbiddenErrorToTheStableBusinessCode() {
        AttendanceQueryService queries = mock(AttendanceQueryService.class);
        AttendanceCurrentUserGateway currentUser = mock(AttendanceCurrentUserGateway.class);
        when(currentUser.currentEmployeeId()).thenThrow(new BusinessException(403, "当前账号未绑定员工档案", HttpStatus.FORBIDDEN));

        BusinessException error = assertThrows(BusinessException.class,
                () -> facade(queries, currentUser).queryMyMonthlySummary(YearMonth.of(2026, 7)));

        assertEquals(2_07_009, error.getCode());
        assertEquals(AttendanceSelfServiceFacadeImpl.EMPLOYEE_NOT_BOUND, error.getCode());
        assertEquals(HttpStatus.OK, error.getStatus());
    }

    private AttendanceSelfServiceFacade facade(AttendanceQueryService queries, AttendanceCurrentUserGateway currentUser) {
        ObjectProvider<AttendanceCurrentUserGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(currentUser);
        return new AttendanceSelfServiceFacadeImpl(queries, provider);
    }

    private MonthlySummaryView summary() {
        return new MonthlySummaryView(1L, 7L, "2026-07", new BigDecimal("22"), new BigDecimal("21"),
                1, 10, 0, 0, BigDecimal.ZERO, new BigDecimal("1"), BigDecimal.ONE, BigDecimal.ZERO,
                new BigDecimal("3"), BigDecimal.ZERO, new BigDecimal("3"), "CONFIRMED", null, null);
    }
}
