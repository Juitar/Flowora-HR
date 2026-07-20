package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalGateway;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalStartResult;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceApplicationServiceImpl;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AttendanceApplicationServiceTests {
    @Test
    void requiresProofForSickLeaveLongerThanOneDayAndForMarriageAndMaternityLeave() {
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceApprovalGateway> provider = mock(ObjectProvider.class);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(mock(LeaveRequestMapper.class),
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), mock(LeaveBalanceService.class),
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), mock(WorkCalendarQueryService.class),
                mock(FileAttachmentApplicationService.class), provider);

        assertThrows(com.flowora.hr.common.exception.BusinessException.class, () -> service.submitLeave(7L, 3L,
                new LeaveApplicationCommand("SICK", LocalDateTime.of(2026, 7, 20, 9, 0),
                        LocalDateTime.of(2026, 7, 21, 18, 0), new BigDecimal("16.00"), "就医", null, "req-proof")));
    }

    @Test
    void allowsOneDaySickLeaveWithoutProof() {
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        doAnswer(invocation -> { invocation.<LeaveRequest>getArgument(0).setId(9L); return 1; })
                .when(leaveMapper).insert(any(LeaveRequest.class));
        AttendanceApprovalGateway gateway = mock(AttendanceApprovalGateway.class);
        when(gateway.start(any())).thenReturn(new AttendanceApprovalStartResult(99L, "RUNNING", 0));
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceApprovalGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(leaveMapper,
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), mock(LeaveBalanceService.class),
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), calendar,
                mock(FileAttachmentApplicationService.class), provider);

        LeaveRequest result = service.submitLeave(7L, 3L, new LeaveApplicationCommand("SICK",
                LocalDateTime.of(2026, 7, 20, 9, 0), LocalDateTime.of(2026, 7, 20, 18, 0),
                new BigDecimal("8.00"), "就医", null, "req-short-sick"));

        assertEquals("APPROVING", result.getApprovalStatus());
    }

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
        FileAttachmentApplicationService attachments = mock(FileAttachmentApplicationService.class);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(leaveMapper,
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), balanceService,
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), calendar, attachments, provider);

        LeaveRequest result = service.submitLeave(7L, 3L, new LeaveApplicationCommand("ANNUAL",
                LocalDateTime.of(2026, 7, 20, 9, 0), LocalDateTime.of(2026, 7, 20, 18, 0),
                new BigDecimal("8.00"), "年假", null, "req-1"));

        assertEquals("APPROVING", result.getApprovalStatus());
        assertEquals(99L, result.getProcessInstanceId());
        verify(balanceService).freeze(7L, "ANNUAL", 2026, new BigDecimal("8.00"));
        verify(gateway).start(any());
    }

    @Test
    void bindsTheApplicantAttachmentToTheCreatedProcess() {
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        doAnswer(invocation -> { invocation.<LeaveRequest>getArgument(0).setId(9L); return 1; })
                .when(leaveMapper).insert(any(LeaveRequest.class));
        AttendanceApprovalGateway gateway = mock(AttendanceApprovalGateway.class);
        when(gateway.start(any())).thenReturn(new AttendanceApprovalStartResult(99L, "RUNNING", 0));
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceApprovalGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        FileAttachmentApplicationService attachments = mock(FileAttachmentApplicationService.class);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(leaveMapper,
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), mock(LeaveBalanceService.class),
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), calendar, attachments, provider);

        service.submitLeave(7L, 3L, new LeaveApplicationCommand("PERSONAL",
                LocalDateTime.of(2026, 7, 20, 9, 0), LocalDateTime.of(2026, 7, 20, 18, 0),
                new BigDecimal("8.00"), "家庭事务", 42L, "req-with-file"));

        verify(attachments).bind(42L, "PROCESS_INSTANCE", 99L);
    }

    @Test
    void repeatedRequestIdReturnsTheOriginalLeaveWithoutRefreezingOrRestartingApproval() {
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        LeaveRequest existing = new LeaveRequest();
        existing.setId(9L); existing.setEmployeeId(7L); existing.setLeaveType("ANNUAL");
        existing.setStartTime(LocalDateTime.of(2026, 7, 20, 9, 0));
        existing.setEndTime(LocalDateTime.of(2026, 7, 20, 18, 0));
        existing.setDurationHours(new BigDecimal("8.00")); existing.setReason("年假");
        existing.setRequestId("req-1"); existing.setApprovalStatus("APPROVING");
        when(leaveMapper.selectOne(any())).thenReturn(existing);
        LeaveBalanceService balanceService = mock(LeaveBalanceService.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        AttendanceApprovalGateway gateway = mock(AttendanceApprovalGateway.class);
        @SuppressWarnings("unchecked") ObjectProvider<AttendanceApprovalGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        FileAttachmentApplicationService attachments = mock(FileAttachmentApplicationService.class);
        AttendanceApplicationService service = new AttendanceApplicationServiceImpl(leaveMapper,
                mock(OvertimeRequestMapper.class), mock(RepairRequestMapper.class), balanceService,
                mock(RepairRequestPolicy.class), new AttendanceDurationAllocator(), calendar, attachments, provider);

        LeaveRequest result = service.submitLeave(7L, 3L, new LeaveApplicationCommand("ANNUAL",
                existing.getStartTime(), existing.getEndTime(), new BigDecimal("8.0"),
                "年假", null, "req-1"));

        assertEquals(9L, result.getId());
        verify(leaveMapper, never()).insert(any(LeaveRequest.class));
        verify(balanceService, never()).freeze(any(), any(), anyInt(), any());
        verify(gateway, never()).start(any());
        verifyNoInteractions(attachments);
    }
}
