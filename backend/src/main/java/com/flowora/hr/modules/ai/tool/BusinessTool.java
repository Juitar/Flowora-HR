package com.flowora.hr.modules.ai.tool;
import com.fasterxml.jackson.databind.JsonNode; import com.flowora.hr.common.security.CurrentUser;
public interface BusinessTool { String code(); ToolResult execute(CurrentUser user, JsonNode input); record ToolResult(String status, JsonNode data, String evidence, String warning) {} }
