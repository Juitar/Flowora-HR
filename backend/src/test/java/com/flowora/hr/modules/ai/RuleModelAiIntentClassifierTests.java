package com.flowora.hr.modules.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.service.impl.RuleModelAiIntentClassifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleModelAiIntentClassifierTests {
    @Test
    void recognizesLeaveBeforeCallingTheModel() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.LEAVE_DRAFT, classifier.classify("r1", "我想申请年假", PageContext.legacy("/profile")).type());
    }

    @Test
    void acceptsOnlyHighConfidenceModelIntent() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString()))
                .thenReturn(Optional.of("{\"intent\":\"PAYSLIP_LIST\",\"confidence\":0.9,\"slots\":{}}"));
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.PAYSLIP_LIST, classifier.classify("r1", "我的薪酬明细", PageContext.legacy("/profile")).type());
    }

    @Test
    void fallsBackForInvalidModelOutput() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString()))
                .thenReturn(Optional.of("not-json"));
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.GENERAL_QA, classifier.classify("r1", "解释我的情况", PageContext.legacy("/dashboard")).type());
    }

    @Test
    void recognizesEmployeeSearchWithoutUsingTheCurrentPageAsAuthorization() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        var result = classifier.classify("r1", "帮我找一下方岳的员工档案", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.EMPLOYEE_SEARCH, result.type());
        assertEquals("方岳", result.slots().path("keyword").asText());
    }
}
