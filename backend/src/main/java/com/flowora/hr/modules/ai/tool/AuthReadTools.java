package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import com.flowora.hr.modules.system.service.LoginLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AuthReadTools {
    private AuthReadTools() { }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, String label) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(List.of(Map.of("type", "NAVIGATE", "label", label, "route", "/profile")));
    }
    @Component @RequiredArgsConstructor
    public static class SecuritySummaryTool implements BusinessTool {
        private final ProfileDataFacade profiles; private final ObjectMapper json;
        @Override public String code() { return "auth.mySecuritySummary"; }
        @Override public String requiredAuthority() { return "profile:security:manage"; }
        @Override public String description() { return "读取本人账号安全状态摘要，不含凭据或验证码"; }
        @Override public String maskPolicy() { return "NO_CREDENTIALS_OR_DEVICES"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Map<String, Object> source = profiles.profile(user.employeeId()); Map<String, Object> data = new LinkedHashMap<>();
            data.put("accountStatus", source.get("accountStatus")); data.put("employeeStatus", source.get("status"));
            data.put("securitySettingsRoute", "/profile");
            return result(json, data, "auth:security:" + user.userId(), "查看账号安全");
        }
    }
    @Component @RequiredArgsConstructor
    public static class LoginSummaryTool implements BusinessTool {
        private final LoginLogQueryService logs; private final ObjectMapper json;
        @Override public String code() { return "auth.myLoginSummary"; }
        @Override public String requiredAuthority() { return "profile:security:manage"; }
        @Override public String description() { return "读取本人最近登录结果摘要"; }
        @Override public String maskPolicy() { return "NO_FULL_DEVICE_OR_IP"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            var recent = logs.byUser(user.userId(), 5).stream().map(value -> {
                Map<String, Object> item = new LinkedHashMap<>(); item.put("result", value.getLoginResult()); item.put("time", value.getLoginTime()); item.put("failure", value.getFailReason()); return item;
            }).toList();
            return result(json, Map.of("recent", recent, "count", recent.size()), "auth:login:" + user.userId(), "查看登录记录");
        }
    }
}
