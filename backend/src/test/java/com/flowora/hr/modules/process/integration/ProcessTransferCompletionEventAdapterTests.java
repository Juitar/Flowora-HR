package com.flowora.hr.modules.process.integration;

import com.flowora.hr.modules.process.entity.ProcessHistory;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.mapper.ProcessHistoryMapper;
import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import com.flowora.hr.modules.transfer.dto.ApprovalResultCommand;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import com.flowora.hr.modules.transfer.vo.ApprovalContextVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ProcessTransferCompletionEventAdapterTests {
    @Test
    void mapsTerminalHistoryAndBusinessVersionIntoTransferCommand() {
        ProcessHistoryMapper histories = mock(ProcessHistoryMapper.class);
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        ProcessCallbackEventApplicationService callbacks = mock(ProcessCallbackEventApplicationService.class);
        ProcessHistory terminal = new ProcessHistory();
        terminal.setToStatus("APPROVED");
        terminal.setOperatorUserId(9L);
        terminal.setTaskId(30L);
        when(histories.selectByInstanceId(10L)).thenReturn(List.of(terminal));
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "TFR-20", "TRANSFER", 100L, null, null, 1L, 2L, 9L, 4));
        ProcessCallbackCompletedEvent event = new ProcessCallbackCompletedEvent(
                "event-1", 1, "approval-center", 10L, "TRANSFER_APPROVAL", "EMP_FLOW",
                20L, "TFR-20", "APPROVED", "empFlowApprovalCallback", "同意",
                LocalDateTime.of(2026, 7, 16, 10, 0));

        new ProcessTransferCompletionEventAdapter(histories, transfers, callbacks).consume(event);

        ArgumentCaptor<ApprovalResultCommand> command = ArgumentCaptor.forClass(ApprovalResultCommand.class);
        verify(transfers).handleApprovalResult(command.capture());
        assertThat(command.getValue().processInstanceId()).isEqualTo(10L);
        assertThat(command.getValue().processId()).isEqualTo(20L);
        assertThat(command.getValue().operatorId()).isEqualTo(9L);
        assertThat(command.getValue().taskId()).isEqualTo(30L);
        assertThat(command.getValue().version()).isEqualTo(4);
        assertThat(command.getValue().reason()).isEqualTo("同意");
        assertThat(command.getValue().requestId()).isEqualTo("event-1");
        verify(callbacks).ack("event-1", "flowora-transfer", "CONSUMED",
                null, null, "event-1-ack");
    }
}
