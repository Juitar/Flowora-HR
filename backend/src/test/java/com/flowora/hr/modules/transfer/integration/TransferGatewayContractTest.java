package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferGatewayContractTest {
    @Test
    void approvalStartCommandCarriesTheDocumentedBusinessRoutingFields() {
        var command = new ApprovalGateway.ApprovalStartCommand(
                "TRANSFER_APPROVAL", "EMP_FLOW", 12L, "TFR20260715001", "员工调岗审批",
                100L, 200L, "empFlowApprovalCallback", Map.of("employeeId", 300L), null, "req-1");

        assertEquals("EMP_FLOW", command.businessModule());
        assertEquals("empFlowApprovalCallback", command.callbackKey());
        assertEquals(1, command.submitRound());
        assertEquals(300L, command.variables().get("employeeId"));
    }

    @Test
    void accountCommandsRetainTheAuthenticationIdempotencyKey() {
        LocalDateTime effectiveTime = LocalDateTime.of(2026, 7, 15, 9, 0);
        var create = new AccountLifecycleGateway.AccountCreateCommand(1L, "202601001", "13800000000",
                "employee@flowora.test", effectiveTime, "onboard-1-account");
        var disable = new AccountLifecycleGateway.AccountDisableCommand(1L, "202601001", "RESIGNATION",
                effectiveTime, "leave-1-account");

        assertEquals("onboard-1-account", create.requestId());
        assertEquals("leave-1-account", disable.requestId());
    }

    @Test
    void missingAccountProviderFailsClosed() {
        AccountLifecycleGateway gateway = new TransferIntegrationFallbackConfig()
                .unavailableAccountLifecycleGateway();

        BusinessException exception = assertThrows(BusinessException.class, () -> gateway.create(
                new AccountLifecycleGateway.AccountCreateCommand(1L, "202601001", null, null,
                        LocalDateTime.now(), "req-1")));

        assertEquals(TransferErrorCode.INTEGRATION_UNAVAILABLE, exception.getCode());
    }
}
