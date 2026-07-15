package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountManagementServiceImplTests {
    @Mock private SysUserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private PermissionApplicationService permissionService;

    @Test
    void listsAccountsWithSafePaginationAndNormalizedFilters() {
        SysUser user = new SysUser();
        user.setId(1001L);
        user.setEmployeeId(2001L);
        user.setEmployeeNo("202601005");
        user.setRealName("测试员工");
        user.setStatus(AccountStatus.ACTIVE.name());
        user.setTokenVersion(2);
        when(userMapper.selectAccountPage(AccountStatus.ACTIVE.name(), "测试", 0, 100))
                .thenReturn(List.of(user));
        when(userMapper.countAccounts(AccountStatus.ACTIVE.name(), "测试")).thenReturn(1L);

        var result = service().list(0, 500, " ACTIVE ", " 测试 ");

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.pageSize()).isEqualTo(100);
        assertThat(result.total()).isEqualTo(1);
        assertThat(result.records().getFirst().userId()).isEqualTo("1001");
        assertThat(result.records().getFirst().employeeId()).isEqualTo("2001");
    }

    @Test
    void unlockClearsLockAndInvalidatesAllExistingSessions() {
        SysUser user = new SysUser();
        user.setId(1001L);
        user.setStatus(AccountStatus.LOCKED.name());
        user.setFailedLoginCount(5);
        user.setTokenVersion(3);
        when(userMapper.selectById(1001L)).thenReturn(user);

        var result = service().unlock(1001L);

        assertThat(result.status()).isEqualTo(AccountStatus.ACTIVE.name());
        assertThat(result.tokenVersion()).isEqualTo(4);
        assertThat(user.getFailedLoginCount()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        verify(userMapper).updateById(user);
        verify(refreshTokenService).revokeAll(1001L);
        verify(permissionService).evictUser(1001L);
    }

    private AccountManagementServiceImpl service() {
        return new AccountManagementServiceImpl(userMapper, passwordEncoder,
                refreshTokenService, permissionService);
    }
}
