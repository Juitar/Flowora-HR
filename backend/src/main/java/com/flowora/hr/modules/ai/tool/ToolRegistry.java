package com.flowora.hr.modules.ai.tool;

import com.flowora.hr.common.security.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@Component
public class ToolRegistry {
    private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);
    private final Map<String, BusinessTool> tools;
    private final Executor executor;

    @Autowired
    public ToolRegistry(List<BusinessTool> tools, @Qualifier("taskExecutor") AsyncTaskExecutor executor) {
        this(tools, (Executor) executor);
    }

    ToolRegistry(List<BusinessTool> tools) {
        this(tools, Runnable::run);
    }

    private ToolRegistry(List<BusinessTool> tools, Executor executor) {
        this.tools = tools.stream().collect(Collectors.toUnmodifiableMap(BusinessTool::code, tool -> tool,
                (first, ignored) -> { throw new IllegalStateException("重复 AI 工具: " + first.code()); }));
        this.executor = executor;
    }

    public Collection<String> codes() { return tools.keySet(); }

    public List<ToolDefinition> available(CurrentUser user, String route) {
        return tools.values().stream()
                .filter(tool -> tool.authorized(user))
                .filter(tool -> tool.supportedRoutes().isEmpty() || tool.supportedRoutes().stream()
                        .anyMatch(prefix -> routeMatches(Objects.toString(route, ""), prefix)))
                .map(ToolDefinition::new)
                .toList();
    }

    public BusinessTool.ToolResult execute(CurrentUser user, String route, String code,
                                           com.fasterxml.jackson.databind.JsonNode input, ToolExecutionBudget budget) {
        BusinessTool tool = tools.get(code);
        if (tool == null) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_UNKNOWN");
        if (!tool.authorized(user)) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED");
        if (!supportsRoute(tool, route)) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_ROUTE_UNSUPPORTED");
        try {
            var timeout = budget.reserveCall();
            CompletableFuture<BusinessTool.ToolResult> call = CompletableFuture.supplyAsync(() -> tool.execute(user, input), executor);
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
            log.warn("AI tool execution failed, toolCode={}, errorType={}", code,
                    exception.getCause() == null ? exception.getClass().getSimpleName() : exception.getCause().getClass().getSimpleName());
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
