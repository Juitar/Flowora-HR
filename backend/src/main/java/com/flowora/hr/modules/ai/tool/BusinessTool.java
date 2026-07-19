package com.flowora.hr.modules.ai.tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.security.CurrentUser;

import java.util.Set;
import java.util.List;
import java.util.Map;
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
    /** Routes only rank page suggestions; they never authorize a read-only tool. */
    default Set<String> suggestedRoutes() { return Set.of(); }
    default String riskLevel() { return "READ_ONLY"; }
    default String dataScopePolicy() { return "CURRENT_USER"; }
    default String maskPolicy() { return "MINIMUM_FIELDS"; }
    default Duration timeout() { return Duration.ofSeconds(3); }
    default int maxResults() { return 20; }
    ToolResult execute(CurrentUser user, JsonNode input);
    /**
     * The four-field constructor remains for existing tools. New tools return structured actions,
     * warnings and data time so SSE consumers never need to interpret raw business JSON.
     */
    record ToolResult(String status, JsonNode data, String evidence, String warning,
                      List<Map<String, Object>> allowedActions, List<String> warnings, String dataAsOf) {
        public ToolResult(String status, JsonNode data, String evidence, String warning) {
            this(status, data, evidence, warning, List.of(), warning == null ? List.of() : List.of(warning), null);
        }

        public ToolResult withActions(List<Map<String, Object>> actions) {
            return new ToolResult(status, data, evidence, warning, List.copyOf(actions), warnings, dataAsOf);
        }
    }
}
