package com.flowora.hr.modules.process.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.entity.ProcessHistory;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.mapper.ProcessHistoryMapper;
import com.flowora.hr.modules.process.service.ProcessCallbackEventApplicationService;
import com.flowora.hr.modules.transfer.dto.ApprovalResultCommand;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import com.flowora.hr.modules.transfer.vo.ApprovalContextVO;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

@Component
public class ProcessTransferCompletionEventAdapter {
    private static final Set<String> PROCESS_TYPES = Set.of(
            "ONBOARD_APPROVAL", "REGULAR_APPROVAL", "TRANSFER_APPROVAL", "RESIGN_APPROVAL");

    private final ProcessHistoryMapper historyMapper;
    private final TransferApprovalApplicationService transfers;
    private final ProcessCallbackEventApplicationService callbackEvents;

    public ProcessTransferCompletionEventAdapter(ProcessHistoryMapper historyMapper,
                                                 TransferApprovalApplicationService transfers,
                                                 ProcessCallbackEventApplicationService callbackEvents) {
        this.historyMapper = historyMapper;
        this.transfers = transfers;
        this.callbackEvents = callbackEvents;
    }

    public void consume(ProcessCallbackCompletedEvent event) {
        validate(event);
        ProcessHistory terminal = historyMapper.selectByInstanceId(event.processInstanceId()).stream()
                .filter(history -> Objects.equals(history.getToStatus(), event.result()))
                .reduce((first, last) -> last)
                .orElseThrow(() -> invalid("审批终态历史不存在"));
        ApprovalContextVO context = transfers.getApprovalContext(event.businessId());
        if (!Objects.equals(context.processId(), event.businessId())
                || !Objects.equals(context.processNo(), event.businessCode())) {
            throw invalid("审批事件与异动业务单据不匹配");
        }
        transfers.handleApprovalResult(new ApprovalResultCommand(
                event.processInstanceId(), event.businessId(), event.result(), event.occurredAt(),
                terminal.getOperatorUserId(), terminal.getTaskId(), context.dataVersion(), event.reason(),
                event.eventId()));
        callbackEvents.ack(event.eventId(), "flowora-transfer", "CONSUMED",
                null, null, event.eventId() + "-ack");
    }

    private void validate(ProcessCallbackCompletedEvent event) {
        if (event == null || !"EMP_FLOW".equals(event.businessModule())
                || !PROCESS_TYPES.contains(event.processType())
                || !"empFlowApprovalCallback".equals(event.callbackKey())
                || !Set.of("APPROVED", "REJECTED", "CANCELLED").contains(event.result())) {
            throw invalid("入转调离审批完成事件不合法");
        }
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_05_001, message);
    }
}
