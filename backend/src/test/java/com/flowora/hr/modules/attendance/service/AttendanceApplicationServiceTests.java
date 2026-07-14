package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalGateway;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalStartResult;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceApplicationServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceApplicationServiceTests {
    @Test
    void freezesAnnualBalanceAndStartsDocumentedApproval() {
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        LeaveBalanceService balanceService = mock(LeaveBalanceService.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        doAnswer(invocation -> {
            LeaveRequest request = invocation.getArgument(0);
            request.setId(9L);
            return 1;
        }).when(leaveMapper).insert(any(LeaveRequest.class));
        AttendanceApprovalGateway gateway = mock(AttendanceApprovalGateway.class);
        when(gateway.start(any())).thenReturn(new AttendanceApprovalStartResult(99L, "RUNNING", 0));
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceApprovalGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(leaveMapper,
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), balanceService,
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), calendar, provider);

        LeaveRequest result = service.submitLeave(7L, 3L, new LeaveApplicationCommand("ANNUAL",
                LocalDateTime.of(2026, 7, 20, 9, 0), LocalDateTime.of(2026, 7, 20, 18, 0),
                new BigDecimal("8.00"), "年假", null, "req-1"));

        assertEquals("APPROVING", result.getApprovalStatus());
        assertEquals(99L, result.getProcessInstanceId());
        verify(balanceService).freeze(7L, "ANNUAL", 2026, new BigDecimal("8.00"));
        verify(gateway).start(any());
    }
}
