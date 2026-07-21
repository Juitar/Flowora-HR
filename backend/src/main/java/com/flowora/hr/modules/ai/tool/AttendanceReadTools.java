package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.attendance.service.AiAttendanceReadFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public final class AttendanceReadTools {
    private AttendanceReadTools() { }
    private static String month(JsonNode input) {
        try { return YearMonth.parse(input == null ? "" : input.path("month").asText()).toString(); }
        catch (RuntimeException ignored) { return YearMonth.now().toString(); }
    }
    private static Long employeeId(JsonNode input) {
        if (input == null || !input.path("employeeId").canConvertToLong()) return null;
        long value = input.path("employeeId").asLong(); return value > 0 ? value : null;
    }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, String route) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(
                List.of(Map.of("type", "NAVIGATE", "label", "查看考勤详情", "route", route)));
    }

    @Component @RequiredArgsConstructor
    public static class EmployeeSummaryTool implements BusinessTool {
        private final AiAttendanceReadFacade attendance; private final ObjectMapper json;
        @Override public String code() { return "attendance.employeeSummary"; }
        @Override public String description() { return "读取权限范围内员工月度考勤摘要"; }
        @Override public String requiredAuthority() { return "att:summary:review"; }
        @Override public String dataScopePolicy() { return "ATTENDANCE_EMPLOYEE_SCOPE"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long id = employeeId(input); if (id == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            String month = month(input); return result(json, attendance.employeeSummary(id, month), "attendance:employee:" + id + ":" + month,
                    "/attendance/monthly-summaries?employeeId=" + id + "&month=" + month);
        }
    }

    @Component @RequiredArgsConstructor
    public static class LeaveBalanceTool implements BusinessTool {
        private final AiAttendanceReadFacade attendance; private final ObjectMapper json;
        @Override public String code() { return "attendance.leaveBalance"; }
        @Override public String description() { return "读取本人假期余额"; }
        @Override public String requiredAuthority() { return "att:leave:apply"; }
        @Override public java.util.Set<String> requiredAuthorities() { return java.util.Set.of("att:leave:apply", "report:personal:view"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            String month = month(input); return result(json, attendance.leaveBalance(YearMonth.parse(month).getYear()), "attendance:leave-balance:" + month,
                    "/attendance/records?month=" + month);
        }
    }

    @Component @RequiredArgsConstructor
    public static class AnomalySummaryTool implements BusinessTool {
        private final AiAttendanceReadFacade attendance; private final ObjectMapper json;
        @Override public String code() { return "attendance.anomalySummary"; }
        @Override public String description() { return "读取权限范围内月度考勤异常摘要"; }
        @Override public String requiredAuthority() { return "att:summary:review"; }
        @Override public String dataScopePolicy() { return "ATTENDANCE_EMPLOYEE_SCOPE"; }
        @Override public int maxResults() { return 20; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            String month = month(input); return result(json, attendance.anomalies(month, maxResults()), "attendance:anomalies:" + month,
                    "/attendance/monthly-summaries?month=" + month);
        }
    }
}
