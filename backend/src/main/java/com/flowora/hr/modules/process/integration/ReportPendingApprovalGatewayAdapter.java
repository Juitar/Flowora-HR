package com.flowora.hr.modules.process.integration;

import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.report.integration.ReportPendingApprovalGateway;
import org.springframework.stereotype.Component;

@Component
public class ReportPendingApprovalGatewayAdapter implements ReportPendingApprovalGateway {
    private final PendingApprovalQueryService pendingApprovals;

    public ReportPendingApprovalGatewayAdapter(PendingApprovalQueryService pendingApprovals) {
        this.pendingApprovals = pendingApprovals;
    }

    @Override
    public int countPending(Long requesterId, String requestId) {
        return pendingApprovals.countPending(requesterId, requestId);
    }
}
