package com.flowora.hr.modules.process.routing;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProcessRoutingServiceTests {
    private static final ApprovalNodeDefinition NODE = new ApprovalNodeDefinition(
            "FINANCE_REVIEW", "Finance review", ApproverSource.FINANCE_SPECIALIST);

    @Test
    void excludesApplicantButKeepsOtherRoleCandidates() {
        ApprovalActorResolver resolver = resolver(List.of(
                new ResolvedApprovalActor(10L, 100L, "Applicant", "FINANCE_SPECIALIST", "SALARY_RELATED", 1),
                new ResolvedApprovalActor(20L, 200L, "Finance", "FINANCE_SPECIALIST", "SALARY_RELATED", 1)));

        var route = new ProcessRoutingService(List.of(resolver)).resolve(instance(), NODE);

        assertThat(route.requiresClaim()).isTrue();
        assertThat(route.candidates()).extracting(candidate -> candidate.userId()).containsExactly(20L);
    }

    @Test
    void rejectsRoleNodeWhenApplicantIsTheOnlyCandidate() {
        ApprovalActorResolver resolver = resolver(List.of(
                new ResolvedApprovalActor(10L, 100L, "Applicant", "FINANCE_SPECIALIST", "SALARY_RELATED", 1)));

        assertThatThrownBy(() -> new ProcessRoutingService(List.of(resolver)).resolve(instance(), NODE))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.APPROVER_NOT_FOUND));
    }

    private ApprovalActorResolver resolver(List<ResolvedApprovalActor> candidates) {
        ApprovalActorResolver resolver = mock(ApprovalActorResolver.class);
        when(resolver.supports(ApproverSource.FINANCE_SPECIALIST)).thenReturn(true);
        when(resolver.requiresClaim()).thenReturn(true);
        when(resolver.resolveCandidates(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq(NODE))).thenReturn(candidates);
        return resolver;
    }

    private ProcessInstance instance() {
        ProcessInstance instance = new ProcessInstance();
        instance.setApplicantUserId(10L);
        instance.setApplicantEmployeeId(100L);
        instance.setBusinessModule("SALARY");
        return instance;
    }
}
