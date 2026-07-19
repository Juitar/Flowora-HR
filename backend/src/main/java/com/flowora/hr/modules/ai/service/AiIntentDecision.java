package com.flowora.hr.modules.ai.service;

import com.fasterxml.jackson.databind.JsonNode;

public record AiIntentDecision(AiIntentType type, double confidence, JsonNode slots, boolean modelClassified) {
    public static AiIntentDecision general() {
        return new AiIntentDecision(AiIntentType.GENERAL_QA, 0, null, false);
    }
}
