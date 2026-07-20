package com.flowora.hr.modules.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.service.impl.RuleModelAiIntentClassifier;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RuleModelAiIntentClassifierTests {
    private final ObjectMapper json = new ObjectMapper();
    private final LlmGateway gateway = mock(LlmGateway.class);
    private final ToolRegistry tools = mock(ToolRegistry.class);
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final CurrentUser user = new CurrentUser(1L, 2L, "E001",
            Set.of("ai:assistant:use", "ai:assistant:draft:create", "emp:detail:view"));

    @BeforeEach
    void setUp() {
        when(users.currentUser()).thenReturn(user);
        when(tools.available(user, "/dashboard")).thenReturn(List.of(employeeSummary()));
    }

    @Test
    void plansAnEmployeeFileRequestThroughAnAuthorizedFunctionCall() {
        var arguments = json.createObjectNode().put("employeeQuery", "林");
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList())).thenReturn(
                LlmGateway.ToolPlanningResult.call(new LlmGateway.ToolCall("flowora_employee_summary", arguments)));

        var result = classifier().classify("r1", "帮我找个姓林的员工的档案", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.GENERAL_QA, result.type());
        assertEquals("employee.summary", result.slots().path("toolCode").asText());
        assertEquals("林", result.slots().path("employeeQuery").asText());
    }

    @Test
    void sendsOnlyAuthorizedRegistryToolsAndAddsEmployeeQueryToThePlannerSchema() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList()))
                .thenReturn(LlmGateway.ToolPlanningResult.noTool());

        classifier().classify("r1", "查员工", PageContext.legacy("/dashboard"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LlmGateway.ToolSpec>> captor = ArgumentCaptor.forClass(List.class);
        verify(gateway).planTools(anyString(), anyString(), anyString(), captor.capture());
        LlmGateway.ToolSpec employee = captor.getValue().stream()
                .filter(tool -> tool.name().equals("flowora_employee_summary")).findFirst().orElseThrow();
        assertEquals("string", employee.parameters().path("properties").path("employeeQuery").path("type").asText());
    }

    @Test
    void mapsAnExplicitDraftFunctionWithoutAllowingSubmission() {
        var arguments = json.createObjectNode().put("leaveType", "SICK").put("reason", "发烧");
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList())).thenReturn(
                LlmGateway.ToolPlanningResult.call(new LlmGateway.ToolCall("flowora_draft_leave", arguments)));

        var result = classifier().classify("r1", "帮我起草病假", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.LEAVE_DRAFT, result.type());
        assertEquals("CREATE", result.slots().path("operation").asText());
    }

    @Test
    void exposesVisibleEmployeeDiscriminatorsOnTheResignationDraftFunction() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList()))
                .thenReturn(LlmGateway.ToolPlanningResult.noTool());

        classifier().classify("r1", "给林正远起草离职申请，职位是 CEO", PageContext.legacy("/dashboard"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LlmGateway.ToolSpec>> captor = ArgumentCaptor.forClass(List.class);
        verify(gateway).planTools(anyString(), anyString(), anyString(), captor.capture());
        LlmGateway.ToolSpec resignation = captor.getValue().stream()
                .filter(tool -> tool.name().equals("flowora_draft_resignation")).findFirst().orElseThrow();
        JsonNode properties = resignation.parameters().path("properties");
        assertEquals("string", properties.path("employeeQuery").path("type").asText());
        assertEquals("string", properties.path("employeeNo").path("type").asText());
        assertEquals("string", properties.path("departmentName").path("type").asText());
        assertEquals("string", properties.path("positionName").path("type").asText());
        assertEquals(List.of("VOLUNTARY", "INVOLUNTARY"), json.convertValue(
                properties.path("resignReason").path("enum"), new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}));
    }

    @Test
    void preservesTheModelsVisibleEmployeeSelectionForDraftResolution() {
        var arguments = json.createObjectNode().put("employeeQuery", "林正远")
                .put("departmentName", "总公司").put("detailReason", "跳槽");
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList())).thenReturn(
                LlmGateway.ToolPlanningResult.call(new LlmGateway.ToolCall("flowora_draft_resignation", arguments)));

        var result = classifier().classify("r1", "总公司的，给他写个离职申请，他要跳槽了", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.RESIGNATION_DRAFT, result.type());
        assertEquals("林正远", result.slots().path("employeeQuery").asText());
        assertEquals("总公司", result.slots().path("departmentName").asText());
        assertEquals("跳槽", result.slots().path("detailReason").asText());
    }

    @Test
    void keepsAnExplicitNoToolDecisionForOrdinaryConversation() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList()))
                .thenReturn(LlmGateway.ToolPlanningResult.noTool());

        assertEquals(AiIntentType.GENERAL_QA,
                classifier().classify("r1", "你好", PageContext.legacy("/dashboard")).type());
    }

    @Test
    void instructsThePlannerNotToUsePermissionSummaryAsAnUnrelatedFallback() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList()))
                .thenReturn(LlmGateway.ToolPlanningResult.noTool());

        classifier().classify("r1", "最近有哪些失败的定时任务和审计异常？", PageContext.legacy("/dashboard"));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gateway).planTools(anyString(), prompt.capture(), anyString(), anyList());
        assertEquals(true, prompt.getValue().contains("permission.myCapabilitySummary")
                && prompt.getValue().contains("flowora_no_authorized_tool"));
    }

    @Test
    void mapsTheNoAuthorizedToolFunctionToAnExplicitUnavailableDecision() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList())).thenReturn(
                LlmGateway.ToolPlanningResult.call(new LlmGateway.ToolCall("flowora_no_authorized_tool", json.createObjectNode())));

        var result = classifier().classify("r1", "最近有哪些失败的定时任务和审计异常？", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.TOOL_UNAVAILABLE, result.type());
    }

    @Test
    void neverTurnsPlannerFailureOrUnknownFunctionsIntoOrdinaryConversation() {
        when(gateway.planTools(anyString(), anyString(), anyString(), anyList()))
                .thenReturn(LlmGateway.ToolPlanningResult.failed("TOOL_PLANNER_REQUEST_FAILED"));
        assertEquals(AiIntentType.PLANNER_FAILED,
                classifier().classify("r1", "查员工", PageContext.legacy("/dashboard")).type());

        when(gateway.planTools(anyString(), anyString(), anyString(), anyList())).thenReturn(
                LlmGateway.ToolPlanningResult.call(new LlmGateway.ToolCall("unknown_function", json.createObjectNode())));
        assertEquals(AiIntentType.PLANNER_FAILED,
                classifier().classify("r2", "查员工", PageContext.legacy("/dashboard")).type());
    }

    private RuleModelAiIntentClassifier classifier() {
        return new RuleModelAiIntentClassifier(gateway, json, tools, users);
    }

    private ToolRegistry.ToolDefinition employeeSummary() {
        return new ToolRegistry.ToolDefinition("employee.summary", "1.0", "读取权限范围内员工档案摘要",
                "{\"type\":\"object\",\"properties\":{\"employeeId\":{\"type\":\"integer\"}},\"required\":[\"employeeId\"]}",
                "{\"type\":\"object\"}", "emp:detail:view", Set.of("emp:detail:view"),
                "ORIGINAL_EMPLOYEE_SCOPE", "EMPLOYEE_FIELD_POLICY", "READ_ONLY", 3_000, 20, Set.of());
    }
}
