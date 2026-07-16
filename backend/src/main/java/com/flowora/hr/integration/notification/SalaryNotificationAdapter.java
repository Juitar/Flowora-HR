package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
import com.flowora.hr.modules.salary.integration.SalaryNotificationGateway;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;

@Component
public class SalaryNotificationAdapter implements SalaryNotificationGateway {
    private final NotificationApplicationService notifications;
    private final PermissionRecipientQueryService recipients;

    public SalaryNotificationAdapter(NotificationApplicationService notifications,
                                     PermissionRecipientQueryService recipients) {
        this.notifications = notifications;
        this.recipients = recipients;
    }

    @Override
    public void sendToCreatorAndPermissionHolders(String templateCode, Long batchId, Long creatorId,
                                                  String permissionCode, Map<String, Object> variables,
                                                  String requestId) {
        LinkedHashSet<Long> receiverUserIds = new LinkedHashSet<>();
        if (creatorId != null) receiverUserIds.add(creatorId);
        recipients.findByPermissionCode(permissionCode).stream()
                .map(PermissionRecipientAccount::userId)
                .filter(Objects::nonNull)
                .forEach(receiverUserIds::add);
        if (receiverUserIds.isEmpty()) return;

        notifications.send(new NotificationSendCommand(
                requestId,
                templateCode,
                receiverUserIds.stream().toList(),
                stringify(variables),
                "SALARY_BATCH",
                batchId,
                "NORMAL"));
    }

    private Map<String, String> stringify(Map<String, Object> variables) {
        Map<String, String> rendered = new LinkedHashMap<>();
        if (variables != null) {
            variables.forEach((key, value) -> rendered.put(key, Objects.toString(value, "")));
        }
        return rendered;
    }
}
