package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.modules.auth.dto.AccountContact;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.service.AccountContactQueryService;
import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PermissionRecipientQueryServiceImpl implements PermissionRecipientQueryService {
    private final SysRoleMapper roles;
    private final AccountContactQueryService contacts;

    public PermissionRecipientQueryServiceImpl(SysRoleMapper roles,
                                               AccountContactQueryService contacts) {
        this.roles = roles;
        this.contacts = contacts;
    }

    @Override
    public List<PermissionRecipientAccount> findByPermissionCode(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) return List.of();
        return resolve(roles.selectUserIdsByEnabledPermissionCode(permissionCode.trim()));
    }

    @Override
    public List<PermissionRecipientAccount> findByRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) return List.of();
        return resolve(roles.selectUserIdsByEnabledRoleCode(roleCode.trim()));
    }

    private List<PermissionRecipientAccount> resolve(List<Long> userIds) {
        return userIds.stream()
                .distinct()
                .map(contacts::findByUserId)
                .flatMap(java.util.Optional::stream)
                .filter(contact -> !AccountStatus.DISABLED.name().equals(contact.accountStatus()))
                .map(this::toRecipient)
                .toList();
    }

    private PermissionRecipientAccount toRecipient(AccountContact contact) {
        return new PermissionRecipientAccount(contact.userId(), contact.email(), contact.mobile(),
                contact.accountStatus());
    }
}
