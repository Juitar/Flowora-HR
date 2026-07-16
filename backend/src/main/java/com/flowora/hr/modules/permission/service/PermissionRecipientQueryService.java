package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;

import java.util.List;

public interface PermissionRecipientQueryService {
    List<PermissionRecipientAccount> findByPermissionCode(String permissionCode);

    List<PermissionRecipientAccount> findByRoleCode(String roleCode);
}
