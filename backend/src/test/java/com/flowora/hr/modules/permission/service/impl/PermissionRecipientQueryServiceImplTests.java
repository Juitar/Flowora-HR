package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.auth.dto.AccountContact;
import com.flowora.hr.modules.auth.service.AccountContactQueryService;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionRecipientQueryServiceImplTests {
    @Mock private SysRoleMapper roles;
    @Mock private AccountContactQueryService contacts;

    @Test
    void resolvesDistinctNonDisabledAccountsByPermissionCode() {
        when(roles.selectUserIdsByEnabledPermissionCode("report:data-quality:view"))
                .thenReturn(List.of(10L, 10L, 20L, 30L));
        when(contacts.findByUserId(10L)).thenReturn(Optional.of(
                new AccountContact(10L, "hr@example.com", "13800000000", "ACTIVE")));
        when(contacts.findByUserId(20L)).thenReturn(Optional.of(
                new AccountContact(20L, "former@example.com", "13900000000", "DISABLED")));
        when(contacts.findByUserId(30L)).thenReturn(Optional.empty());

        var result = service().findByPermissionCode(" report:data-quality:view ");

        assertThat(result).containsExactly(
                new com.flowora.hr.modules.permission.dto.PermissionRecipientAccount(
                        10L, "hr@example.com", "13800000000", "ACTIVE"));
    }

    @Test
    void resolvesLockedAndPasswordExpiredAccountsByRoleCode() {
        when(roles.selectUserIdsByEnabledRoleCode("HR_SPECIALIST")).thenReturn(List.of(11L, 12L));
        when(contacts.findByUserId(11L)).thenReturn(Optional.of(
                new AccountContact(11L, "locked@example.com", null, "LOCKED")));
        when(contacts.findByUserId(12L)).thenReturn(Optional.of(
                new AccountContact(12L, null, "13700000000", "PASSWORD_EXPIRED")));

        var result = service().findByRoleCode(" HR_SPECIALIST ");

        assertThat(result).extracting(item -> item.userId()).containsExactly(11L, 12L);
    }

    @Test
    void blankCodesReturnEmptyWithoutReadingAuthorizationTables() {
        assertThat(service().findByPermissionCode(" ")).isEmpty();
        assertThat(service().findByRoleCode(null)).isEmpty();
        verifyNoInteractions(roles, contacts);
    }

    private PermissionRecipientQueryServiceImpl service() {
        return new PermissionRecipientQueryServiceImpl(roles, contacts);
    }
}
