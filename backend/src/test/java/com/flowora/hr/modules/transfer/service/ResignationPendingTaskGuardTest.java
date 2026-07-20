package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.service.PendingApprovalQueryService;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import org.junit.jupiter.api.Test;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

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

    @Test
    void checksTheTargetEmployeeInsteadOfTheHrOperator() {
        when(actor.userId()).thenReturn(1L);
        when(identities.findActiveByEmployeeId(22L)).thenReturn(Optional.of(new UserIdentityQueryService.UserIdentity(22L, 22L, "target")));
        when(pending.countPending(22L, "request-3")).thenReturn(0);

        assertThatCode(() -> guard.assertNoPendingTasks(22L, "request-3")).doesNotThrowAnyException();
        verify(pending).countPending(22L, "request-3");
    }

    @Test
    void rejectsTargetEmployeeWithPendingTasks() {
        when(identities.findActiveByEmployeeId(22L)).thenReturn(Optional.of(new UserIdentityQueryService.UserIdentity(22L, 22L, "target")));
        when(pending.countPending(22L, "request-4")).thenReturn(1);

        assertThatThrownBy(() -> guard.assertNoPendingTasks(22L, "request-4")).isInstanceOf(BusinessException.class);
    }
}
