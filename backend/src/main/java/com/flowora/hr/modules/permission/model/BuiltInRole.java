package com.flowora.hr.modules.permission.model;

import java.util.Set;

public enum BuiltInRole {
    SYSTEM_ADMIN,
    HR_SPECIALIST,
    FINANCE_SPECIALIST,
    DEPARTMENT_MANAGER,
    CEO,
    EMPLOYEE;

    private static final Set<String> CODES = Set.of(
            SYSTEM_ADMIN.name(), HR_SPECIALIST.name(), FINANCE_SPECIALIST.name(),
            DEPARTMENT_MANAGER.name(), CEO.name(), EMPLOYEE.name());

    public static boolean isValid(String code) {
        return CODES.contains(code);
    }
}
