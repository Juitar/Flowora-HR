package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OnboardingSelfApprovalGuardTest {
    private final OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final OnboardingSelfApprovalGuard guard = new OnboardingSelfApprovalGuard(organizations, identities);

    @Test
    void rejectsWhenApplicantIsResolvedTargetDepartmentManager() {
        when(organizations.departmentManagerHierarchy(10L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 20L)));
        when(identities.findActiveByEmployeeId(20L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(30L, 20L, "HR 负责人")));

        assertThatThrownBy(() -> guard.assertApplicantIsNotTargetDepartmentManager(10L, 30L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("禁止申请人自审");
    }

    @Test
    void allowsWhenResolvedManagerIsAnotherUser() {
        when(organizations.departmentManagerHierarchy(10L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 20L)));
        when(identities.findActiveByEmployeeId(20L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(31L, 20L, "部门负责人")));

        assertThatCode(() -> guard.assertApplicantIsNotTargetDepartmentManager(10L, 30L))
                .doesNotThrowAnyException();
    }
}
