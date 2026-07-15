package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.transfer.integration.TransferNotificationGateway;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class TransferNotificationAdapter implements TransferNotificationGateway {
    private final NotificationApplicationService notifications;

    public TransferNotificationAdapter(NotificationApplicationService notifications) {
        this.notifications = notifications;
    }

    @Override
    public void send(String templateCode, Collection<Long> receiverUserIds, Long processId,
                     Map<String, Object> variables, String requestId) {
        Map<String, String> renderedVariables = new LinkedHashMap<>();
        if (variables != null) {
            variables.forEach((key, value) -> renderedVariables.put(key, Objects.toString(value, "")));
        }
        notifications.send(new NotificationSendCommand(
                requestId,
                templateCode,
                receiverUserIds == null ? List.of() : List.copyOf(receiverUserIds),
                renderedVariables,
                "EMPLOYEE_CHANGE",
                processId,
                "NORMAL"));
    }
}
