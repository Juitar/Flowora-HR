package com.flowora.hr.modules.salary.integration;

import java.util.Map;
import java.util.Collection;

public interface SalaryNotificationGateway {
    void sendToCreatorAndPermissionHolders(String templateCode, Long batchId, Long creatorId,
                                           String permissionCode, Map<String, Object> variables,
                                           String requestId);

    void sendPayslipsPublished(Long batchId, Collection<PayslipPublishedRecipient> recipients);

    record PayslipPublishedRecipient(Long payslipId, Long employeeId, String salaryMonth) {
    }
}
