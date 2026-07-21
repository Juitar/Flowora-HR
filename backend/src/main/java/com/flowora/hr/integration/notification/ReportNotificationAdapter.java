package com.flowora.hr.integration.notification;

import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import com.flowora.hr.modules.notification.service.NotificationSendCommand;
import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
import com.flowora.hr.modules.report.integration.ReportNotificationGateway;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class ReportNotificationAdapter implements ReportNotificationGateway {
    private static final String HR_SPECIALIST = "HR_SPECIALIST";
    private static final String FINANCE_SPECIALIST = "FINANCE_SPECIALIST";

    private final NotificationApplicationService notifications;
    private final PermissionRecipientQueryService recipients;

    public ReportNotificationAdapter(NotificationApplicationService notifications,
                                     PermissionRecipientQueryService recipients) {
        this.notifications = notifications;
        this.recipients = recipients;
    }

    @Override
    public void send(String templateCode, Long recipientUserId, Map<String, Object> variables,
                     String requestId) {
        Objects.requireNonNull(recipientUserId, "报表通知接收人不能为空");
        notifications.send(new NotificationSendCommand(
                requestId,
                templateCode,
                List.of(recipientUserId),
                stringify(variables),
                "REPORT_EXPORT",
                longVariable(variables, "taskId"),
                "NORMAL"));
    }

    @Override
    public void sendDataQualityAlert(String templateCode, String summaryMonth, String dataDomain,
                                     int issueCount, Map<String, Object> variables, String requestId) {
        LinkedHashSet<Long> receiverUserIds = recipientIds(dataDomain);
        if (receiverUserIds.isEmpty()) return;

        Map<String, String> safeVariables = new LinkedHashMap<>();
        safeVariables.put("summaryMonth", Objects.toString(summaryMonth, ""));
        safeVariables.put("dataDomain", Objects.toString(dataDomain, ""));
        safeVariables.put("issueCount", String.valueOf(issueCount));
        if (variables != null && variables.get("linkUrl") != null) {
            safeVariables.put("linkUrl", Objects.toString(variables.get("linkUrl"), ""));
        }
        notifications.send(new NotificationSendCommand(
                requestId,
                templateCode,
                receiverUserIds.stream().toList(),
                safeVariables,
                "REPORT_DATA_QUALITY",
                null,
                "NORMAL"));
    }

    private LinkedHashSet<Long> recipientIds(String dataDomain) {
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        if ("ATTENDANCE".equals(dataDomain) || "EMPLOYEE".equals(dataDomain)) {
            addRoleUsers(userIds, HR_SPECIALIST);
            return userIds;
        }
        if ("SALARY".equals(dataDomain)) {
            addRoleUsers(userIds, HR_SPECIALIST);
            addRoleUsers(userIds, FINANCE_SPECIALIST);
            return userIds;
        }
        throw new IllegalArgumentException("报表数据域缺少已确认的告警接收人规则: " + dataDomain);
    }

    private void addRoleUsers(LinkedHashSet<Long> userIds, String roleCode) {
        recipients.findByRoleCode(roleCode).stream()
                .map(PermissionRecipientAccount::userId)
                .filter(Objects::nonNull)
                .forEach(userIds::add);
    }

    private Map<String, String> stringify(Map<String, Object> variables) {
        Map<String, String> rendered = new LinkedHashMap<>();
        if (variables != null) {
            variables.forEach((key, value) -> rendered.put(key, Objects.toString(value, "")));
        }
        return rendered;
    }

    private Long longVariable(Map<String, Object> variables, String name) {
        if (variables == null || variables.get(name) == null) return null;
        Object value = variables.get(name);
        if (value instanceof Number number) return number.longValue();
        return Long.valueOf(value.toString());
    }
}
