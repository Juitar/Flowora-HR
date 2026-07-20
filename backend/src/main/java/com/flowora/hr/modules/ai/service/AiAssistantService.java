package com.flowora.hr.modules.ai.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.ai.entity.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

public interface AiAssistantService {
    AiSession createSession(String requestId, String title, String route);
    PageResult<AiSession> sessions(long page, long size, String status);
    default List<AiSession> sessions() { return sessions(1, 20, null).getRecords(); }
    AiSession updateSession(Long sessionId, String title, String status, Integer version);
    PageResult<AiMessage> messages(Long sessionId, long page, long size);
    default List<AiMessage> messages(Long sessionId) { return messages(sessionId, 1, 20).getRecords(); }
    AiMessage message(Long messageId);
    SseEmitter stream(Long sessionId, String requestId, String clientMessageId, String question, PageContext context);
    default SseEmitter stream(Long sessionId, String requestId, String clientMessageId, String question, String route) {
        return stream(sessionId, requestId, clientMessageId, question, PageContext.legacy(route));
    }
    SseEmitter reconnect(Long messageId, Integer afterSequence);
    SseEmitter replay(Long messageId, String requestId);
    void cancel(Long messageId);
    AiActionDraft createDraft(Long sessionId, Long messageId, String action, String module, String risk, String payload);
    PageResult<AiActionDraft> drafts(long page, long size, String status);
    default List<AiActionDraft> drafts() { return drafts(1, 20, null).getRecords(); }
    AiActionDraft draft(Long id);
    Map<String, Object> adoptDraft(Long id, Integer version);
    Map<String, Object> consumePrefill(String token);
    void cancelDraft(Long id, Integer version);
    void feedback(Long messageId, String type, String reason, String comment);
    Map<String, Object> todos();
    Map<String, Object> pageSuggestions(PageContext context);
}
