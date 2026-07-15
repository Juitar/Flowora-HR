package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.permission.dto.AssignUserRolesRequest;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionManagementService;
import com.flowora.hr.modules.permission.vo.RoleVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountLifecycleServiceImplTests {
    @Mock private SysUserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RefreshTokenService refreshTokens;
    @Mock private PermissionApplicationService permissions;
    @Mock private PermissionManagementService permissionManagement;

    @Test
    void createsPasswordExpiredAccountAndAssignsEmployeeRole() {
        when(passwordEncoder.encode(any())).thenReturn("encoded-secret");
        when(permissionManagement.listRoles()).thenReturn(List.of(
                new RoleVO("6", "EMPLOYEE", "普通员工", "SELF", null, 1)));
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            user.setId(1001L);
            return 1;
        });

        var result = service().createAccount(new CreateAccountCommand(
                2001L, " HR20260001 ", "13800000000", "employee@example.com",
                LocalDateTime.now().minusMinutes(1), "onboard-1-account"));

        ArgumentCaptor<SysUser> user = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(user.capture());
        assertThat(user.getValue().getEmployeeNo()).isEqualTo("HR20260001");
        assertThat(user.getValue().getPasswordHash()).isEqualTo("encoded-secret");
        assertThat(user.getValue().getStatus()).isEqualTo(AccountStatus.PASSWORD_EXPIRED.name());
        assertThat(user.getValue().getFirstLogin()).isTrue();
        verify(permissionManagement).assignUserRoles(eq(1001L),
                eq(new AssignUserRolesRequest(List.of(6L), 1, "onboard-1-account")), eq(0L));
        assertThat(result.userId()).isEqualTo(1001L);
        assertThat(result.tokenVersion()).isEqualTo(2);
        assertThat(result.idempotentReplay()).isFalse();
    }

    @Test
    void replaysExistingMatchingAccountWithoutCreatingAnotherOne() {
        SysUser existing = account(AccountStatus.PASSWORD_EXPIRED, 3);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(existing);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(existing);

        var result = service().createAccount(new CreateAccountCommand(
                2001L, "HR20260001", null, null,
                LocalDateTime.now().minusMinutes(1), "onboard-retry"));

        assertThat(result.idempotentReplay()).isTrue();
        assertThat(result.userId()).isEqualTo(1001L);
        verify(userMapper, never()).insert(any(SysUser.class));
        verify(permissionManagement, never()).assignUserRoles(any(), any(), any());
    }

    @Test
    void rejectsEmployeeAndNumberThatBelongToDifferentAccounts() {
        SysUser byEmployee = account(AccountStatus.ACTIVE, 1);
        SysUser byNumber = account(AccountStatus.ACTIVE, 1);
        byNumber.setId(1002L);
        byNumber.setEmployeeId(2002L);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(byEmployee);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(byNumber);

        assertThatThrownBy(() -> service().createAccount(new CreateAccountCommand(
                2001L, "HR20260001", null, null,
                LocalDateTime.now().minusMinutes(1), "onboard-conflict")))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(AuthErrorCode.ACCOUNT_BINDING_CONFLICT));
    }

    @Test
    void disablesAccountOnceAndRevokesAllSessions() {
        SysUser existing = account(AccountStatus.ACTIVE, 4);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(existing);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(existing);
        when(userMapper.updateById(existing)).thenReturn(1);

        var result = service().disableAccount(new DisableAccountCommand(
                2001L, "HR20260001", "RESIGNATION_EFFECTIVE",
                LocalDateTime.now().minusMinutes(1), "resign-1-account"));

        assertThat(result.accountStatus()).isEqualTo(AccountStatus.DISABLED.name());
        assertThat(result.tokenVersion()).isEqualTo(5);
        assertThat(result.idempotentReplay()).isFalse();
        verify(refreshTokens).revokeAll(1001L);
        verify(permissions).evictUser(1001L);
    }

    @Test
    void treatsAlreadyDisabledAccountAsIdempotentSuccess() {
        SysUser existing = account(AccountStatus.DISABLED, 5);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(existing);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(existing);

        var result = service().disableAccount(new DisableAccountCommand(
                2001L, "HR20260001", "RESIGNATION_EFFECTIVE",
                LocalDateTime.now().minusMinutes(1), "resign-retry"));

        assertThat(result.idempotentReplay()).isTrue();
        verify(userMapper, never()).updateById(any(SysUser.class));
        verify(refreshTokens, never()).revokeAll(any());
    }

    private AccountLifecycleServiceImpl service() {
        return new AccountLifecycleServiceImpl(userMapper, passwordEncoder, refreshTokens,
                permissions, permissionManagement);
    }

    private SysUser account(AccountStatus status, int tokenVersion) {
        SysUser user = new SysUser();
        user.setId(1001L);
        user.setEmployeeId(2001L);
        user.setEmployeeNo("HR20260001");
        user.setStatus(status.name());
        user.setTokenVersion(tokenVersion);
        user.setIsDeleted(false);
        user.setCreateTime(LocalDateTime.now().minusDays(1));
        user.setUpdateTime(LocalDateTime.now().minusDays(1));
        return user;
    }
}
