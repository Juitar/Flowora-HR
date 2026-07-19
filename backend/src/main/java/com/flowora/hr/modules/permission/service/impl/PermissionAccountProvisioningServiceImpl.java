package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.entity.SysUserRole;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.mapper.SysUserRoleMapper;
import com.flowora.hr.modules.permission.model.BuiltInRole;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.PermissionAccountProvisioningService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionAccountProvisioningServiceImpl implements PermissionAccountProvisioningService {
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final AccountAuthorizationService accountAuthorizations;

    public PermissionAccountProvisioningServiceImpl(SysRoleMapper roleMapper,
                                                     SysUserRoleMapper userRoleMapper,
                                                     AccountAuthorizationService accountAuthorizations) {
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.accountAuthorizations = accountAuthorizations;
    }

    @Override
    @Transactional
    public void assignInitialRole(Long userId, String roleCode) {
        if (accountAuthorizations.findByUserId(userId).isEmpty()) {
            throw new BusinessException(PermissionErrorCode.NOT_FOUND, "User does not exist", HttpStatus.NOT_FOUND);
        }
        if (!BuiltInRole.isValid(roleCode)) {
            throw unavailable();
        }
        SysRole role = roleMapper.selectEnabledBuiltInByCode(roleCode);
        if (role == null) {
            throw unavailable();
        }
        SysUserRole relation = new SysUserRole();
        relation.setUserId(userId);
        relation.setRoleId(role.getId());
        relation.setIsDeleted(false);
        if (userRoleMapper.insert(relation) != 1) {
            throw unavailable();
        }
    }

    private BusinessException unavailable() {
        return new BusinessException(PermissionErrorCode.INVALID_ROLE,
                "Default employee role is unavailable", HttpStatus.SERVICE_UNAVAILABLE);
    }
}
