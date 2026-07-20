package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResignationPendingTaskGuard {
    private final PendingApprovalQueryService pendingApprovals;
    private final TransferActorProvider actor;

    public void assertNoPendingTasks(String requestId) {
        if (pendingApprovals.countPending(actor.userId(), requestId) > 0) {
            throw new BusinessException(TransferErrorCode.PENDING_TASK_EXISTS,
                    "您还有未完成的审批待办，暂不能发起离职；请处理完成后再试。");
        }
    }
}
