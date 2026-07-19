package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.organization.dto.MergeDepartmentPreviewRequest;
import com.flowora.hr.modules.organization.service.DepartmentService;
import com.flowora.hr.modules.organization.service.OrganizationCommandService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.service.PositionService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.organization.vo.PositionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.LocalDateTime;

/** Read-only organization lookup and merge precheck tools. */
public final class OrganizationReadTools {
    private OrganizationReadTools() { }

    private static Long id(JsonNode input, String name) {
        if (input == null || !input.path(name).canConvertToLong()) return null;
        long value = input.path(name).asLong();
        return value > 0 ? value : null;
    }

    private static Long departmentId(JsonNode input, String idField, String nameField, OrganizationQueryService organizations) {
        Long id = id(input, idField);
        if (id != null) return id;
        String name = input == null ? "" : input.path(nameField).asText("").trim();
        if (name.isBlank()) return null;
        List<com.flowora.hr.modules.organization.vo.DepartmentVO> matches = new java.util.ArrayList<>();
        collect(organizations.departmentTree(LocalDateTime.now()), name, matches);
        return matches.size() == 1 ? matches.getFirst().id() : null;
    }

    private static void collect(List<com.flowora.hr.modules.organization.vo.DepartmentVO> items, String name,
                                List<com.flowora.hr.modules.organization.vo.DepartmentVO> matches) {
        for (var item : items) {
            if (name.equals(item.name()) || name.equalsIgnoreCase(item.code())) matches.add(item);
            if (item.children() != null) collect(item.children(), name, matches);
        }
    }

    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence, List<Map<String, Object>> actions) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null).withActions(actions);
    }

    @Component
    @RequiredArgsConstructor
    public static class DepartmentSummaryTool implements BusinessTool {
        private final DepartmentService departments;
        private final OrganizationQueryService organizations;
        private final ObjectMapper json;
        @Override public String code() { return "org.departmentSummary"; }
        @Override public String description() { return "读取部门摘要"; }
        @Override public String requiredAuthority() { return "org:dept:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_ORGANIZATION_SCOPE"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"departmentId\":{\"type\":\"integer\"},\"departmentName\":{\"type\":\"string\"}}}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long departmentId = departmentId(input, "departmentId", "departmentName", organizations);
            if (departmentId == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            DepartmentVO value = departments.get(departmentId);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("departmentId", value.id()); data.put("name", value.name()); data.put("code", value.code());
            data.put("parentId", value.parentId()); data.put("managerName", value.managerName()); data.put("employeeCount", value.employeeCount());
            return result(json, data, "organization:department:" + departmentId,
                    List.of(Map.of("type", "NAVIGATE", "label", "查看部门", "route", "/organization/tree?departmentId=" + departmentId)));
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class PositionSummaryTool implements BusinessTool {
        private final PositionService positions;
        private final ObjectMapper json;
        @Override public String code() { return "org.positionSummary"; }
        @Override public String description() { return "读取职位摘要"; }
        @Override public String requiredAuthority() { return "org:position:view"; }
        @Override public String dataScopePolicy() { return "ORIGINAL_ORGANIZATION_SCOPE"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"positionId\":{\"type\":\"integer\"}},\"required\":[\"positionId\"]}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long positionId = id(input, "positionId");
            if (positionId == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED");
            PositionVO value = positions.get(positionId);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("positionId", value.id()); data.put("name", value.name()); data.put("sequence", value.sequence());
            data.put("departmentId", value.departmentId()); data.put("departmentName", value.departmentName()); data.put("levelRange", value.levelRange());
            return result(json, data, "organization:position:" + positionId,
                    List.of(Map.of("type", "NAVIGATE", "label", "查看职位", "route", "/organization/positions?positionId=" + positionId)));
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class MergePreviewTool implements BusinessTool {
        private final OrganizationCommandService organization;
        private final OrganizationQueryService organizations;
        private final ObjectMapper json;
        @Override public String code() { return "org.mergePreview"; }
        @Override public String description() { return "预检两个部门的合并影响，不执行合并"; }
        @Override public String requiredAuthority() { return "org:dept:merge"; }
        @Override public String riskLevel() { return "READ_ONLY_PRECHECK"; }
        @Override public String inputSchema() { return "{\"type\":\"object\",\"properties\":{\"sourceId\":{\"type\":\"integer\"},\"targetId\":{\"type\":\"integer\"},\"sourceName\":{\"type\":\"string\"},\"targetName\":{\"type\":\"string\"}}}"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Long sourceId = departmentId(input, "sourceId", "sourceName", organizations); Long targetId = departmentId(input, "targetId", "targetName", organizations);
            if (sourceId == null || targetId == null || sourceId.equals(targetId)) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_INVALID");
            var value = organization.previewMerge(new MergeDepartmentPreviewRequest(sourceId, targetId));
            return result(json, Map.of("sourceDepartmentId", sourceId, "targetDepartmentId", targetId,
                            "affectedEmployeeCount", value.affectedEmployeeCount(), "childDepartmentCount", value.childDeptCount(), "warnings", value.warnings()),
                    "organization:merge-preview:" + sourceId + ":" + targetId,
                    List.of(Map.of("type", "NAVIGATE", "label", "查看部门", "route", "/organization/tree?departmentId=" + sourceId)));
        }
    }
}
