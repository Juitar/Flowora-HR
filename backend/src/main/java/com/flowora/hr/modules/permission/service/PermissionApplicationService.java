package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.model.PermissionContext;

public interface PermissionApplicationService {
    PermissionContext getPermissionContext(Long userId);

    void evictUser(Long userId);
}
