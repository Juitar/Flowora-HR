package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountAuthorizationServiceImplTests {
    @Test
    void exposesAccountVersionWithoutLeakingPersistenceEntity() {
        SysUserMapper users = mock(SysUserMapper.class);
        SysUser user = new SysUser();
        user.setId(10L);
        user.setEmployeeId(100L);
        user.setStatus("ACTIVE");
        user.setTokenVersion(4);
        user.setIsDeleted(false);
        when(users.selectById(10L)).thenReturn(user);

        var account = new AccountAuthorizationServiceImpl(users).findByUserId(10L).orElseThrow();

        assertThat(account.userId()).isEqualTo(10L);
        assertThat(account.employeeId()).isEqualTo(100L);
        assertThat(account.tokenVersion()).isEqualTo(4);
    }

    @Test
    void invalidatesEachUserOnlyOncePerBatch() {
        SysUserMapper users = mock(SysUserMapper.class);

        new AccountAuthorizationServiceImpl(users).invalidateUserSessions(List.of(10L, 10L, 20L));

        verify(users).incrementTokenVersion(10L);
        verify(users).incrementTokenVersion(20L);
    }
}
