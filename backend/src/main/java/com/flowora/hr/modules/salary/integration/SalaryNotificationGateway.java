package com.flowora.hr.modules.salary.integration;

import java.util.Map;

public interface SalaryNotificationGateway {
    void sendToCreatorAndPermissionHolders(String templateCode, Long batchId, Long creatorId,
                                           String permissionCode, Map<String, Object> variables,
                                           String requestId);
}
