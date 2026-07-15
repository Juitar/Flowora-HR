package com.flowora.hr.modules.process.routing;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleBasedApprovalActorResolverTests {
    @Test
    void resolvesTheSingleActiveFinanceApproverThroughThePublicContract() {
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(roleUsers.resolveUnique(eq("FINANCE_SPECIALIST"), eq("SALARY"), isNull(), any()))
                .thenReturn(new RoleUserResolver.ResolvedRoleUser(9L, 90L, "财务专员"));
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(1L);
        instance.setBusinessModule("SALARY");

        var actor = new RoleBasedApprovalActorResolver(roleUsers).resolve(instance,
                new ApprovalNodeDefinition("FINANCE_REVIEW", "财务专员审批", ApproverSource.FINANCE_SPECIALIST));

        assertThat(actor.userId()).isEqualTo(9L);
        assertThat(actor.employeeId()).isEqualTo(90L);
    }

    @Test
    void propagatesAmbiguousRoleAssignmentFailure() {
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(roleUsers.resolveUnique(eq("CEO"), eq("SALARY"), isNull(), any()))
                .thenThrow(new BusinessException(2_02_021, "审批角色存在多个有效用户：CEO"));
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(1L);
        instance.setBusinessModule("SALARY");

        assertThatThrownBy(() -> new RoleBasedApprovalActorResolver(roleUsers).resolve(instance,
                new ApprovalNodeDefinition("CEO_REVIEW", "CEO终审", ApproverSource.CEO)))
                .isInstanceOf(BusinessException.class);
    }
}
