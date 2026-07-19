package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

import java.util.List;
import java.util.Set;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ToolRegistryTests {
    private final BusinessTool profileTool = new BusinessTool() {
        @Override public String code() { return "profile.summary"; }
        @Override public String requiredAuthority() { return "profile:self:view"; }
        @Override public Set<String> suggestedRoutes() { return Set.of("/profile"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { return new ToolResult("SUCCESS", null, null, null); }
    };

    @Test
    void exposesAuthorizedToolsIndependentlyOfTheCurrentRoute() {
        ToolRegistry registry = new ToolRegistry(List.of(profileTool));
        CurrentUser authorized = new CurrentUser(1L, 2L, "employee", Set.of("profile:self:view"));

        assertEquals(1, registry.available(authorized, "/profile/security").size());
        assertEquals(1, registry.available(authorized, "/profile-anything").size());
        assertTrue(registry.available(new CurrentUser(1L, 2L, "employee", Set.of()), "/profile").isEmpty());
    }

    @Test
    void enforcesRoundsCallsAndPermissionBlockingWithoutRouteBlocking() {
        ToolRegistry registry = new ToolRegistry(List.of(profileTool));
        CurrentUser authorized = new CurrentUser(1L, 2L, "employee", Set.of("profile:self:view"));
        ToolExecutionBudget budget = new ToolExecutionBudget();
        budget.beginRound();

        BusinessTool.ToolResult allowed = registry.execute(authorized, "/system", "profile.summary", null, budget);
        assertEquals("SUCCESS", allowed.status());
        assertEquals("TOOL_BUDGET_EXCEEDED", exhaustBudget(new ToolExecutionBudget()));
    }

    @Test
    void hidesLegacyCodesWhenTheCanonicalToolIsRegisteredButStillExecutesThemCompatibly() {
        BusinessTool legacy = new BusinessTool() {
            @Override public String code() { return "profile.mySummary"; }
            @Override public String requiredAuthority() { return "profile:me:view"; }
            @Override public ToolResult execute(CurrentUser user, JsonNode input) { return new ToolResult("SUCCESS", null, null, null); }
        };
        BusinessTool canonical = new BusinessTool() {
            @Override public String code() { return "profile.overview"; }
            @Override public String requiredAuthority() { return "profile:me:view"; }
            @Override public ToolResult execute(CurrentUser user, JsonNode input) { return new ToolResult("SUCCESS", null, "canonical", null); }
        };
        ToolRegistry registry = new ToolRegistry(List.of(legacy, canonical));
        CurrentUser user = new CurrentUser(1L, 2L, "employee", Set.of("profile:me:view"));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        assertEquals(List.of("profile.overview"), registry.available(user, "/dashboard").stream().map(ToolRegistry.ToolDefinition::code).toList());
        assertEquals("canonical", registry.execute(user, "/dashboard", "profile.mySummary", null, budget).evidence());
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

    @Test
    void allowsOwnAttendanceSummaryWithAttendanceRecordPermission() {
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        BusinessTool tool = new SelfServiceTools.AttendanceSummaryTool(attendance, new ObjectMapper());
        ToolRegistry registry = new ToolRegistry(List.of(tool));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        BusinessTool.ToolResult result = registry.execute(
                new CurrentUser(1L, 7L, "employee", Set.of("att:record:view")),
                "/dashboard", "attendance.mySummary", null, budget);

        assertEquals("SUCCESS", result.status());
        assertEquals("/attendance/my-monthly-summary", result.allowedActions().getFirst().get("route"));
        verify(attendance).myMonthlySummary(7L, java.time.YearMonth.now().toString());
    }

    @Test
    void allowsOwnLeaveBalancesWithLeaveApplicationPermission() {
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        BusinessTool tool = new SelfServiceTools.LeaveBalancesTool(attendance, new ObjectMapper());
        ToolRegistry registry = new ToolRegistry(List.of(tool));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        BusinessTool.ToolResult result = registry.execute(
                new CurrentUser(1L, 7L, "employee", Set.of("att:leave:apply")),
                "/dashboard", "attendance.myBalances", null, budget);

        assertEquals("SUCCESS", result.status());
        verify(attendance).myBalances(7L, java.time.Year.now().getValue());
    }

    @Test
    void allowsAttendanceToolsWithPersonalReportPermission() {
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        ToolRegistry registry = new ToolRegistry(List.of(
                new SelfServiceTools.AttendanceSummaryTool(attendance, new ObjectMapper()),
                new SelfServiceTools.LeaveBalancesTool(attendance, new ObjectMapper())));
        CurrentUser user = new CurrentUser(1L, 7L, "employee", Set.of("report:personal:view"));

        assertEquals(2, registry.available(user, "/dashboard").size());
    }

    @Test
    void convertsExpectedBusinessUnavailabilityIntoABlockedToolResult() {
        BusinessTool unavailable = new BusinessTool() {
            @Override public String code() { return "profile.unavailable"; }
            @Override public ToolResult execute(CurrentUser user, JsonNode input) { throw new BusinessException(ErrorCodes.NOT_FOUND, "当前账号未绑定员工档案"); }
        };
        ToolRegistry registry = new ToolRegistry(List.of(unavailable));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        BusinessTool.ToolResult result = registry.execute(new CurrentUser(1L, null, "admin", Set.of("ai:assistant:use")),
                "/dashboard", "profile.unavailable", null, budget);

        assertEquals("BLOCKED", result.status());
        assertEquals("TOOL_DATA_UNAVAILABLE", result.warning());
    }

    @Test
    void convertsDomainSpecificNotFoundMessagesIntoABlockedToolResult() {
        BusinessTool unavailable = new BusinessTool() {
            @Override public String code() { return "transfer.missing"; }
            @Override public ToolResult execute(CurrentUser user, JsonNode input) { throw new BusinessException(9_99_404, "异动流程不存在"); }
        };
        ToolRegistry registry = new ToolRegistry(List.of(unavailable));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        BusinessTool.ToolResult result = registry.execute(new CurrentUser(1L, 2L, "hr", Set.of("ai:assistant:use")),
                "/hr/flows", "transfer.missing", null, budget);

        assertEquals("BLOCKED", result.status());
        assertEquals("TOOL_DATA_UNAVAILABLE", result.warning());
    }

    @Test
    void neverTurnsADomainBusinessExceptionIntoATechnicalToolFailure() {
        BusinessTool unavailable = new BusinessTool() {
            @Override public String code() { return "organization.inconsistent"; }
            @Override public ToolResult execute(CurrentUser user, JsonNode input) { throw new BusinessException(2_02_999, "组织数据暂不可读取"); }
        };
        ToolRegistry registry = new ToolRegistry(List.of(unavailable));
        ToolExecutionBudget budget = new ToolExecutionBudget(); budget.beginRound();

        BusinessTool.ToolResult result = registry.execute(new CurrentUser(1L, 2L, "admin", Set.of("ai:assistant:use")),
                "/organization/tree", "organization.inconsistent", null, budget);

        assertEquals("BLOCKED", result.status());
        assertEquals("TOOL_DATA_UNAVAILABLE", result.warning());
    }

    @Test
    void honorsADeclaredToolTimeoutWithoutExceedingTheTotalBudget() {
        ToolExecutionBudget budget = new ToolExecutionBudget(1, 1, Duration.ofSeconds(3), Duration.ofSeconds(6));
        budget.beginRound();

        Duration timeout = budget.reserveCall(Duration.ofSeconds(6));

        assertTrue(timeout.compareTo(Duration.ofSeconds(3)) > 0);
        assertTrue(timeout.compareTo(Duration.ofSeconds(6)) <= 0);
    }

    private String exhaustBudget(ToolExecutionBudget budget) {
        budget.beginRound();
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
