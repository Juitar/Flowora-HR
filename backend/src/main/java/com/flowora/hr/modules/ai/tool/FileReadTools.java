package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.file.service.FileAttachmentApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FileReadTools {
    private FileReadTools() { }
    private static Long id(JsonNode input, String field) { if (input == null || !input.path(field).canConvertToLong()) return null; long id = input.path(field).asLong(); return id > 0 ? id : null; }
    private static String type(JsonNode input) { String value = input == null ? "" : input.path("businessType").asText("").trim(); return value.matches("[A-Z_]{1,64}") ? value : ""; }
    private static List<Map<String, Object>> metadata(FileAttachmentApplicationService files, String type, Long id) { return files.list(type, id).stream().limit(20).map(file -> { Map<String, Object> item = new LinkedHashMap<>(); item.put("fileId", file.getId()); item.put("name", file.getOriginalName()); item.put("extension", file.getFileExt()); item.put("contentType", file.getContentType()); item.put("size", file.getFileSize()); item.put("status", file.getFileStatus()); return item; }).toList(); }
    private static Map<String, Object> metadata(com.flowora.hr.modules.file.entity.FileAttachment file) { Map<String, Object> item = new LinkedHashMap<>(); item.put("fileId", file.getId()); item.put("name", file.getOriginalName()); item.put("extension", file.getFileExt()); item.put("contentType", file.getContentType()); item.put("size", file.getFileSize()); item.put("status", file.getFileStatus()); return item; }
    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence) { return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null); }
    @Component @RequiredArgsConstructor public static class MetadataSummaryTool implements BusinessTool {
        private final FileAttachmentApplicationService files; private final ObjectMapper json;
        @Override public String code() { return "file.metadataSummary"; } @Override public String requiredAuthority() { return "file:download"; } @Override public String description() { return "按已授权业务对象读取附件元数据，不读取正文或下载链接"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { Long fileId = id(input, "fileId"); if (fileId != null) return result(json, Map.of("files", List.of(metadata(files.get(fileId)))), "file:" + fileId); String type = type(input); Long businessId = id(input, "businessId"); if (type.isBlank() || businessId == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED"); return result(json, Map.of("files", metadata(files, type, businessId)), "file:business:" + type + ":" + businessId); }
    }
    @Component @RequiredArgsConstructor public static class TaskStatusTool implements BusinessTool {
        private final FileAttachmentApplicationService files; private final ObjectMapper json;
        @Override public String code() { return "file.taskStatus"; } @Override public String requiredAuthority() { return "file:download"; } @Override public String description() { return "按已授权业务对象读取附件处理状态"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { Long fileId = id(input, "fileId"); if (fileId != null) return result(json, Map.of("files", List.of(status(metadata(files.get(fileId))))), "file:" + fileId); String type = type(input); Long businessId = id(input, "businessId"); if (type.isBlank() || businessId == null) return new ToolResult("BLOCKED", null, null, "TOOL_INPUT_REQUIRED"); return result(json, Map.of("files", metadata(files, type, businessId).stream().map(FileReadTools::status).toList()), "file:status:" + type + ":" + businessId); }
    }
    private static Map<String, Object> status(Map<String, Object> value) { Map<String, Object> item = new LinkedHashMap<>(); item.put("fileId", value.get("fileId")); item.put("name", value.get("name")); item.put("status", value.get("status")); return item; }
}
