package com.flowora.hr.modules.transfer.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.transfer.dto.ApprovalResultCommand;
import com.flowora.hr.modules.transfer.entity.TransferProcess;
import com.flowora.hr.modules.transfer.enums.TransferStatus;
import com.flowora.hr.modules.transfer.mapper.TransferJobChangeMapper;
import com.flowora.hr.modules.transfer.mapper.TransferOnboardingMapper;
import com.flowora.hr.modules.transfer.mapper.TransferOperationRecordMapper;
import com.flowora.hr.modules.transfer.mapper.TransferProcessMapper;
import com.flowora.hr.modules.transfer.mapper.TransferRegularizationMapper;
import com.flowora.hr.modules.transfer.mapper.TransferResignationMapper;
import com.flowora.hr.modules.transfer.service.TransferEffectService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransferApprovalApplicationServiceImplTests {
    @Test
    void mapsCancelledApprovalToWithdrawnTransfer() {
        TransferProcessMapper processMapper = mock(TransferProcessMapper.class);
        TransferOperationRecordMapper operations = mock(TransferOperationRecordMapper.class);
        TransferProcess process = new TransferProcess();
        process.setId(20L);
        process.setProcessInstanceId(10L);
        process.setStatus(TransferStatus.PENDING_APPROVAL.code());
        process.setVersion(2);
        when(processMapper.selectForUpdate(20L)).thenReturn(process);
        when(processMapper.updateById(process)).thenReturn(1);
        when(operations.insert(any(com.flowora.hr.modules.transfer.entity.TransferOperationRecord.class)))
                .thenReturn(1);
        TransferApprovalApplicationServiceImpl service = new TransferApprovalApplicationServiceImpl(
                processMapper, mock(TransferOnboardingMapper.class), mock(TransferRegularizationMapper.class),
                mock(TransferJobChangeMapper.class), mock(TransferResignationMapper.class), operations,
                mock(TransferEffectService.class), new ObjectMapper());

        var result = service.handleApprovalResult(new ApprovalResultCommand(
                10L, 20L, "CANCELLED", LocalDateTime.now(), 9L, 30L, 2, "撤回", "event-1"));

        assertThat(result.status()).isEqualTo(TransferStatus.WITHDRAWN.code());
        verify(processMapper).updateById(process);
    }

    @Test
    void storesRejectionReasonFromCompletionEvent() {
        TransferProcessMapper processMapper = mock(TransferProcessMapper.class);
        TransferOperationRecordMapper operations = mock(TransferOperationRecordMapper.class);
        TransferProcess process = new TransferProcess();
        process.setId(20L);
        process.setProcessInstanceId(10L);
        process.setStatus(TransferStatus.PENDING_APPROVAL.code());
        process.setVersion(2);
        when(processMapper.selectForUpdate(20L)).thenReturn(process);
        when(processMapper.updateById(process)).thenReturn(1);
        when(operations.insert(any(com.flowora.hr.modules.transfer.entity.TransferOperationRecord.class)))
                .thenReturn(1);
        TransferApprovalApplicationServiceImpl service = new TransferApprovalApplicationServiceImpl(
                processMapper, mock(TransferOnboardingMapper.class), mock(TransferRegularizationMapper.class),
                mock(TransferJobChangeMapper.class), mock(TransferResignationMapper.class), operations,
                mock(TransferEffectService.class), new ObjectMapper());

        service.handleApprovalResult(new ApprovalResultCommand(
                10L, 20L, "REJECTED", LocalDateTime.now(), 9L, 30L, 2, "材料不完整", "event-2"));

        assertThat(process.getRejectReason()).isEqualTo("材料不完整");
        assertThat(process.getStatus()).isEqualTo(TransferStatus.REJECTED.code());
    }
}
