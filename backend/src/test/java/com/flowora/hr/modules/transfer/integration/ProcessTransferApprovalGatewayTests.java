package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessHistoryVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProcessTransferApprovalGatewayTests {
    @Test
    void startsApprovalThroughThePublicProcessApplicationService() {
        ProcessApplicationService processes = mock(ProcessApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 100L, "申请人")));
        when(processes.start(any(StartProcessCommand.class), any()))
                .thenReturn(detail("1000", "RUNNING", 3, null, List.of()));

        ProcessTransferApprovalGateway gateway = new ProcessTransferApprovalGateway(processes, identities, actor);
        ApprovalGateway.ApprovalStartResult result = gateway.start(new ApprovalGateway.ApprovalStartCommand(
                "TRANSFER_APPROVAL", "EMP_FLOW", 12L, "TFR20260716001", "张三调岗审批", 9L, 100L,
                "empFlowApprovalCallback", Map.of("employeeId", 20L, "transferType", "TRANSFER"),
                1, "request-1"));

        ArgumentCaptor<StartProcessCommand> request = ArgumentCaptor.forClass(StartProcessCommand.class);
        verify(processes).start(request.capture(), any());
        assertThat(request.getValue().businessModule()).isEqualTo("EMP_FLOW");
        assertThat(request.getValue().callbackKey()).isEqualTo("empFlowApprovalCallback");
        assertThat(request.getValue().variables()).containsEntry("transferType", "TRANSFER");
        assertThat(result.processInstanceId()).isEqualTo(1000L);
        assertThat(result.version()).isEqualTo(3);
    }

    @Test
    void runtimeMarksFirstTaskAsProcessedOnlyAfterADecision() {
        ProcessApplicationService processes = mock(ProcessApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(actor.userId()).thenReturn(9L);
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 100L, "申请人")));
        ProcessTaskVO currentTask = new ProcessTaskVO("2", "1000", "HR", "HR 审批", "调岗审批",
                "TRANSFER_APPROVAL", "申请人", LocalDateTime.now(), null, "PENDING", 0, List.of(), null);
        when(processes.detail(eq(1000L), any())).thenReturn(detail("1000", "RUNNING", 1, currentTask,
                List.of(new ProcessHistoryVO("1", "1", "SUBMIT", "申请人", null, null, "RUNNING", LocalDateTime.now()),
                        new ProcessHistoryVO("2", "1", "APPROVE", "原主管", null, null, "RUNNING", LocalDateTime.now()))));

        ApprovalGateway.ApprovalRuntime runtime = new ProcessTransferApprovalGateway(processes, identities, actor)
                .runtime(1000L);

        assertThat(runtime.currentNodeName()).isEqualTo("HR 审批");
        assertThat(runtime.firstTaskProcessed()).isTrue();
    }

    @Test
    void exposesTerminalApprovalStateAsTheFinalFlowNode() {
        ProcessApplicationService processes = mock(ProcessApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        TransferActorProvider actor = mock(TransferActorProvider.class);
        when(actor.userId()).thenReturn(9L);
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 100L, "申请人")));
        when(processes.detail(eq(1000L), any())).thenReturn(detail("1000", "APPROVED", 2, null,
                List.of(new ProcessHistoryVO("1", "1", "APPROVE", "HR", null, "RUNNING", "APPROVED", LocalDateTime.now()))));

        ProcessTransferApprovalGateway gateway = new ProcessTransferApprovalGateway(processes, identities, actor);

        assertThat(gateway.runtime(1000L).currentNodeName()).isEqualTo("完成");
        assertThat(gateway.timeline(1000L)).last().extracting("nodeName", "status")
                .containsExactly("完成", "APPROVED");
    }

    private ProcessDetailVO detail(String id, String status, int version, ProcessTaskVO task,
                                   List<ProcessHistoryVO> history) {
        return new ProcessDetailVO(id, "TRANSFER_APPROVAL", "EMP_FLOW:12", "调岗审批", null, "申请人",
                status, version, null, null, task, null, history, List.of());
    }
}
