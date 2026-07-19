package com.flowora.hr.modules.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.service.impl.RuleModelAiIntentClassifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleModelAiIntentClassifierTests {
    @Test
    void acceptsModelChosenToolAndItsStructuredSlots() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of(
                "{\"toolCode\":\"employee.search\",\"confidence\":0.95,\"slots\":{\"keyword\":\"林正远\"}}"));

        var result = new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "我要给林正远发离职申请", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.GENERAL_QA, result.type());
        assertEquals("employee.search", result.slots().path("toolCode").asText());
        assertEquals("林正远", result.slots().path("keyword").asText());
        assertFalse(result.modelClassified() == false);
    }

    @Test
    void plansAnEmployeeFileRequestAsAnEmployeeSummaryLookup() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of(
                "{\"toolCode\":\"employee.summary\",\"confidence\":0.95,\"slots\":{\"employeeQuery\":\"林\"}}"));

        var result = new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "帮我找个姓林的员工的档案", PageContext.legacy("/dashboard"));

        assertEquals("employee.summary", result.slots().path("toolCode").asText());
        assertEquals("林", result.slots().path("employeeQuery").asText());
    }

    @Test
    void rejectsUnknownModelToolSyntax() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of(
                "{\"toolCode\":\"../../danger\",\"confidence\":0.95,\"slots\":{}}"));

        assertEquals(AiIntentType.GENERAL_QA, new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "随便问问", PageContext.legacy("/dashboard")).type());
    }

    @Test
    void keepsTheEmployeeReferenceForAModelPlannedResignationDraft() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of(
                "{\"intent\":\"RESIGNATION_DRAFT\",\"confidence\":0.95,\"slots\":{\"operation\":\"CREATE\",\"employeeQuery\":\"陆川\"}}"));

        var result = new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "Recent conversation: assistant found 陆川. Current user request: 给他起草离职申请", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.RESIGNATION_DRAFT, result.type());
        assertEquals("陆川", result.slots().path("employeeQuery").asText());
        assertEquals("CREATE", result.slots().path("operation").asText());
        assertFalse(result.modelClassified() == false);
    }

    @Test
    void fallsBackForInvalidModelOutput() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of("not-json"));

        assertEquals(AiIntentType.GENERAL_QA, new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "解释我的情况", PageContext.legacy("/dashboard")).type());
    }

    @Test
    void acceptsPlannerJsonWrappedInMarkdownFence() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString())).thenReturn(Optional.of("""
                ```json
                {"intent":"LEAVE_DRAFT","confidence":0.95,"slots":{"operation":"CREATE","leaveType":"SICK","reason":"发烧"}}
                ```
                """));

        var result = new RuleModelAiIntentClassifier(gateway, new ObjectMapper())
                .classify("r1", "帮我起草请假草稿，发烧两天", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.LEAVE_DRAFT, result.type());
        assertEquals("CREATE", result.slots().path("operation").asText());
        assertEquals("SICK", result.slots().path("leaveType").asText());
    }
}
