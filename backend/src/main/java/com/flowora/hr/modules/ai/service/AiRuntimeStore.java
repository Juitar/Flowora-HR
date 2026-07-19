package com.flowora.hr.modules.ai.service;

import java.util.List;

public interface AiRuntimeStore {
    Long findCreatedSession(Long userId, String requestId);
    void rememberCreatedSession(Long userId, String requestId, Long sessionId);
    boolean acquireSessionCreation(Long userId, String requestId, String token);
    void releaseSessionCreation(Long userId, String requestId, String token);
    boolean acquireSessionRun(Long sessionId, String token);
    void releaseSessionRun(Long sessionId, String token);
    void cacheEvent(Long messageId, String eventName, AiStreamEvent event);
    List<CachedStreamEvent> eventsAfter(Long messageId, int sequence);
    void markCancelled(Long messageId);
    boolean isCancelled(Long messageId);
    void markStreamAttached(Long messageId, String requestId);
    void clearStreamAttached(Long messageId);
    void rememberPrefill(String tokenHash, Long draftId);
    Long consumePrefill(String tokenHash);

    record CachedStreamEvent(String eventName, AiStreamEvent event) {}
}
