package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class PermissionReadTools {
    private PermissionReadTools() { }
    private static Long id(JsonNode input, String name) { if (input == null || !input.path(name).canConvertToLong()) return null; long id = input.path(name).asLong(); return id > 0 ? id : null; }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence) { return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(List.of(Map.of("type", "NAVIGATE", "label", "查看权限配置", "route", "/system/roles"))); }
    @Component @RequiredArgsConstructor
    public static class CapabilitySummaryTool implements BusinessTool {
        private final PermissionApplicationService permissions; private final ObjectMapper json;
        @Override public String code() { return "permission.myCapabilitySummary"; }
        @Override public String requiredAuthority() { return "auth:user:current"; }
        @Override public String description() { return "仅在用户明确询问本人角色、权限、菜单或数据范围时读取摘要；不能用于代替其他系统、审计、业务或管理查询"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { var value = permissions.getPermissionContext(user.userId()); return result(json, Map.of("roles", value.roleCodes(), "permissionCount", value.permissionCodes().size(), "dataScope", value.dataScope(), "permissionVersion", value.permissionVersion()), "permission:current-user"); }
    }
    @Component @RequiredArgsConstructor
    public static class RoleDiffSummaryTool implements BusinessTool {
        private final PermissionManagementService permissions; private final ObjectMapper json;
        @Override public String code() { return "permission.roleDiffSummary"; }
        @Override public String requiredAuthority() { return "sys:role:list"; }
        @Override public String description() { return "比较两个角色的权限差异，不授予权限"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long left = id(input, "leftRoleId"), right = id(input, "rightRoleId"); if (left == null || right == null || left.equals(right)) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_INVALID");
            var a = permissions.roleDetail(left); var b = permissions.roleDetail(right);
            Set<String> ap = a.permissionIds().stream().collect(Collectors.toSet()), bp = b.permissionIds().stream().collect(Collectors.toSet());
            return result(json, Map.of("leftRoleId", left, "rightRoleId", right, "onlyLeft", ap.stream().filter(value -> !bp.contains(value)).sorted().toList(), "onlyRight", bp.stream().filter(value -> !ap.contains(value)).sorted().toList()), "permission:role-diff:" + left + ":" + right);
        }
    }
}
