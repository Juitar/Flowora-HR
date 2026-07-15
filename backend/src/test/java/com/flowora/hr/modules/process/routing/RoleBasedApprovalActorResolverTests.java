package com.flowora.hr.modules.process.routing;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class RoleBasedApprovalActorResolverTests {
    @Test
    void resolvesTheSingleActiveFinanceApprover() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        when(permissions.findUserIdsByRoleCode("FINANCE_SPECIALIST")).thenReturn(List.of(9L));
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 90L, "财务专员")));
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(1L);

        var actor = new RoleBasedApprovalActorResolver(permissions, identities).resolve(instance,
                new ApprovalNodeDefinition("FINANCE_REVIEW", "财务专员审批", ApproverSource.FINANCE_SPECIALIST));

        assertThat(actor.userId()).isEqualTo(9L);
        assertThat(actor.employeeId()).isEqualTo(90L);
    }

    @Test
    void rejectsAmbiguousRoleAssignments() {
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        when(permissions.findUserIdsByRoleCode("CEO")).thenReturn(List.of(9L, 10L));
        when(identities.findActiveByUserId(9L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(9L, 90L, "总经理甲")));
        when(identities.findActiveByUserId(10L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(10L, 100L, "总经理乙")));
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(1L);

        assertThatThrownBy(() -> new RoleBasedApprovalActorResolver(permissions, identities).resolve(instance,
                new ApprovalNodeDefinition("CEO_REVIEW", "CEO终审", ApproverSource.CEO)))
                .isInstanceOf(BusinessException.class);
    }
}
