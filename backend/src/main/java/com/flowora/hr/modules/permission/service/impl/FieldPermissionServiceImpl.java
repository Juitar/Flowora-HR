package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.permission.entity.SysRoleFieldPermission;
import com.flowora.hr.modules.permission.mapper.SysRoleFieldPermissionMapper;
import com.flowora.hr.modules.permission.model.FieldDecision;
import com.flowora.hr.modules.permission.model.FieldPermissionDecision;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.FieldPermissionService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class FieldPermissionServiceImpl implements FieldPermissionService {
    private static final List<String> ACTIONS = List.of("HIDDEN", "MASKED", "READABLE", "EDITABLE");
    private final SysRoleFieldPermissionMapper mapper;
    private final PermissionApplicationService permissions;

    public FieldPermissionServiceImpl(SysRoleFieldPermissionMapper mapper,
                                      PermissionApplicationService permissions) {
        this.mapper = mapper;
        this.permissions = permissions;
    }

    @Override
    public FieldPermissionDecision decideFields(Long userId, String resourceCode, Set<String> fieldCodes) {
        if (userId == null || resourceCode == null || resourceCode.isBlank()
                || fieldCodes == null || fieldCodes.isEmpty() || fieldCodes.size() > 200) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN,
                    "字段权限判定参数不合法", HttpStatus.BAD_REQUEST);
        }
        Map<String, FieldDecision> decisions = new LinkedHashMap<>();
        fieldCodes.forEach(field -> decisions.put(field, new FieldDecision("HIDDEN", null)));
        for (SysRoleFieldPermission permission : mapper.selectEnabledByUserAndResource(userId, resourceCode)) {
            if (!fieldCodes.contains(permission.getFieldCode())) continue;
            int rank = ACTIONS.indexOf(permission.getPermissionAction());
            if (rank < 0) continue;
            FieldDecision current = decisions.get(permission.getFieldCode());
            if (rank > ACTIONS.indexOf(current.action())) {
                decisions.put(permission.getFieldCode(), new FieldDecision(
                        permission.getPermissionAction(), permission.getMaskType()));
            }
        }
        int version = permissions.getPermissionContext(userId).permissionVersion();
        return new FieldPermissionDecision(decisions, version);
    }
}
