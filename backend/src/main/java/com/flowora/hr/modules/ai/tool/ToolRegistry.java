package com.flowora.hr.modules.ai.tool;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private static final Map<String, String> LEGACY_ALIASES = Map.of(
            "profile.mySummary", "profile.overview",
            "attendance.myBalances", "attendance.leaveBalance",
            "salary.myPayslips", "salary.myPayslipStatus",
            "notification.myUnread", "notification.unreadSummary"
    );
    private static final Set<String> HIDDEN_CODES = Set.of("self.todos");

    @Autowired
    public ToolRegistry(List<BusinessTool> tools, @Qualifier("taskExecutor") AsyncTaskExecutor executor) {
        this(tools, (Executor) executor);
    }

    ToolRegistry(List<BusinessTool> tools) {
        this(tools, Runnable::run);
    }

    private ToolRegistry(List<BusinessTool> tools, Executor executor) {
        validate(tools);
        this.tools = tools.stream().collect(Collectors.toUnmodifiableMap(BusinessTool::code, tool -> tool,
                (first, ignored) -> { throw new IllegalStateException("重复 AI 工具: " + first.code()); }));
        this.executor = executor;
    }

    public Collection<String> codes() { return tools.keySet(); }

    /** Model proposals are names only; the registry remains the execution allow-list. */
    public boolean availableTo(CurrentUser user, String code) {
        BusinessTool tool = tools.get(resolveCode(code));
        return tool != null && tool.authorized(user);
    }

    private static void validate(List<BusinessTool> tools) {
        ObjectMapper json = new ObjectMapper();
        for (BusinessTool tool : tools) {
            if (tool.code() == null || tool.code().isBlank()) throw new IllegalStateException("AI 工具编码不能为空");
            if (tool.requiredAuthorities() == null || tool.requiredAuthorities().isEmpty()
                    || tool.requiredAuthorities().stream().anyMatch(value -> value == null || value.isBlank())) {
                throw new IllegalStateException("AI 工具缺少权限声明: " + tool.code());
            }
            if (tool.maxResults() < 1 || tool.maxResults() > 200) throw new IllegalStateException("AI 工具结果上限非法: " + tool.code());
            try {
                if (!json.readTree(tool.inputSchema()).isObject() || !json.readTree(tool.outputSchema()).isObject()) {
                    throw new IllegalStateException("AI 工具 Schema 必须是对象: " + tool.code());
                }
            } catch (IllegalStateException exception) { throw exception;
            } catch (Exception exception) { throw new IllegalStateException("AI 工具 Schema 非法: " + tool.code(), exception); }
        }
    }

    public List<ToolDefinition> available(CurrentUser user, String route) {
        return tools.values().stream()
                .filter(tool -> tool.authorized(user))
                .filter(tool -> !HIDDEN_CODES.contains(tool.code()))
                .filter(tool -> !LEGACY_ALIASES.containsKey(tool.code()) || !tools.containsKey(LEGACY_ALIASES.get(tool.code())))
                .map(ToolDefinition::new)
                .toList();
    }

    public BusinessTool.ToolResult execute(CurrentUser user, String route, String code,
                                           com.fasterxml.jackson.databind.JsonNode input, ToolExecutionBudget budget) {
        String canonicalCode = resolveCode(code);
        BusinessTool tool = tools.get(canonicalCode);
        if (tool == null) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_UNKNOWN");
        if (!tool.authorized(user)) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED");
        try {
            var timeout = budget.reserveCall(tool.timeout());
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
            Throwable cause = exception.getCause();
            if (cause instanceof BusinessException business) {
                if (business.getCode() == ErrorCodes.FORBIDDEN) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED");
                if (business.getCode() == ErrorCodes.NOT_FOUND) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_DATA_UNAVAILABLE");
                if (business.getCode() == ErrorCodes.INVALID_REQUEST) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_INPUT_INVALID");
                String message = business.getMessage() == null ? "" : business.getMessage();
                if (message.contains("无权") || message.contains("权限")) return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED");
                if (message.contains("不存在") || message.contains("未绑定") || message.contains("不可用")) {
                    return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_DATA_UNAVAILABLE");
                }
                return new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_DATA_UNAVAILABLE");
            }
            log.warn("AI tool execution failed, toolCode={}, errorType={}", code,
                    cause == null ? exception.getClass().getSimpleName() : cause.getClass().getSimpleName());
            return new BusinessTool.ToolResult("FAILED", null, null, "TOOL_EXECUTION_FAILED");
        }
    }

    public record ToolDefinition(String code, String version, String description, String inputSchema,
                                 String outputSchema, String requiredAuthority, Collection<String> requiredAuthorities,
                                 String dataScopePolicy, String maskPolicy, String riskLevel, long timeoutMs,
                                 int maxResults, Collection<String> suggestedRoutes) {
        ToolDefinition(BusinessTool tool) {
            this(tool.code(), tool.version(), tool.description(), tool.inputSchema(), tool.outputSchema(),
                    tool.requiredAuthority(), tool.requiredAuthorities(), tool.dataScopePolicy(), tool.maskPolicy(),
                    tool.riskLevel(), tool.timeout().toMillis(), tool.maxResults(), tool.suggestedRoutes());
        }
    }

    private String resolveCode(String code) {
        String canonical = LEGACY_ALIASES.get(code);
        return canonical != null && tools.containsKey(canonical) ? canonical : code;
    }
}
