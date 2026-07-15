package com.flowora.hr.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserIdentityQueryServiceImplTests {
    private final SysUserMapper userMapper = mock(SysUserMapper.class);
    private final UserIdentityQueryServiceImpl service = new UserIdentityQueryServiceImpl(userMapper);

    @Test
    void exposesOnlyIdentityDataInsteadOfAuthEntity() {
        SysUser user = user(9007199254740993L, 8001L, "审批人", "DISABLED", false);
        when(userMapper.selectById(user.getId())).thenReturn(user);

        var identity = service.findByUserId(user.getId()).orElseThrow();

        assertThat(identity.userId()).isEqualTo(user.getId());
        assertThat(identity.employeeId()).isEqualTo(8001L);
        assertThat(identity.displayName()).isEqualTo("审批人");
    }

    @Test
    void resolvesOnlyAnActiveAccountForEmployeeRouting() {
        SysUser user = user(7001L, 8001L, "直属上级", "ACTIVE", false);
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user);

        assertThat(service.findActiveByEmployeeId(8001L)).get()
                .extracting(identity -> identity.userId(), identity -> identity.displayName())
                .containsExactly(7001L, "直属上级");
    }

    @Test
    void excludesDisabledAccountForActiveUserRouting() {
        SysUser user = user(7001L, 8001L, "审批人", "DISABLED", false);
        when(userMapper.selectById(user.getId())).thenReturn(user);

        assertThat(service.findActiveByUserId(user.getId())).isEmpty();
    }

    @Test
    void ignoresNullLookupWithoutQueryingAuthStorage() {
        assertThat(service.findByUserId(null)).isEmpty();
        assertThat(service.findActiveByUserId(null)).isEmpty();
        assertThat(service.findActiveByEmployeeId(null)).isEmpty();
        verifyNoInteractions(userMapper);
    }

    private SysUser user(Long userId, Long employeeId, String realName, String status, boolean deleted) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setEmployeeId(employeeId);
        user.setRealName(realName);
        user.setStatus(status);
        user.setIsDeleted(deleted);
        return user;
    }
}
