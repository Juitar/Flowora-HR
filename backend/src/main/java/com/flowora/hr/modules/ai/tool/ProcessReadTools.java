package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.service.ProcessQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Process tools delegate every visibility decision to ProcessQueryService's authenticated principal. */
public final class ProcessReadTools {
    private ProcessReadTools() { }

    private static Long instanceId(JsonNode input) {
        if (input == null || !input.path("instanceId").canConvertToLong()) return null;
        long value = input.path("instanceId").asLong();
        return value > 0 ? value : null;
    }

    private static List<Map<String, Object>> route(Long id, String label) {
        return List.of(Map.of("type", "NAVIGATE", "label", label, "route", "/approvals?instanceId=" + id));
    }

    @RequiredArgsConstructor
    private abstract static class BaseTool implements BusinessTool {
        final CurrentUserProvider users;
        final UserIdentityQueryService identities;
        final PermissionApplicationService permissions;
        final ProcessQueryService processes;
        final ObjectMapper json;

        AuthPrincipal principal(CurrentUser user) {
            if (user.employeeId() == null) throw new BusinessException(ErrorCodes.NOT_FOUND, "当前账号未绑定员工档案");
            PermissionContext context = permissions.getPermissionContext(user.userId());
            String name = identities.findActiveByUserId(user.userId()).map(UserIdentityQueryService.UserIdentity::displayName).orElse(user.username());
            return new AuthPrincipal(user.userId(), user.employeeId(), user.username(), name, 0, context.roleCodes(), context.permissionCodes());
        }

        ToolResult success(Object data, String evidence, List<Map<String, Object>> actions) {
            return new ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(actions);
        }
    }

    @Component
    public static class MyTodosTool extends BaseTool {
        public MyTodosTool(CurrentUserProvider users, UserIdentityQueryService identities, PermissionApplicationService permissions, ProcessQueryService processes, ObjectMapper json) { super(users, identities, permissions, processes, json); }
        @Override public String code() { return "process.myTodos"; }
        @Override public String description() { return "读取当前用户的审批待办"; }
        @Override public String requiredAuthority() { return "process:task:list"; }
        @Override public String dataScopePolicy() { return "PROCESS_PARTICIPANT_SCOPE"; }
        @Override public int maxResults() { return 20; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            var page = processes.myPending(1, maxResults(), null, null, principal(user));
            return success(Map.of("total", page.total(), "items", page.records()), "process:my-todos", List.of(Map.of("type", "NAVIGATE", "label", "查看审批待办", "route", "/approvals")));
        }
    }

    @Component
    public static class InstanceSummaryTool extends BaseTool {
        public InstanceSummaryTool(CurrentUserProvider users, UserIdentityQueryService identities, PermissionApplicationService permissions, ProcessQueryService processes, ObjectMapper json) { super(users, identities, permissions, processes, json); }
        @Override public String code() { return "process.instanceSummary"; }
        @Override public String description() { return "读取当前用户可见的审批实例摘要"; }
        @Override public String requiredAuthority() { return "process:instance:view"; }
        @Override public String dataScopePolicy() { return "PROCESS_PARTICIPANT_SCOPE"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long id = instanceId(input);
            if (id == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            return success(processes.detail(id, principal(user)), "process:instance:" + id, route(id, "查看审批详情"));
        }
    }

    @Component
    public static class HistorySummaryTool extends BaseTool {
        public HistorySummaryTool(CurrentUserProvider users, UserIdentityQueryService identities, PermissionApplicationService permissions, ProcessQueryService processes, ObjectMapper json) { super(users, identities, permissions, processes, json); }
        @Override public String code() { return "process.historySummary"; }
        @Override public String description() { return "读取当前用户的已办审批摘要"; }
        @Override public String requiredAuthority() { return "process:task:list"; }
        @Override public String dataScopePolicy() { return "PROCESS_PARTICIPANT_SCOPE"; }
        @Override public int maxResults() { return 20; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            var page = processes.myCompleted(1, maxResults(), null, null, null, principal(user));
            return success(Map.of("total", page.total(), "items", page.records()), "process:my-history", List.of(Map.of("type", "NAVIGATE", "label", "查看审批记录", "route", "/approvals")));
        }
    }
}
