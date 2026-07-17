package com.flowora.hr.modules.ai.service;

public record AiStreamEvent(Long messageId, Long userMessageId, Long sessionId, String requestId,
                            Integer sequence, String status, String delta, String deltaType,
                            String errorCode, Object evidence, Object action, Object warnings) {
}
