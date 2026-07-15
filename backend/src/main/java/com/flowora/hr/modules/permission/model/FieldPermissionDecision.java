package com.flowora.hr.modules.permission.model;

import java.util.Map;

public record FieldPermissionDecision(Map<String, FieldDecision> decisions, int permissionVersion) {
    public FieldPermissionDecision {
        decisions = Map.copyOf(decisions);
    }
}
