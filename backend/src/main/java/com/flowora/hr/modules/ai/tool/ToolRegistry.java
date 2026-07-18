package com.flowora.hr.modules.ai.tool;

import com.flowora.hr.common.security.CurrentUser;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Component
public class ToolRegistry {
    private final Map<String, BusinessTool> tools;

    public ToolRegistry(List<BusinessTool> tools) {
        this.tools = tools.stream().collect(Collectors.toUnmodifiableMap(BusinessTool::code, tool -> tool,
                (first, ignored) -> { throw new IllegalStateException("重复 AI 工具: " + first.code()); }));
    }

    public Collection<String> codes() { return tools.keySet(); }

    public List<ToolDefinition> available(CurrentUser user, String route) {
        return tools.values().stream()
                .filter(tool -> user.hasAuthority(tool.requiredAuthority()))
                .filter(tool -> tool.supportedRoutes().isEmpty() || tool.supportedRoutes().stream()
                        .anyMatch(prefix -> routeMatches(Objects.toString(route, ""), prefix)))
                .map(ToolDefinition::new)
                .toList();
    }

    public BusinessTool.ToolResult execute(CurrentUser user, String route, String code,
                                           com.fasterxml.jackson.databind.JsonNode input, ToolExecutionBudget budget) {
        BusinessTool tool = tools.get(code);
        if (tool == null || !user.hasAuthority(tool.requiredAuthority()) || !supportsRoute(tool, route)) {
            return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_NOT_AVAILABLE");
        }
        try {
            var timeout = budget.reserveCall();
            CompletableFuture<BusinessTool.ToolResult> call = CompletableFuture.supplyAsync(() -> tool.execute(user, input));
            try {
                return call.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
            } catch (TimeoutException exception) {
                call.cancel(true);
                return new BusinessTool.ToolResult("TIMEOUT", null, null, "TOOL_TIMEOUT");
            }
        } catch (ToolExecutionBudget.BudgetExceededException exception) {
            return new BusinessTool.ToolResult("BUDGET_EXCEEDED", null, null, exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new BusinessTool.ToolResult("FAILED", null, null, "TOOL_INTERRUPTED");
        } catch (ExecutionException exception) {
            return new BusinessTool.ToolResult("FAILED", null, null, "TOOL_EXECUTION_FAILED");
        }
    }

    public record ToolDefinition(String code, String version, String description, String inputSchema,
                                 String outputSchema, String requiredAuthority, String dataScopePolicy,
                                 String maskPolicy, String riskLevel, long timeoutMs, int maxResults) {
        ToolDefinition(BusinessTool tool) {
            this(tool.code(), tool.version(), tool.description(), tool.inputSchema(), tool.outputSchema(),
                    tool.requiredAuthority(), tool.dataScopePolicy(), tool.maskPolicy(), tool.riskLevel(),
                    tool.timeout().toMillis(), tool.maxResults());
        }
    }

    private boolean routeMatches(String route, String prefix) {
        return route.equals(prefix) || route.startsWith(prefix + "/");
    }

    private boolean supportsRoute(BusinessTool tool, String route) {
        return tool.supportedRoutes().isEmpty() || tool.supportedRoutes().stream()
                .anyMatch(prefix -> routeMatches(Objects.toString(route, ""), prefix));
    }
}
