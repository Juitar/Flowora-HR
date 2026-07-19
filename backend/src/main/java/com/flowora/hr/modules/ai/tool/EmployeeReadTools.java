package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.employee.dto.EmployeeListQuery;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeDetailVO;
import com.flowora.hr.modules.employee.vo.EmployeeListItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only employee tools deliberately reuse the directory service's scope and field checks. */
public final class EmployeeReadTools {
    private EmployeeReadTools() {}

    private static Long employeeId(JsonNode input) {
        if (input == null || !input.path("employeeId").canConvertToLong()) return null;
        long value = input.path("employeeId").asLong();
        return value > 0 ? value : null;
    }

    private static String keyword(JsonNode input) {
        String value = input == null ? "" : input.path("keyword").asText("").trim();
        return value.length() > 64 ? value.substring(0, 64) : value;
    }

    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null);
    }

    private static Map<String, Object> summary(EmployeeDetailVO detail) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("employeeId", detail.id());
        value.put("employeeNo", detail.employeeNo());
        value.put("name", detail.personalInfo() == null ? null : detail.personalInfo().name());
        value.put("accountStatus", detail.accountStatus());
        value.put("status", detail.status());
        value.put("hireDate", detail.hireDate());
        if (detail.workInfo() != null) {
            value.put("departmentId", detail.workInfo().departmentId());
            value.put("positionId", detail.workInfo().positionId());
            value.put("jobLevel", detail.workInfo().jobLevel());
            value.put("workLocation", detail.workInfo().workLocation());
        }
        value.put("route", "/organization/employees?employeeId=" + detail.id());
        return value;
    }

    @Component
    @RequiredArgsConstructor
    public static class SearchTool implements BusinessTool {
        private final EmployeeQueryService employees;
        private final ObjectMapper json;
        @Override public String code() { return "employee.search"; }
        @Override public String description() { return "只读搜索员工候选列表，适用于查找人员；不用于发起、办理或起草离职等业务草稿"; }
        @Override public String requiredAuthority() { return "emp:detail:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_EMPLOYEE_SCOPE"; }
        @Override public String maskPolicy() { return "DIRECTORY_MINIMUM_FIELDS"; }
        @Override public int maxResults() { return 5; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"keyword\":{\"type\":\"string\",\"maxLength\":64}},\"required\":[\"keyword\"]}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            String keyword = keyword(input);
            if (keyword.isBlank()) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            List<Map<String, Object>> matches = employees.page(new EmployeeListQuery(keyword, null, null, null,
                    null, null, null, 1, maxResults(), "name", "ASC")).records().stream().map(item -> candidate(item)).toList();
            List<Map<String, Object>> actions = matches.stream().map(match -> Map.<String, Object>of(
                    "type", "NAVIGATE", "label", "查看档案：" + match.get("name"), "route", match.get("route"))).toList();
            return result(json, Map.of("keyword", keyword, "candidates", matches, "count", matches.size()), "employee:search:" + keyword)
                    .withActions(actions);
        }

        private Map<String, Object> candidate(EmployeeListItemVO item) {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("employeeId", item.getId()); value.put("employeeNo", item.getEmployeeNo());
            value.put("name", item.getName()); value.put("departmentName", item.getDepartmentName());
            value.put("positionName", item.getPositionName()); value.put("status", item.getStatus());
            value.put("route", "/organization/employees?employeeId=" + item.getId());
            return value;
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class SummaryTool implements BusinessTool {
        private final EmployeeQueryService employees;
        private final ObjectMapper json;
        @Override public String code() { return "employee.summary"; }
        @Override public String description() { return "只读查看权限范围内员工档案摘要；不用于发起、办理或起草离职等业务草稿"; }
        @Override public String requiredAuthority() { return "emp:detail:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_EMPLOYEE_SCOPE"; }
        @Override public String maskPolicy() { return "EMPLOYEE_FIELD_POLICY"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"employeeId\":{\"type\":\"integer\"}},\"required\":[\"employeeId\"]}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long id = employeeId(input);
            if (id == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            return result(json, summary(employees.detail(id)), "employee:" + id).withActions(profileAction(id));
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class CompletenessTool implements BusinessTool {
        private final EmployeeQueryService employees;
        private final ObjectMapper json;
        @Override public String code() { return "employee.completeness"; }
        @Override public String description() { return "检查权限范围内员工档案的非敏感完整度"; }
        @Override public String requiredAuthority() { return "emp:detail:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_EMPLOYEE_SCOPE"; }
        @Override public String maskPolicy() { return "NO_SENSITIVE_FIELDS"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"employeeId\":{\"type\":\"integer\"}},\"required\":[\"employeeId\"]}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long id = employeeId(input);
            if (id == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            EmployeeDetailVO detail = employees.detail(id);
            List<String> missing = new ArrayList<>();
            if (detail.personalInfo() == null || blank(detail.personalInfo().name())) missing.add("name");
            if (detail.personalInfo() == null || blank(detail.personalInfo().email())) missing.add("email");
            if (detail.workInfo() == null || detail.workInfo().departmentId() == null) missing.add("departmentId");
            if (detail.workInfo() == null || detail.workInfo().positionId() == null) missing.add("positionId");
            if (detail.workInfo() == null || blank(detail.workInfo().jobLevel())) missing.add("jobLevel");
            return result(json, Map.of("employeeId", id, "complete", missing.isEmpty(), "missingFields", missing,
                    "route", "/organization/employees?employeeId=" + id), "employee:" + id).withActions(profileAction(id));
        }

        private boolean blank(String value) { return value == null || value.isBlank(); }
    }

    @Component
    @RequiredArgsConstructor
    public static class ChangeSummaryTool implements BusinessTool {
        private final EmployeeQueryService employees;
        private final ObjectMapper json;
        @Override public String code() { return "employee.changeSummary"; }
        @Override public String description() { return "读取权限范围内员工近期变更摘要"; }
        @Override public String requiredAuthority() { return "emp:detail:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_EMPLOYEE_SCOPE"; }
        @Override public String maskPolicy() { return "CHANGE_SUMMARY_ONLY"; }
        @Override public int maxResults() { return 10; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"employeeId\":{\"type\":\"integer\"}}}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long id = employeeId(input);
            if (id == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            return result(json, Map.of("employeeId", id, "changes", employees.changeLogs(id, 1, maxResults()).getRecords(),
                    "route", "/organization/employees?employeeId=" + id, "dataAsOf", LocalDateTime.now().toString()), "employee:" + id).withActions(profileAction(id));
        }
    }

    private static List<Map<String, Object>> profileAction(Long id) {
        return List.of(Map.of("type", "NAVIGATE", "label", "查看员工档案", "route", "/organization/employees?employeeId=" + id));
    }
}
