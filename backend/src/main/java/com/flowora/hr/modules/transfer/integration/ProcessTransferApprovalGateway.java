package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessHistoryVO;
import com.flowora.hr.modules.transfer.vo.ApprovalTimelineItem;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Adapter from the employee-flow module to the approval module's public
 * application service. It deliberately does not access approval persistence.
 */
@Component
public class ProcessTransferApprovalGateway implements ApprovalGateway {
    private final ProcessApplicationService processes;
    private final UserIdentityQueryService identities;
    private final TransferActorProvider actor;

    public ProcessTransferApprovalGateway(ProcessApplicationService processes,
                                          UserIdentityQueryService identities,
                                          TransferActorProvider actor) {
        this.processes = processes;
        this.identities = identities;
        this.actor = actor;
    }

    @Override
    public ApprovalStartResult start(ApprovalStartCommand request) {
        ProcessDetailVO detail = processes.start(new StartProcessCommand(
                request.processType(), request.businessModule(), request.businessId(), request.businessCode(),
                request.title(), request.callbackKey(), request.variables(), request.requestId(),
                request.submitRound(), null), principal(request.applicantId()));
        return new ApprovalStartResult(Long.valueOf(detail.instanceId()), detail.status(),
                detail.currentTask() == null ? null : detail.currentTask().nodeName(), detail.version());
    }

    @Override
    public void cancel(Long processInstanceId, String requestId) {
        ProcessDetailVO detail = detail(processInstanceId);
        processes.cancel(processInstanceId, new CancelProcessRequest(detail.version(), requestId, null), currentPrincipal());
    }

    @Override
    public void urge(Long processInstanceId, String requestId) {
        ProcessDetailVO detail = detail(processInstanceId);
        if (detail.currentTask() == null) {
            return;
        }
        processes.urge(Long.valueOf(detail.currentTask().taskId()), new UrgeTaskRequest(requestId, null), currentPrincipal());
    }

    @Override
    public List<ApprovalTimelineItem> timeline(Long processInstanceId) {
        return detail(processInstanceId).history().stream()
                .map(item -> new ApprovalTimelineItem(item.action(), item.operatorName(), item.toStatus(),
                        item.comment(), item.operatedAt()))
                .toList();
    }

    @Override
    public List<ApprovalTimelineItem> timeline(Long processInstanceId, Long applicantId) {
        return detail(processInstanceId, principal(applicantId)).history().stream()
                .map(item -> new ApprovalTimelineItem(item.action(), item.operatorName(), item.toStatus(),
                        item.comment(), item.operatedAt()))
                .toList();
    }

    @Override
    public ApprovalRuntime runtime(Long processInstanceId) {
        return runtime(detail(processInstanceId));
    }

    @Override
    public ApprovalRuntime runtime(Long processInstanceId, Long applicantId) {
        return runtime(detail(processInstanceId, principal(applicantId)));
    }

    private ApprovalRuntime runtime(ProcessDetailVO detail) {
        boolean firstTaskProcessed = detail.history().stream()
                .map(ProcessHistoryVO::action)
                .anyMatch(action -> "APPROVE".equals(action) || "REJECT".equals(action));
        return new ApprovalRuntime(detail.currentTask() == null ? null : detail.currentTask().nodeName(),
                null, firstTaskProcessed);
    }

    private ProcessDetailVO detail(Long processInstanceId) {
        return detail(processInstanceId, currentPrincipal());
    }

    private ProcessDetailVO detail(Long processInstanceId, AuthPrincipal principal) {
        return processes.detail(processInstanceId, principal);
    }

    private AuthPrincipal currentPrincipal() {
        return principal(actor.userId());
    }

    private AuthPrincipal principal(Long userId) {
        UserIdentityQueryService.UserIdentity identity = identities.findActiveByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("审批申请人账号不可用"));
        return new AuthPrincipal(identity.userId(), identity.employeeId(), null, identity.displayName(), 0,
                List.of(), Set.of("process:task:urge"));
    }
}
