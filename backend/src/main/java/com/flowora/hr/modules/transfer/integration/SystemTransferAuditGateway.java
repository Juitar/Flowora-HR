package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import org.springframework.stereotype.Component;

@Component
public class SystemTransferAuditGateway implements TransferAuditGateway {
    private final AuditService auditService;

    public SystemTransferAuditGateway(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void record(String operation, Long processId, Long employeeId, Long operatorId, String summary) {
        Long businessId = processId != null ? processId : employeeId;
        auditService.record(new AuditEvent(
                operatorId,
                "transfer",
                operation,
                processId != null ? "TRANSFER_PROCESS" : "EMPLOYEE",
                businessId,
                null,
                null,
                summaryJson(summary),
                "SUCCESS",
                null));
    }

    private String summaryJson(String summary) {
        String escaped = summary == null ? "" : summary.replace("\\", "\\\\")
                .replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
        return "{\"summary\":\"" + escaped + "\"}";
    }
}
