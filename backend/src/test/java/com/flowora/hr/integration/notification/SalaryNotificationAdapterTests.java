package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryNotificationAdapterTests {
    @Test
    void sendsOnceToCreatorAndDistinctPermissionHolders() {
        NotificationApplicationService notifications = mock(NotificationApplicationService.class);
        PermissionRecipientQueryService recipients = mock(PermissionRecipientQueryService.class);
        when(recipients.findByPermissionCode("salary:batch:calculate")).thenReturn(List.of(
                new PermissionRecipientAccount(7L, null, null, "ACTIVE"),
                new PermissionRecipientAccount(8L, null, null, "ACTIVE")));
        SalaryNotificationAdapter adapter = new SalaryNotificationAdapter(notifications, recipients);

        adapter.sendToCreatorAndPermissionHolders("SALARY_BATCH_FAILED", 10L, 7L,
                "salary:batch:calculate", Map.of("batchId", 10L, "status", "BLOCKED"), "salary-10");

        ArgumentCaptor<NotificationSendCommand> command =
                ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(command.capture());
        assertThat(command.getValue()).isEqualTo(new NotificationSendCommand(
                "salary-10", "SALARY_BATCH_FAILED", List.of(7L, 8L),
                Map.of("batchId", "10", "status", "BLOCKED"),
                "SALARY_BATCH", 10L, "NORMAL"));
    }
}
