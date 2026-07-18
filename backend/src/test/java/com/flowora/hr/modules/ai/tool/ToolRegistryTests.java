package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ToolRegistryTests {
    private final BusinessTool profileTool = new BusinessTool() {
        @Override public String code() { return "profile.summary"; }
        @Override public String requiredAuthority() { return "profile:self:view"; }
        @Override public Set<String> supportedRoutes() { return Set.of("/profile"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { return null; }
    };

    @Test
    void exposesToolsOnlyForAuthorizedRouteBoundaries() {
        ToolRegistry registry = new ToolRegistry(List.of(profileTool));
        CurrentUser authorized = new CurrentUser(1L, 2L, "employee", Set.of("profile:self:view"));

        assertEquals(1, registry.available(authorized, "/profile/security").size());
        assertTrue(registry.available(authorized, "/profile-anything").isEmpty());
        assertTrue(registry.available(new CurrentUser(1L, 2L, "employee", Set.of()), "/profile").isEmpty());
    }

    @Test
    void enforcesRoundsCallsAndUnavailableToolBlocking() {
        ToolRegistry registry = new ToolRegistry(List.of(profileTool));
        CurrentUser authorized = new CurrentUser(1L, 2L, "employee", Set.of("profile:self:view"));
        ToolExecutionBudget budget = new ToolExecutionBudget();
        budget.beginRound();

        assertEquals("BLOCKED", registry.execute(authorized, "/system", "profile.summary", null, budget).status());
        assertEquals("TOOL_BUDGET_EXCEEDED", exhaustBudget(budget));
    }

    @Test
    void propagatesSecurityContextIntoTheTimedToolThread() {
        ThreadPoolTaskExecutor delegate = new ThreadPoolTaskExecutor();
        delegate.setCorePoolSize(1); delegate.setMaxPoolSize(1); delegate.initialize();
        try {
            BusinessTool contextTool = new BusinessTool() {
                @Override public String code() { return "self.context"; }
                @Override public String requiredAuthority() { return "ai:assistant:use"; }
                @Override public ToolResult execute(CurrentUser user, JsonNode input) {
                    assertNotNull(SecurityContextHolder.getContext().getAuthentication());
                    return new ToolResult("SUCCESS", null, null, null);
                }
            };
            ToolRegistry registry = new ToolRegistry(List.of(contextTool), new DelegatingSecurityContextAsyncTaskExecutor(delegate));
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("employee", null, List.of()));
            ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

            assertEquals("SUCCESS", registry.execute(
                    new CurrentUser(1L, 2L, "employee", Set.of("ai:assistant:use")), "/dashboard", "self.context", null, budget).status());
        } finally {
            SecurityContextHolder.clearContext();
            delegate.shutdown();
        }
    }

    private String exhaustBudget(ToolExecutionBudget budget) {
        budget.reserveCall();
        budget.reserveCall();
        budget.reserveCall();
        try {
            budget.reserveCall();
            return null;
        } catch (ToolExecutionBudget.BudgetExceededException exception) {
            return exception.getMessage();
        }
    }
}
