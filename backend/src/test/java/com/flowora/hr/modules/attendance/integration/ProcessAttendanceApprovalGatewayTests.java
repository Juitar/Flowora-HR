package com.flowora.hr.modules.attendance.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ProcessAttendanceApprovalGatewayTests {
    @Test
    void passesLeaveDaysAsTypedRoutingContext() {
        ProcessApplicationService processes = mock(ProcessApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        when(identities.findByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 100L, "申请人")));
        when(processes.start(any(StartProcessCommand.class), any())).thenReturn(new ProcessDetailVO(
                "1000", "LEAVE_APPROVAL", "LEAVE-1", "请假申请", null, "申请人", "RUNNING", 0,
                null, null, null, null, List.of(), List.of()));
        ProcessAttendanceApprovalGateway gateway = new ProcessAttendanceApprovalGateway(processes, identities);

        var result = gateway.start(new AttendanceApprovalStartRequest(
                "LEAVE_APPROVAL", "ATTENDANCE", 1L, "LEAVE-1", "请假申请", 9L,
                "attendanceLeaveCallback", Map.of("leaveType", "ANNUAL", "duration", BigDecimal.valueOf(16)),
                "request-1", 1));

        ArgumentCaptor<StartProcessCommand> request = ArgumentCaptor.forClass(StartProcessCommand.class);
        verify(processes).start(request.capture(), any());
        assertThat(result.processInstanceId()).isEqualTo(1000L);
        assertThat(request.getValue().variables()).containsEntry("duration", BigDecimal.valueOf(16));
        assertThat(request.getValue().variables()).containsEntry("leaveType", "ANNUAL");
        assertThat(request.getValue().routingContext().leaveDurationDays()).isEqualByComparingTo("16");
    }
}
