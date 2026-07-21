package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.model.PermissionContext;
import java.util.List;

public interface PermissionApplicationService {
    PermissionContext getPermissionContext(Long userId);
    List<Long> findUserIdsByRoleCode(String roleCode);

    void evictUser(Long userId);
}
