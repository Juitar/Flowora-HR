package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.salary.service.AiSalaryReadFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public final class SalaryReadTools {
    private SalaryReadTools() { }
    private static String month(JsonNode input) { try { return YearMonth.parse(input == null ? "" : input.path("month").asText()).toString(); } catch (RuntimeException ignored) { return YearMonth.now().toString(); } }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, String route, String label) { return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(List.of(Map.of("type", "NAVIGATE", "label", label, "route", route))); }
    @Component @RequiredArgsConstructor public static class BatchStatusTool implements BusinessTool {
        private final AiSalaryReadFacade salary; private final ObjectMapper json;
        @Override public String code() { return "salary.batchStatus"; } @Override public String requiredAuthority() { return "salary:batch:calculate"; } @Override public String description() { return "读取权限范围内薪资批次状态"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { String month = month(input); return result(json, salary.batchStatuses(month, 20), "salary:batch-status:" + month, "/salary/batches?month=" + month, "查看薪资批次"); }
    }
    @Component @RequiredArgsConstructor public static class AnomalySummaryTool implements BusinessTool {
        private final AiSalaryReadFacade salary; private final ObjectMapper json;
        @Override public String code() { return "salary.anomalySummary"; } @Override public String requiredAuthority() { return "salary:batch:calculate"; } @Override public String description() { return "读取权限范围内薪资批次异常类型"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { String month = month(input); return result(json, salary.batchAnomalies(month, 20), "salary:anomalies:" + month, "/salary/batches?month=" + month, "查看薪资批次"); }
    }
    @Component @RequiredArgsConstructor public static class CostSummaryTool implements BusinessTool {
        private final AiSalaryReadFacade salary; private final ObjectMapper json;
        @Override public String code() { return "salary.costSummary"; } @Override public String requiredAuthority() { return "report:decision:view"; } @Override public String description() { return "读取正式口径的人力成本趋势摘要"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { String month = month(input); return result(json, salary.costSummary(month), "salary:cost:" + month, "/reports?month=" + month, "查看人力报表"); }
    }
}
