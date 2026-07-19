package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.impl.AiAttendanceReadFacadeImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiAttendanceReadFacadeTests {
    @Test
    void rejectsEmployeeOutsideTheResolvedAttendanceScope() {
        AttendanceQueryService queries = mock(AttendanceQueryService.class);
        AttendanceCurrentUserGateway user = mock(AttendanceCurrentUserGateway.class);
        when(user.resolveEmployeeScope("att:summary:review", List.of(9L))).thenReturn(List.of(7L));
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceCurrentUserGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(user);

        AiAttendanceReadFacade facade = new AiAttendanceReadFacadeImpl(queries, provider);

        assertThrows(BusinessException.class, () -> facade.employeeSummary(9L, "2026-07"));
    }
}
