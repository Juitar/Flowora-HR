package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResignationPendingTaskGuardTest {
    private final PendingApprovalQueryService pending = mock(PendingApprovalQueryService.class);
    private final TransferActorProvider actor = mock(TransferActorProvider.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final ResignationPendingTaskGuard guard = new ResignationPendingTaskGuard(pending, actor, identities);

    @Test
    void rejectsInitiatorWithPendingApprovalTasks() {
        when(actor.userId()).thenReturn(1L);
        when(pending.countPending(1L, "request-1")).thenReturn(1);

        assertThatThrownBy(() -> guard.assertNoPendingTasks("request-1")).isInstanceOf(BusinessException.class);
    }

    @Test
    void permitsInitiatorWithoutPendingApprovalTasks() {
        when(actor.userId()).thenReturn(1L);
        when(pending.countPending(1L, "request-2")).thenReturn(0);

        assertThatCode(() -> guard.assertNoPendingTasks("request-2")).doesNotThrowAnyException();
    }
}
