package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.service.PositionService;
import com.flowora.hr.modules.organization.vo.PositionVO;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CeoEmploymentGuardTest {
    private final PositionService positions = mock(PositionService.class);
    private final PermissionApplicationService permissions = mock(PermissionApplicationService.class);
    private final UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
    private final EmployeeQueryService employees = mock(EmployeeQueryService.class);
    private final CeoEmploymentGuard guard = new CeoEmploymentGuard(positions, permissions, identities, employees);

    @Test
    void rejectsCeoPositionOnboarding() {
        when(positions.get(1L)).thenReturn(new PositionVO(1L, " CEO ", null, 1L, null, null, null, null, null, null, LocalDateTime.now()));

        assertThatThrownBy(() -> guard.assertOnboardingAllowed(1L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsActiveEmployeeWithCeoRoleFromResignation() {
        when(identities.findActiveByEmployeeId(2L)).thenReturn(Optional.of(new UserIdentityQueryService.UserIdentity(3L, 2L, "CEO")));
        when(permissions.findUserIdsByRoleCode("CEO")).thenReturn(List.of(3L));

        assertThatThrownBy(() -> guard.assertResignationAllowed(2L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsEmployeeWithCeoPositionFromResignationWithoutCeoRole() {
        when(identities.findActiveByEmployeeId(2L)).thenReturn(Optional.empty());
        when(employees.batchSummaries(org.mockito.ArgumentMatchers.eq(java.util.Set.of(2L)), org.mockito.ArgumentMatchers.any(LocalDateTime.class)))
                .thenReturn(Map.of(2L, new com.flowora.hr.modules.organization.integration.EmployeeSummary(
                        2L, "E002", "Wang Wu", 1L, 1L, " CEO ", null, "REGULAR")));

        assertThatThrownBy(() -> guard.assertResignationAllowed(2L)).isInstanceOf(BusinessException.class);
    }
}
