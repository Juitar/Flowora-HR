package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.security.CurrentUser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
