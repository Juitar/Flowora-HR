package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.transfer.dto.TransferListQuery;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class TransferReadTools {
    private TransferReadTools() { }
    private static Long id(JsonNode input) { if (input == null || !input.path("processId").canConvertToLong()) return null; long id = input.path("processId").asLong(); return id > 0 ? id : null; }
    private static Long resolveId(JsonNode input, TransferApplicationService transfers) {
        Long id = id(input); if (id != null) return id;
        String processNo = input == null ? "" : input.path("processNo").asText("").trim();
        if (processNo.isBlank()) return null;
        var page = transfers.page(new TransferListQuery(null, null, 1, 200, "updateTime", "DESC"));
        return page.getRecords().stream().filter(item -> processNo.equalsIgnoreCase(item.processNo())).map(item -> item.processId()).findFirst().orElse(null);
    }
    private static Long employeeId(JsonNode input) { if (input == null || !input.path("employeeId").canConvertToLong()) return null; long id = input.path("employeeId").asLong(); return id > 0 ? id : null; }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, String route, String label) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(List.of(Map.of("type", "NAVIGATE", "label", label, "route", route)));
    }
    @Component @RequiredArgsConstructor
    public static class PendingRegularizationTool implements BusinessTool {
        private final TransferApplicationService transfers; private final ObjectMapper json;
        @Override public String code() { return "transfer.pendingRegularization"; }
        @Override public String requiredAuthority() { return "emp-flow:transfer:view"; }
        @Override public String description() { return "读取权限范围内即将到期的转正提醒"; }
        @Override public int maxResults() { return 20; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { return result(json, transfers.pendingProbation().stream().limit(maxResults()).toList(), "transfer:pending-regularization", "/hr/flows", "查看入转调离"); }
    }
    @Component @RequiredArgsConstructor
    public static class InstanceSummaryTool implements BusinessTool {
        private final TransferApplicationService transfers; private final ObjectMapper json;
        @Override public String code() { return "transfer.instanceSummary"; }
        @Override public String requiredAuthority() { return "emp-flow:transfer:view"; }
        @Override public String description() { return "读取权限范围内入转调离或指定员工离职流程摘要"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"processId\":{\"type\":\"integer\"},\"processNo\":{\"type\":\"string\"},\"employeeId\":{\"type\":\"integer\"}}}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { Long employeeId = employeeId(input); if (employeeId != null) { List<?> items = transfers.resignationProcesses(employeeId); return result(json, Map.of("employeeId", employeeId, "items", items, "count", items.size()), "transfer:resignation:" + employeeId, "/hr/flows", "查看离职流程"); } Long id = resolveId(input, transfers); return id == null ? new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED") : result(json, transfers.detail(id), "transfer:instance:" + id, "/hr/flows/" + id, "查看异动流程"); }
    }
    @Component @RequiredArgsConstructor
    public static class StagnationSummaryTool implements BusinessTool {
        private final TransferApplicationService transfers; private final ObjectMapper json;
        @Override public String code() { return "transfer.stagnationSummary"; }
        @Override public String requiredAuthority() { return "emp-flow:transfer:view"; }
        @Override public String description() { return "读取权限范围内停滞的入转调离流程"; }
        @Override public int maxResults() { return 20; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            int hours = input == null ? 48 : Math.max(24, Math.min(168, input.path("hours").asInt(48)));
            var page = transfers.page(new TransferListQuery(null, null, 1, maxResults(), "updateTime", "ASC"));
            var items = page.getRecords().stream().filter(item -> item.updateTime() != null && item.updateTime().isBefore(LocalDateTime.now().minusHours(hours))).toList();
            return result(json, Map.of("hours", hours, "items", items), "transfer:stagnation:" + hours, "/hr/flows", "查看异动流程");
        }
    }
}
