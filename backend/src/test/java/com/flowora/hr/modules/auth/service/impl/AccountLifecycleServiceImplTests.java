package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionAccountProvisioningService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountLifecycleServiceImplTests {
    private static final String CONFIGURED_INITIAL_PASSWORD = "ConfiguredPassword123";

    @Mock private SysUserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RefreshTokenService refreshTokens;
    @Mock private PermissionApplicationService permissions;
    @Mock private PermissionAccountProvisioningService permissionProvisioning;

    @Test
    void createsPasswordExpiredAccountAndAssignsEmployeeRole() {
        when(passwordEncoder.encode(any())).thenReturn("encoded-secret");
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
        verify(permissionProvisioning).assignInitialRole(1001L, "EMPLOYEE");
        verify(passwordEncoder).encode(CONFIGURED_INITIAL_PASSWORD);
        assertThat(result.userId()).isEqualTo(1001L);
        assertThat(result.tokenVersion()).isEqualTo(1);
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
        verify(permissionProvisioning, never()).assignInitialRole(any(), any());
    }

    @Test
    void rejectsAccountCreationWhenInitialPasswordIsNotConfigured() {
        assertThatThrownBy(() -> service("").createAccount(new CreateAccountCommand(
                2001L, "HR20260001", null, null,
                LocalDateTime.now().minusMinutes(1), "onboard-no-initial-password")))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN);
                    assertThat(exception.getStatus()).isEqualTo(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
                });

        verify(userMapper, never()).insert(any(SysUser.class));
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
        assertThat(result.employeeNo()).isEqualTo("HR20260001");
        assertThat(existing.getEmployeeNo()).startsWith("R").endsWith("_1001");
        assertThat(existing.getEmployeeId()).isEqualTo(2001L);
        verify(refreshTokens).revokeAll(1001L);
        verify(permissions).evictUser(1001L);
    }

    @Test
    void treatsAlreadyArchivedAccountAsIdempotentSuccessAfterNumberReuse() {
        SysUser existing = account(AccountStatus.ACTIVE, 4);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(existing);
        SysUser replacement = account(AccountStatus.PASSWORD_EXPIRED, 1);
        replacement.setId(1002L);
        replacement.setEmployeeId(2002L);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(existing, replacement);
        when(userMapper.updateById(existing)).thenReturn(1);

        var service = service();
        service.disableAccount(new DisableAccountCommand(
                2001L, "HR20260001", "RESIGNATION_EFFECTIVE",
                LocalDateTime.now().minusMinutes(1), "resign-first"));
        var result = service.disableAccount(new DisableAccountCommand(
                2001L, "HR20260001", "RESIGNATION_EFFECTIVE",
                LocalDateTime.now().minusMinutes(1), "resign-retry"));

        assertThat(result.idempotentReplay()).isTrue();
        assertThat(result.employeeNo()).isEqualTo("HR20260001");
        verify(userMapper, times(1)).updateById(existing);
        verify(refreshTokens, times(1)).revokeAll(1001L);
    }

    @Test
    void allowsAnotherEmployeeToReuseNumberAfterResignationArchive() {
        SysUser departed = account(AccountStatus.ACTIVE, 4);
        when(userMapper.selectByEmployeeIdForUpdate(2001L)).thenReturn(departed);
        when(userMapper.selectByEmployeeNoForUpdate("HR20260001")).thenReturn(departed, (SysUser) null);
        when(userMapper.updateById(departed)).thenReturn(1);
        when(passwordEncoder.encode(any())).thenReturn("encoded-secret");
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            user.setId(1002L);
            return 1;
        });

        var service = service();
        service.disableAccount(new DisableAccountCommand(
                2001L, "HR20260001", "RESIGNATION_EFFECTIVE",
                LocalDateTime.now().minusMinutes(2), "resign-archive"));
        var replacement = service.createAccount(new CreateAccountCommand(
                2002L, "HR20260001", null, null,
                LocalDateTime.now().minusMinutes(1), "onboard-reuse"));

        ArgumentCaptor<SysUser> created = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(created.capture());
        assertThat(departed.getStatus()).isEqualTo(AccountStatus.DISABLED.name());
        assertThat(departed.getEmployeeNo()).isNotEqualTo("HR20260001");
        assertThat(created.getValue().getEmployeeNo()).isEqualTo("HR20260001");
        assertThat(created.getValue().getEmployeeId()).isEqualTo(2002L);
        assertThat(replacement.userId()).isEqualTo(1002L);
    }

    private AccountLifecycleServiceImpl service() {
        return service(CONFIGURED_INITIAL_PASSWORD);
    }

    private AccountLifecycleServiceImpl service(String initialPassword) {
        return new AccountLifecycleServiceImpl(userMapper, passwordEncoder, refreshTokens,
                permissions, permissionProvisioning, initialPassword);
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
