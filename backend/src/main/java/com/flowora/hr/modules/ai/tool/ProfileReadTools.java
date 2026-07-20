package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProfileReadTools {
    private ProfileReadTools() { }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, String label, String route) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(
                List.of(Map.of("type", "NAVIGATE", "label", label, "route", route)));
    }

    @Component @RequiredArgsConstructor
    public static class OverviewTool implements BusinessTool {
        private final ProfileDataFacade profiles; private final ObjectMapper json;
        @Override public String code() { return "profile.overview"; }
        @Override public String description() { return "读取本人档案与账号状态摘要"; }
        @Override public String requiredAuthority() { return "profile:me:view"; }
        @Override public String dataScopePolicy() { return "SELF"; }
        @Override public String maskPolicy() { return "PROFILE_MINIMUM_FIELDS"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Map<String, Object> source = profiles.profile(user.employeeId());
            Map<String, Object> data = new LinkedHashMap<>();
            for (String key : List.of("employeeId", "employeeNo", "accountStatus", "status", "hireDate", "version")) data.put(key, source.get(key));
            return result(json, data, "profile:overview", "查看个人中心", "/profile");
        }
    }

    @Component @RequiredArgsConstructor
    public static class UpcomingItemsTool implements BusinessTool {
        private final AiTodoFacade todos; private final ObjectMapper json;
        @Override public String code() { return "profile.upcomingItems"; }
        @Override public String description() { return "聚合本人待办、申请、工资条和通知提醒"; }
        @Override public String requiredAuthority() { return "ai:assistant:todo:view"; }
        @Override public String dataScopePolicy() { return "SELF_WITH_PER_SOURCE_FALLBACK"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            return result(json, todos.currentUserTodos(), "profile:upcoming-items", "查看个人中心", "/profile");
        }
    }
}
