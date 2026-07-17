package com.flowora.hr.modules.ai.service;

public interface AiIntentClassifier {
    AiIntentDecision classify(String requestId, String content, PageContext context);
}
