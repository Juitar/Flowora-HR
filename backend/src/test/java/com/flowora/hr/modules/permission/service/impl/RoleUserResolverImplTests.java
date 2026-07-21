package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService.EmployeeScopeProjection;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleUserResolverImplTests {
    @Test
    void resolvesAllActiveUsersWithinDataScope() {
        Fixture fixture = fixture();
        LocalDateTime at = LocalDateTime.of(2026, 7, 16, 10, 0);
        when(fixture.roles.selectUserIdsByEnabledRoleCode("FINANCE_SPECIALIST"))
                .thenReturn(List.of(9L, 10L));
        active(fixture, 9L, 90L, at);
        active(fixture, 10L, 100L, at);

        var resolved = fixture.service.resolveCandidates("FINANCE_SPECIALIST", "SALARY",
                null, 200L, "process:task:approve", at);

        assertThat(resolved).extracting(item -> item.userId()).containsExactly(9L, 10L);
        assertThat(resolved).allSatisfy(item -> {
            assertThat(item.scopeType()).isEqualTo("SALARY_RELATED");
            assertThat(item.scopeDataVersion()).isEqualTo(7);
        });
    }

    @Test
    void filtersUsersOutsideDataScope() {
        Fixture fixture = fixture();
        LocalDateTime at = LocalDateTime.of(2026, 7, 16, 10, 0);
        when(fixture.roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of(9L, 10L));
        active(fixture, 9L, 90L, at);
        active(fixture, 10L, 100L, at);
        when(fixture.dataScopes.resolve(any())).thenReturn(
                new DataScopeContext(true, "ALL", Set.of(), Set.of(), 3, null),
                new DataScopeContext(false, "NONE", Set.of(), Set.of(), 3, "OUT_OF_SCOPE"));

        var resolved = fixture.service.resolveCandidates("CEO", "SALARY",
                null, 200L, "process:task:approve", at);

        assertThat(resolved).extracting(item -> item.userId()).containsExactly(9L);
    }

    @Test
    void legacyUniqueContractStillRejectsMultipleUsers() {
        Fixture fixture = fixture();
        LocalDateTime at = LocalDateTime.of(2026, 7, 16, 10, 0);
        when(fixture.roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of(9L, 10L));
        active(fixture, 9L, 90L, at);
        active(fixture, 10L, 100L, at);

        assertThatThrownBy(() -> fixture.service.resolveUnique("CEO", "SALARY", null, at))
                .isInstanceOfSatisfying(BusinessException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo(PermissionErrorCode.ROLE_USER_AMBIGUOUS));
    }

    @Test
    void returnsUnprocessableEntityWhenRoleHasNoActiveUser() {
        Fixture fixture = fixture();
        when(fixture.roles.selectUserIdsByEnabledRoleCode("CEO")).thenReturn(List.of());

        assertThatThrownBy(() -> fixture.service.resolveCandidates("CEO", "SALARY", null,
                200L, "process:task:approve", LocalDateTime.now()))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(PermissionErrorCode.ROLE_USER_NOT_FOUND);
                    assertThat(exception.getStatus().value()).isEqualTo(422);
                });
    }

    private Fixture fixture() {
        SysRoleMapper roles = mock(SysRoleMapper.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        EmployeeScopeProjectionService employees = mock(EmployeeScopeProjectionService.class);
        DataScopeApplicationService dataScopes = mock(DataScopeApplicationService.class);
        when(dataScopes.resolve(any())).thenReturn(
                new DataScopeContext(true, "SALARY_RELATED", Set.of(), Set.of(), 7, null));
        return new Fixture(roles, identities, employees, dataScopes,
                new RoleUserResolverImpl(roles, identities, employees, dataScopes));
    }

    private void active(Fixture fixture, Long userId, Long employeeId, LocalDateTime at) {
        when(fixture.identities.findActiveByUserId(userId)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(userId, employeeId, "User " + userId)));
        when(fixture.employees.find(employeeId, at)).thenReturn(Optional.of(
                new EmployeeScopeProjection(employeeId, 1L, "REGULAR")));
    }

    private record Fixture(SysRoleMapper roles, UserIdentityQueryService identities,
                           EmployeeScopeProjectionService employees,
                           DataScopeApplicationService dataScopes,
                           RoleUserResolverImpl service) {
    }
}
