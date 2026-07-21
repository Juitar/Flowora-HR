package com.flowora.hr.modules.permission.service;

public interface PermissionAccountProvisioningService {
    void assignInitialRole(Long userId, String roleCode);
}
