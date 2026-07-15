package com.flowora.hr.modules.transfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.entity.TransferProcess;
import com.flowora.hr.modules.transfer.enums.EffectStatus;
import com.flowora.hr.modules.transfer.enums.TransferStatus;
import com.flowora.hr.modules.transfer.integration.AccountLifecycleGateway;
import com.flowora.hr.modules.transfer.integration.AttendanceLifecycleGateway;
import com.flowora.hr.modules.transfer.integration.TransferNotificationGateway;
import com.flowora.hr.modules.transfer.mapper.*;
import com.flowora.hr.modules.transfer.service.impl.TransferEffectServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class TransferEffectServiceImplTest {
    @Test
    void marksRolledBackApprovalEffectAsApprovedForRetry() {
        TransferProcessMapper processMapper = mock(TransferProcessMapper.class);
        TransferProcess process = new TransferProcess();
        process.setId(1L);
        process.setStatus(TransferStatus.PENDING_APPROVAL.code());
        when(processMapper.selectForUpdate(1L)).thenReturn(process);

        TransferEffectServiceImpl service = new TransferEffectServiceImpl(
                mock(ObjectProvider.class), mock(EmployeeCryptoService.class), processMapper,
                mock(TransferOnboardingMapper.class), mock(TransferRegularizationMapper.class),
                mock(TransferJobChangeMapper.class), mock(TransferResignationMapper.class),
                mock(TransferEffectExecutionMapper.class), mock(TransferEventOutboxMapper.class),
                mock(EmployeeApplicationService.class), mock(EmployeeQueryService.class),
                mock(AccountLifecycleGateway.class), mock(AttendanceLifecycleGateway.class),
                mock(TransferNotificationGateway.class), mock(ObjectProvider.class), new ObjectMapper());

        service.markFailed(1L, new IllegalStateException("effect failed"));

        assertEquals(TransferStatus.APPROVED.code(), process.getStatus());
        assertEquals(EffectStatus.FAILED.name(), process.getEffectStatus());
        verify(processMapper).updateById(process);
    }
}
