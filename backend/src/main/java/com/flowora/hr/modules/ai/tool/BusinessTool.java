package com.flowora.hr.modules.ai.tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.security.CurrentUser;

import java.util.Set;
import java.time.Duration;

public interface BusinessTool {
    String code();
    default String description() { return code(); }
    default String version() { return "1.0"; }
    default String inputSchema() { return "{\"type\":\"object\",\"additionalProperties\":false}"; }
    default String outputSchema() { return "{\"type\":\"object\"}"; }
    default String requiredAuthority() { return "ai:assistant:use"; }
    default Set<String> requiredAuthorities() { return Set.of(requiredAuthority()); }
    default boolean authorized(CurrentUser user) { return requiredAuthorities().stream().anyMatch(user::hasAuthority); }
    default Set<String> supportedRoutes() { return Set.of(); }
    default String riskLevel() { return "READ_ONLY"; }
    default String dataScopePolicy() { return "CURRENT_USER"; }
    default String maskPolicy() { return "MINIMUM_FIELDS"; }
    default Duration timeout() { return Duration.ofSeconds(3); }
    default int maxResults() { return 20; }
    ToolResult execute(CurrentUser user, JsonNode input);
    record ToolResult(String status, JsonNode data, String evidence, String warning) {}
}
