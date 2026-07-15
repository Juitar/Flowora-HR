package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TransferNotificationAdapterTests {
    @Test
    void mapsTransferNotificationToThePublicNotificationContract() {
        NotificationApplicationService notifications = mock(NotificationApplicationService.class);
        TransferNotificationAdapter adapter = new TransferNotificationAdapter(notifications);

        adapter.send("ONBOARD_WELCOME", List.of(1001L), 9001L,
                Map.of("employeeNo", "E2026001", "attempt", 2), "welcome-9001");

        ArgumentCaptor<NotificationSendCommand> command =
                ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(command.capture());
        assertThat(command.getValue()).isEqualTo(new NotificationSendCommand(
                "welcome-9001", "ONBOARD_WELCOME", List.of(1001L),
                Map.of("employeeNo", "E2026001", "attempt", "2"),
                "EMPLOYEE_CHANGE", 9001L, "NORMAL"));
    }
}
