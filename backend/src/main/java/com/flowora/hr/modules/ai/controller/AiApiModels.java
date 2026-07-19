package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.modules.ai.entity.*;
import com.flowora.hr.modules.ai.service.PageContext;
import java.time.LocalDateTime;

public final class AiApiModels {
    private AiApiModels() {}
    public record CreateSessionRequest(String title, String route) {}
    public record UpdateSessionRequest(String title, String status, Integer version) {}
    public record StreamRequest(String clientMessageId, String question, String route, String content, PageContext context, String mode) {
        public String resolvedContent() { return content == null || content.isBlank() ? question : content; }
        public PageContext resolvedContext() { return context == null ? PageContext.legacy(route) : context; }
    }
    public record DraftRequest(Long sessionId, Long messageId, String actionType, String targetModule, String riskLevel, String businessPayload) {}
    public record FeedbackRequest(String feedbackType, String reasonCode, String comment, String type, String reason) {
        public String resolvedType() { return feedbackType == null ? type : feedbackType; }
        public String resolvedReason() { return reasonCode == null ? reason : reasonCode; }
    }
    public record VersionRequest(Integer version) {}
    public record PrefillConsumeRequest(String prefillToken) {}
    public record RouteRequest(String route, PageContext context) {
        public PageContext resolvedContext() { return context == null ? PageContext.legacy(route) : context; }
    }
    public record SessionView(Long id, String title, String lastModule, String lastPageRoute, String status, LocalDateTime lastMessageTime, Integer version) {}
    public record MessageView(Long id, Long sessionId, Long parentMessageId, String requestId, String role, String contentSummary, String intentType, String status, Integer lastSequence, String evidence, String warnings, String errorCode) {}
    public record DraftView(Long id, Long sessionId, Long messageId, String actionType, String targetModule, String businessPayload, String riskLevel, String status, LocalDateTime expireTime, Integer version) {}
    public static SessionView session(AiSession value) { return new SessionView(value.getId(),value.getTitle(),value.getLastModule(),value.getLastPageRoute(),value.getStatus(),value.getLastMessageTime(),value.getVersion()); }
    public static MessageView message(AiMessage value) { return new MessageView(value.getId(),value.getSessionId(),value.getParentMessageId(),value.getRequestId(),value.getRole(),value.getContentSummary(),value.getIntentType(),value.getStatus(),value.getLastSequence(),value.getEvidence(),value.getWarnings(),value.getErrorCode()); }
    public static DraftView draft(AiActionDraft value) { return new DraftView(value.getId(),value.getSessionId(),value.getMessageId(),value.getActionType(),value.getTargetModule(),value.getBusinessPayload(),value.getRiskLevel(),value.getStatus(),value.getExpireTime(),value.getVersion()); }
}
