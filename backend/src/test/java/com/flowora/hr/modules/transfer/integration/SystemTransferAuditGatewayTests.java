package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SystemTransferAuditGatewayTests {
    @Test
    void recordsTransferProcessThroughTheSystemAuditContract() {
        AuditService auditService = mock(AuditService.class);
        SystemTransferAuditGateway gateway = new SystemTransferAuditGateway(auditService);

        gateway.record("CREATE_TRANSFER", 120L, 300L, 900L, "创建调岗流程");

        ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditService).record(event.capture());
        assertThat(event.getValue()).isEqualTo(new AuditEvent(
                900L, "transfer", "CREATE_TRANSFER", "TRANSFER_PROCESS", 120L,
                null, null, "{\"summary\":\"创建调岗流程\"}", "SUCCESS", null));
    }

    @Test
    void usesEmployeeAsTheAuditBusinessWhenNoProcessExists() {
        AuditService auditService = mock(AuditService.class);
        SystemTransferAuditGateway gateway = new SystemTransferAuditGateway(auditService);

        gateway.record("CREATE_RESIGNATION_INTENT", null, 300L, 900L, "提交离职意向");

        ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditService).record(event.capture());
        assertThat(event.getValue().businessType()).isEqualTo("EMPLOYEE");
        assertThat(event.getValue().businessId()).isEqualTo(300L);
    }
}
