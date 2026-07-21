package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountContactQueryServiceImplTests {
    @Test
    void exposesOnlyNotificationContactFields() {
        SysUserMapper users = mock(SysUserMapper.class);
        SysUser user = new SysUser();
        user.setId(10L);
        user.setEmail("employee@example.com");
        user.setMobile("13800000000");
        user.setStatus("ACTIVE");
        user.setIsDeleted(false);
        when(users.selectById(10L)).thenReturn(user);

        var contact = new AccountContactQueryServiceImpl(users).findByUserId(10L).orElseThrow();

        assertThat(contact.userId()).isEqualTo(10L);
        assertThat(contact.email()).isEqualTo("employee@example.com");
        assertThat(contact.mobile()).isEqualTo("13800000000");
        assertThat(contact.accountStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void resolvesTheAccountByEmployeeWithoutExposingTheEntity() {
        SysUserMapper users = mock(SysUserMapper.class);
        SysUser user = new SysUser();
        user.setId(10L);
        user.setEmployeeId(100L);
        user.setEmail("employee@example.com");
        user.setStatus("ACTIVE");
        user.setIsDeleted(false);
        when(users.selectByEmployeeId(100L)).thenReturn(user);

        var contact = new AccountContactQueryServiceImpl(users).findByEmployeeId(100L).orElseThrow();

        assertThat(contact.userId()).isEqualTo(10L);
        assertThat(contact.accountStatus()).isEqualTo("ACTIVE");
    }
}
