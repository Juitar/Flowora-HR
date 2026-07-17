package com.flowora.hr.modules.ai.tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.security.CurrentUser;

import java.util.Set;

public interface BusinessTool {
    String code();
    default String description() { return code(); }
    default String requiredAuthority() { return "ai:assistant:use"; }
    default Set<String> supportedRoutes() { return Set.of(); }
    default String riskLevel() { return "READ_ONLY"; }
    ToolResult execute(CurrentUser user, JsonNode input);
    record ToolResult(String status, JsonNode data, String evidence, String warning) {}
}
