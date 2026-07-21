package com.flowora.hr.modules.process.routing;

import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleBasedApprovalActorResolverTests {
    @Test
    void resolvesEveryEligibleFinanceApprover() {
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(roleUsers.resolveCandidates(eq("FINANCE_SPECIALIST"), eq("SALARY"), isNull(),
                eq(100L), eq("process:task:approve"), any())).thenReturn(List.of(
                new RoleUserResolver.ResolvedRoleUser(9L, 90L, "Finance A", "SALARY_RELATED", 3),
                new RoleUserResolver.ResolvedRoleUser(10L, 100L, "Finance B", "SALARY_RELATED", 3)));
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(1L);
        instance.setApplicantEmployeeId(100L);
        instance.setBusinessModule("SALARY");

        RoleBasedApprovalActorResolver resolver = new RoleBasedApprovalActorResolver(roleUsers);
        var candidates = resolver.resolveCandidates(instance,
                new ApprovalNodeDefinition("FINANCE_REVIEW", "Finance review",
                        ApproverSource.FINANCE_SPECIALIST));

        assertThat(candidates).extracting(candidate -> candidate.userId()).containsExactly(9L, 10L);
        assertThat(candidates).allSatisfy(candidate -> {
            assertThat(candidate.roleCode()).isEqualTo("FINANCE_SPECIALIST");
            assertThat(candidate.scopeType()).isEqualTo("SALARY_RELATED");
        });
        assertThat(resolver.requiresClaim()).isTrue();
    }
}
