package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResignationPendingTaskGuard {
    private final PendingApprovalQueryService pendingApprovals;
    private final TransferActorProvider actor;
    private final UserIdentityQueryService identities;

    public void assertNoPendingTasks(String requestId) {
        assertNoPendingTasksForUser(actor.userId(), requestId);
    }

    public void assertNoPendingTasks(Long employeeId, String requestId) {
        Long userId = identities.findActiveByEmployeeId(employeeId)
                .map(UserIdentityQueryService.UserIdentity::userId).orElse(null);
        if (userId != null) assertNoPendingTasksForUser(userId, requestId);
    }

    private void assertNoPendingTasksForUser(Long userId, String requestId) {
        if (pendingApprovals.countPending(userId, requestId) > 0) {
            throw new BusinessException(TransferErrorCode.PENDING_TASK_EXISTS,
                    "您还有未完成的审批待办，暂不能发起离职；请处理完成后再试。");
        }
    }
}
