package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.model.FieldPermissionDecision;

import java.util.Set;

public interface FieldPermissionService {
    FieldPermissionDecision decideFields(Long userId, String resourceCode, Set<String> fieldCodes);
}
