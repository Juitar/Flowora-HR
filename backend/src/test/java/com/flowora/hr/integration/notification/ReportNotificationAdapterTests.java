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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportNotificationAdapterTests {
    @Test
    void sendsExportResultToTheRequester() {
        NotificationApplicationService notifications = mock(NotificationApplicationService.class);
        ReportNotificationAdapter adapter = new ReportNotificationAdapter(
                notifications, mock(PermissionRecipientQueryService.class));

        adapter.send("REPORT_EXPORT_DONE", 7L, Map.of("taskId", 10L, "status", "SUCCESS"),
                "report-10");

        ArgumentCaptor<NotificationSendCommand> command =
                ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(command.capture());
        assertThat(command.getValue()).isEqualTo(new NotificationSendCommand(
                "report-10", "REPORT_EXPORT_DONE", List.of(7L),
                Map.of("taskId", "10", "status", "SUCCESS"),
                "REPORT_EXPORT", 10L, "NORMAL"));
    }

    @Test
    void sendsSalaryQualityAlertsToDistinctHrAndFinanceUsersWithSafeVariablesOnly() {
        NotificationApplicationService notifications = mock(NotificationApplicationService.class);
        PermissionRecipientQueryService recipients = mock(PermissionRecipientQueryService.class);
        when(recipients.findByRoleCode("HR_SPECIALIST")).thenReturn(List.of(
                new PermissionRecipientAccount(7L, null, null, "ACTIVE")));
        when(recipients.findByRoleCode("FINANCE_SPECIALIST")).thenReturn(List.of(
                new PermissionRecipientAccount(7L, null, null, "ACTIVE"),
                new PermissionRecipientAccount(8L, null, null, "ACTIVE")));
        ReportNotificationAdapter adapter = new ReportNotificationAdapter(notifications, recipients);

        adapter.sendDataQualityAlert("REPORT_DATA_QUALITY_ALERT", "2026-07", "SALARY", 3,
                Map.of("linkUrl", "/reports/quality", "salaryAmount", "forbidden"), "quality-1");

        ArgumentCaptor<NotificationSendCommand> command =
                ArgumentCaptor.forClass(NotificationSendCommand.class);
        verify(notifications).send(command.capture());
        assertThat(command.getValue()).isEqualTo(new NotificationSendCommand(
                "quality-1", "REPORT_DATA_QUALITY_ALERT", List.of(7L, 8L),
                Map.of("summaryMonth", "2026-07", "dataDomain", "SALARY", "issueCount", "3",
                        "linkUrl", "/reports/quality"),
                "REPORT_DATA_QUALITY", null, "NORMAL"));
    }

    @Test
    void rejectsDataDomainWithoutAConfirmedRecipientRule() {
        ReportNotificationAdapter adapter = new ReportNotificationAdapter(
                mock(NotificationApplicationService.class), mock(PermissionRecipientQueryService.class));

        assertThatThrownBy(() -> adapter.sendDataQualityAlert("REPORT_DATA_QUALITY_ALERT",
                "2026-07", "REPORT", 1, Map.of(), "quality-2"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("缺少已确认的告警接收人规则");
    }
}
