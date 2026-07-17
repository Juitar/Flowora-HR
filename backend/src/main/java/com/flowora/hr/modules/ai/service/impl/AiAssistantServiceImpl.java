package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.entity.AiActionDraft;
import com.flowora.hr.modules.ai.entity.AiFeedback;
import com.flowora.hr.modules.ai.entity.AiMessage;
import com.flowora.hr.modules.ai.entity.AiSession;
import com.flowora.hr.modules.ai.mapper.AiActionDraftMapper;
import com.flowora.hr.modules.ai.mapper.AiFeedbackMapper;
import com.flowora.hr.modules.ai.mapper.AiMessageMapper;
import com.flowora.hr.modules.ai.mapper.AiSessionMapper;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.service.AiRuntimeStore;
import com.flowora.hr.modules.ai.service.AiStreamEvent;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.ai.service.FloraSystemPrompt;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AiAssistantServiceImpl implements AiAssistantService {
    private static final Logger log = LoggerFactory.getLogger(AiAssistantServiceImpl.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> FORBIDDEN_DRAFT_FIELDS = Set.of("password", "token", "authorization", "idcard", "bankcard", "salary");
    private final CurrentUserProvider users;
    private final AiSessionMapper sessions;
    private final AiMessageMapper messages;
    private final AiActionDraftMapper drafts;
    private final AiFeedbackMapper feedbacks;
    private final LlmGateway gateway;
    private final AuditService audit;
    private final AiTodoFacade todoFacade;
    private final AiRuntimeStore runtime;
    private final Map<Long, ActiveStream> activeStreams = new ConcurrentHashMap<>();

    private AiSession ownSession(Long id) {
        AiSession session = sessions.selectById(id);
        if (session == null || !Objects.equals(session.getUserId(), users.currentUser().userId())
                || Integer.valueOf(1).equals(session.getIsDeleted())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "会话不存在");
        }
        return session;
    }

    @Override
    public AiSession createSession(String requestId, String title, String route) {
        if (requestId == null || requestId.isBlank()) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "请求标识不能为空");
        }
        Long userId = users.currentUser().userId();
        Long existingId = runtime.findCreatedSession(userId, requestId);
        if (existingId != null) {
            AiSession existing = sessions.selectById(existingId);
            if (existing != null && Objects.equals(existing.getUserId(), userId)
                    && !Integer.valueOf(1).equals(existing.getIsDeleted())) return existing;
        }
        String createToken = UUID.randomUUID().toString();
        if (!runtime.acquireSessionCreation(userId, requestId, createToken)) {
            throw new BusinessException(ErrorCodes.CONFLICT, "会话创建请求处理中");
        }
        try {
        existingId = runtime.findCreatedSession(userId, requestId);
        if (existingId != null) {
            AiSession existing = sessions.selectById(existingId);
            if (existing != null && Objects.equals(existing.getUserId(), userId)
                    && !Integer.valueOf(1).equals(existing.getIsDeleted())) return existing;
        }
        String normalizedTitle = title == null || title.isBlank() ? "新会话" : title.trim();
        AiSession session = new AiSession();
        session.setUserId(userId);
        session.setTitle(normalizedTitle);
        session.setLastPageRoute(route);
        session.setStatus("ACTIVE");
        session.setLastMessageTime(LocalDateTime.now());
        session.setVersion(0);
        sessions.insert(session);
        runtime.rememberCreatedSession(userId, requestId, session.getId());
        return session;
        } finally {
            runtime.releaseSessionCreation(userId, requestId, createToken);
        }
    }

    @Override
    public List<AiSession> sessions() {
        return sessions.selectList(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getUserId, users.currentUser().userId())
                .eq(AiSession::getIsDeleted, 0)
                .orderByDesc(AiSession::getLastMessageTime));
    }

    @Override
    public AiSession updateSession(Long sessionId, String title, String status, Integer version) {
        AiSession session = ownSession(sessionId);
        if (version == null || !Objects.equals(version, session.getVersion())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "会话已更新");
        }
        if ("CLOSED".equals(status) && messages.selectCount(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId).eq(AiMessage::getStatus, "STREAMING")) > 0) {
            throw new BusinessException(ErrorCodes.CONFLICT, "会话仍在生成中");
        }
        if (title != null && !title.isBlank()) session.setTitle(title.trim());
        if (status != null) {
            if (!Set.of("ACTIVE", "CLOSED").contains(status)) {
                throw new BusinessException(ErrorCodes.INVALID_REQUEST, "非法会话状态");
            }
            session.setStatus(status);
        }
        // OptimisticLockerInnerInterceptor uses the loaded version in the WHERE clause
        // and increments it after a successful update.
        if (sessions.updateById(session) != 1) {
            throw new BusinessException(ErrorCodes.CONFLICT, "会话已更新，请刷新后重试");
        }
        return session;
    }

    @Override
    public List<AiMessage> messages(Long sessionId) {
        ownSession(sessionId);
        return messages.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId).eq(AiMessage::getIsDeleted, 0).orderByAsc(AiMessage::getId));
    }

    @Override
    public AiMessage message(Long messageId) {
        AiMessage message = messages.selectById(messageId);
        if (message == null || !Objects.equals(message.getUserId(), users.currentUser().userId())
                || Integer.valueOf(1).equals(message.getIsDeleted())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "消息不存在");
        }
        return message;
    }

    @Override
    public SseEmitter stream(Long sessionId, String requestId, String clientMessageId, String question, String route) {
        if (clientMessageId == null || clientMessageId.isBlank() || question == null || question.isBlank()) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "消息标识和问题不能为空");
        }
        AiSession session = ownSession(sessionId);
        if (!"ACTIVE".equals(session.getStatus())) throw new BusinessException(ErrorCodes.CONFLICT, "会话已关闭");
        AiMessage duplicate = messages.selectOne(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId).eq(AiMessage::getClientMessageId, clientMessageId)
                .eq(AiMessage::getIsDeleted, 0));
        if (duplicate != null) {
            if (!Objects.equals(duplicate.getContentSummary(), question)) {
                throw new BusinessException(ErrorCodes.CONFLICT, "消息标识已用于其他内容");
            }
            AiMessage existingAssistant = messages.selectOne(new LambdaQueryWrapper<AiMessage>()
                    .eq(AiMessage::getParentMessageId, duplicate.getId()).eq(AiMessage::getRole, "ASSISTANT")
                    .eq(AiMessage::getIsDeleted, 0));
            if (existingAssistant == null) throw new BusinessException(ErrorCodes.CONFLICT, "原消息仍在初始化");
            return reconnect(existingAssistant.getId(), 0);
        }

        String lockToken = UUID.randomUUID().toString();
        if (!runtime.acquireSessionRun(sessionId, lockToken)) {
            throw new BusinessException(ErrorCodes.CONFLICT, "当前会话已有生成任务");
        }

        try {
        AiMessage user = new AiMessage();
        user.setSessionId(sessionId);
        user.setUserId(users.currentUser().userId());
        user.setClientMessageId(clientMessageId);
        user.setRole("USER");
        user.setContentSummary(question);
        user.setStatus("PENDING");
        user.setLastSequence(0);
        messages.insert(user);

        AiMessage assistant = new AiMessage();
        assistant.setSessionId(sessionId);
        assistant.setUserId(users.currentUser().userId());
        assistant.setParentMessageId(user.getId());
        assistant.setRequestId(requestId);
        assistant.setRole("ASSISTANT");
        assistant.setContentSummary("");
        assistant.setStatus("PENDING");
        assistant.setLastSequence(0);
        messages.insert(assistant);
        user.setStatus("SUCCESS");
        updateInitialState(user);
        assistant.setStatus("STREAMING");
        assistant.setContextSnapshot(route == null ? null : "{\"route\":\"" + route.replace("\"", "") + "\"}");
        updateInitialState(assistant);

        SseEmitter emitter = new SseEmitter(30_000L);
        ActiveStream active = new ActiveStream(emitter, assistant, lockToken);
        activeStreams.put(assistant.getId(), active);
        bindEmitter(active, emitter);
        try {
            publish(active, "message.start", new AiStreamEvent(
                    assistant.getId(), user.getId(), sessionId, requestId, 0, "STREAMING", null, null, null,
                    null, null, null));
        } catch (Exception exception) {
            finishWithFailure(active, exception);
            return emitter;
        }
        CompletableFuture.runAsync(() -> runStream(active, question));
        return emitter;
        } catch (RuntimeException exception) {
            runtime.releaseSessionRun(sessionId, lockToken);
            throw exception;
        }
    }

    @Override
    public SseEmitter reconnect(Long messageId, Integer afterSequence) {
        AiMessage stored = message(messageId);
        if (!"ASSISTANT".equals(stored.getRole())) throw new BusinessException(ErrorCodes.INVALID_REQUEST, "仅助手消息可恢复");
        int sequence = Math.max(0, Objects.requireNonNullElse(afterSequence, 0));
        List<AiRuntimeStore.CachedStreamEvent> events = runtime.eventsAfter(messageId, sequence);
        ActiveStream active = activeStreams.get(messageId);
        if (events.isEmpty() && sequence < Objects.requireNonNullElse(stored.getLastSequence(), 0) && active != null) {
            throw new BusinessException(ErrorCodes.CONFLICT, "AI-03-004 流缓存已过期");
        }
        SseEmitter emitter = new SseEmitter(30_000L);
        if (active != null) bindEmitter(active, emitter);
        try {
            for (AiRuntimeStore.CachedStreamEvent cached : events) sendEvent(emitter, cached.eventName(), cached.event());
            if (active == null) {
                if (events.isEmpty()) sendEvent(emitter, "message.end", terminalEvent(stored));
                emitter.complete();
            }
        } catch (Exception exception) {
            emitter.completeWithError(exception);
        }
        return emitter;
    }

    @Override
    public SseEmitter replay(Long messageId, String requestId) {
        AiMessage source = message(messageId);
        AiMessage userMessage = "USER".equals(source.getRole()) ? source : messages.selectById(source.getParentMessageId());
        if (userMessage == null || !"USER".equals(userMessage.getRole())
                || !Objects.equals(userMessage.getUserId(), users.currentUser().userId())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "无法重放该消息");
        }
        return stream(userMessage.getSessionId(), requestId, "replay-" + messageId + "-" + UUID.randomUUID(), userMessage.getContentSummary(), null);
    }

    private void runStream(ActiveStream active, String question) {
        try {
            gateway.streamWithSystemEvents(active.message.getRequestId(), FloraSystemPrompt.CONTENT, question,
                    delta -> emitDelta(active, delta),
                    error -> finishWithFailure(active, error),
                    () -> finishSuccessfully(active));
        } catch (Exception exception) {
            finishWithFailure(active, exception);
        }
    }

    private void emitDelta(ActiveStream active, LlmGateway.Delta delta) {
        if (active.finalized.get()) return;
        if (runtime.isCancelled(active.message.getId())) { finishCancelled(active); return; }
        if (delta.type() == LlmGateway.Delta.Type.ANSWER) {
            synchronized (active.content) {
                active.content.append(delta.content());
            }
        }
        active.message.setLastSequence(active.message.getLastSequence() + 1);
        try {
            publish(active, "content.delta", new AiStreamEvent(active.message.getId(),
                    active.message.getParentMessageId(), active.message.getSessionId(), active.message.getRequestId(),
                    active.message.getLastSequence(), "STREAMING", delta.content(), delta.type().name(), null,
                    null, null, null));
        } catch (Exception exception) {
            detachEmitter(active);
        }
    }

    private void finishSuccessfully(ActiveStream active) {
        if (!active.finalized.compareAndSet(false, true)) return;
        try {
            synchronized (active.content) {
                active.message.setContentSummary(active.content.toString());
            }
            active.message.setStatus("SUCCESS");
            sendTerminalEvent(active, "message.end", null);
        } catch (Exception exception) {
            completeWithError(active, exception);
        } finally {
            activeStreams.remove(active.message.getId(), active);
            runtime.releaseSessionRun(active.message.getSessionId(), active.lockToken);
        }
    }

    private void finishWithFailure(ActiveStream active, Throwable error) {
        if (!active.finalized.compareAndSet(false, true)) return;
        log.warn("AI gateway stream failed, requestId={}, errorType={}, message={}", active.message.getRequestId(),
                error == null ? "unknown" : error.getClass().getSimpleName(), error == null ? "" : error.getMessage());
        try {
            active.message.setStatus("FAILED");
            active.message.setErrorCode("AI_GATEWAY_ERROR");
            sendTerminalEvent(active, "error", "AI_GATEWAY_ERROR");
        } catch (Exception exception) {
            completeWithError(active, error == null ? exception : error);
        } finally {
            activeStreams.remove(active.message.getId(), active);
            runtime.releaseSessionRun(active.message.getSessionId(), active.lockToken);
        }
    }

    @Override
    public void cancel(Long messageId) {
        AiMessage message = message(messageId);
        if (!"STREAMING".equals(message.getStatus())) return;
        runtime.markCancelled(messageId);
        ActiveStream active = activeStreams.get(messageId);
        if (active != null) {
            finishCancelled(active);
            return;
        }
        message.setStatus("CANCELLED");
        messages.updateById(message);
    }

    private void finishCancelled(ActiveStream active) {
        if (!active.finalized.compareAndSet(false, true)) return;
        try {
            active.message.setStatus("CANCELLED");
            sendTerminalEvent(active, "message.end", null);
        } catch (Exception exception) {
            completeWithError(active, exception);
        } finally {
            activeStreams.remove(active.message.getId(), active);
            runtime.releaseSessionRun(active.message.getSessionId(), active.lockToken);
        }
    }

    private void sendTerminalEvent(ActiveStream active, String eventName, String errorCode) throws Exception {
        active.message.setLastSequence(active.message.getLastSequence() + 1);
        messages.updateById(active.message);
        publish(active, eventName, new AiStreamEvent(active.message.getId(),
                active.message.getParentMessageId(), active.message.getSessionId(), active.message.getRequestId(),
                active.message.getLastSequence(), active.message.getStatus(), null, null, errorCode,
                null, null, active.message.getWarnings()));
        SseEmitter emitter = active.emitter;
        if (emitter != null) emitter.complete();
    }

    private void sendEvent(SseEmitter emitter, String name, AiStreamEvent event) throws Exception {
        emitter.send(SseEmitter.event().name(name).id(event.requestId() + ":" + event.sequence()).data(event));
    }

    private void publish(ActiveStream active, String name, AiStreamEvent event) throws Exception {
        try { runtime.cacheEvent(active.message.getId(), name, event); }
        catch (RuntimeException exception) { log.warn("AI stream cache unavailable, messageId={}", active.message.getId()); }
        SseEmitter emitter = active.emitter;
        if (emitter != null) sendEvent(emitter, name, event);
    }

    private void bindEmitter(ActiveStream active, SseEmitter emitter) {
        SseEmitter previous = active.emitter;
        active.emitter = emitter;
        long generation = active.connectionGeneration.incrementAndGet();
        if (previous != null && previous != emitter) previous.complete();
        emitter.onTimeout(() -> detachEmitter(active, generation));
        emitter.onError(ignored -> detachEmitter(active, generation));
    }

    private void completeWithError(ActiveStream active, Throwable error) {
        SseEmitter emitter = active.emitter;
        if (emitter != null) emitter.completeWithError(error);
    }

    private void detachEmitter(ActiveStream active) { detachEmitter(active, active.connectionGeneration.get()); }

    private void detachEmitter(ActiveStream active, long generation) {
        if (active.connectionGeneration.get() != generation) return;
        active.emitter = null;
        CompletableFuture.delayedExecutor(30, TimeUnit.SECONDS).execute(() -> {
            if (active.connectionGeneration.get() != generation || active.emitter != null || active.finalized.get()) return;
            synchronized (active.content) {
                if (active.content.length() > 0) finishPartially(active); else finishCancelled(active);
            }
        });
    }

    private void finishPartially(ActiveStream active) {
        if (!active.finalized.compareAndSet(false, true)) return;
        try {
            active.message.setContentSummary(active.content.toString());
            active.message.setStatus("PARTIAL_SUCCESS");
            active.message.setWarnings("[\"STREAM_DISCONNECTED\"]");
            sendTerminalEvent(active, "message.end", null);
        } catch (Exception exception) {
            log.warn("AI partial stream finalization failed, messageId={}", active.message.getId(), exception);
        } finally {
            activeStreams.remove(active.message.getId(), active);
            runtime.releaseSessionRun(active.message.getSessionId(), active.lockToken);
        }
    }

    private AiStreamEvent terminalEvent(AiMessage message) {
        return new AiStreamEvent(message.getId(), message.getParentMessageId(), message.getSessionId(),
                message.getRequestId(), Objects.requireNonNullElse(message.getLastSequence(), 0), message.getStatus(),
                null, null, message.getErrorCode(), message.getEvidence(), null, message.getWarnings());
    }

    private void updateInitialState(AiMessage source) {
        AiMessage update = new AiMessage();
        update.setId(source.getId());
        update.setStatus(source.getStatus());
        update.setLastSequence(source.getLastSequence());
        update.setContextSnapshot(source.getContextSnapshot());
        messages.updateById(update);
    }

    private static final class ActiveStream {
        private volatile SseEmitter emitter;
        private final AiMessage message;
        private final String lockToken;
        private final StringBuilder content = new StringBuilder();
        private final AtomicBoolean finalized = new AtomicBoolean(false);
        private final AtomicLong connectionGeneration = new AtomicLong();

        private ActiveStream(SseEmitter emitter, AiMessage message, String lockToken) {
            this.emitter = emitter;
            this.message = message;
            this.lockToken = lockToken;
        }
    }

    @Override
    public AiActionDraft createDraft(Long sessionId, Long messageId, String action, String module, String risk, String payload) {
        ownSession(sessionId);
        AiMessage source = message(messageId);
        if (!Objects.equals(source.getSessionId(), sessionId)) throw new BusinessException(ErrorCodes.NOT_FOUND, "消息不属于该会话");
        if (!Set.of("LOW", "MEDIUM").contains(risk)) throw new BusinessException(ErrorCodes.FORBIDDEN, "仅允许创建低风险或中风险草稿");
        if (!draftRoutes().containsKey(module)) throw new BusinessException(ErrorCodes.INVALID_REQUEST, "目标模块不支持草稿跳转");
        validateDraftPayload(payload);
        AiActionDraft draft = new AiActionDraft();
        draft.setSessionId(sessionId);
        draft.setMessageId(messageId);
        draft.setUserId(users.currentUser().userId());
        draft.setActionType(action);
        draft.setTargetModule(module);
        draft.setRiskLevel(risk);
        draft.setBusinessPayload(payload);
        draft.setStatus("PENDING");
        draft.setExpireTime(LocalDateTime.now().plusMinutes(15));
        draft.setVersion(0);
        drafts.insert(draft);
        return draft;
    }

    @Override
    public List<AiActionDraft> drafts() {
        return drafts.selectList(new LambdaQueryWrapper<AiActionDraft>()
                .eq(AiActionDraft::getUserId, users.currentUser().userId())
                .eq(AiActionDraft::getIsDeleted, 0)
                .orderByDesc(AiActionDraft::getId));
    }

    @Override
    public AiActionDraft draft(Long id) {
        AiActionDraft draft = drafts.selectById(id);
        if (draft == null || !Objects.equals(draft.getUserId(), users.currentUser().userId())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "草稿不存在");
        }
        return draft;
    }

    @Override
    public Map<String, Object> adoptDraft(Long id, Integer version) {
        AiActionDraft draft = drafts.selectById(id);
        if (draft == null || !Objects.equals(draft.getUserId(), users.currentUser().userId()) || !isPendingDraft(draft)
                || draft.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿不可采用");
        }
        if (!Objects.equals(draft.getVersion(), version)) throw new BusinessException(ErrorCodes.CONFLICT, "草稿已更新");
        String prefillToken = UUID.randomUUID().toString();
        draft.setPrefillTokenHash(hash(prefillToken));
        draft.setStatus("ADOPTED");
        draft.setVersion(draft.getVersion() + 1);
        drafts.updateById(draft);
        audit.record(new AuditEvent(users.currentUser().userId(), "ai", "ADOPT_DRAFT", "AI_DRAFT", id, null, null, null, "SUCCESS", null));
        return Map.of("redirectRoute", draftRoutes().get(draft.getTargetModule()), "prefillToken", prefillToken,
                "expiresAt", draft.getExpireTime().toString());
    }

    @Override
    public void cancelDraft(Long id, Integer version) {
        AiActionDraft draft = draft(id);
        if (!isPendingDraft(draft) || !Objects.equals(version, draft.getVersion())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿不可取消");
        }
        draft.setStatus("CANCELLED");
        draft.setVersion(draft.getVersion() + 1);
        drafts.updateById(draft);
    }

    @Override
    public void feedback(Long messageId, String type, String reason, String comment) {
        AiMessage target = message(messageId);
        if (!"ASSISTANT".equals(target.getRole())) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "仅助手消息可反馈");
        }
        if (!Set.of("HELPFUL", "NOT_HELPFUL", "REPORTED").contains(type)) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "非法反馈类型");
        }
        AiFeedback feedback = feedbacks.selectOne(new LambdaQueryWrapper<AiFeedback>()
                .eq(AiFeedback::getMessageId, messageId).eq(AiFeedback::getUserId, users.currentUser().userId())
                .eq(AiFeedback::getIsDeleted, 0));
        boolean existing = feedback != null;
        if (!existing) feedback = new AiFeedback();
        feedback.setMessageId(messageId);
        feedback.setUserId(users.currentUser().userId());
        feedback.setFeedbackType(type);
        feedback.setReasonCode(reason);
        feedback.setCommentSummary(comment == null ? null : comment.substring(0, Math.min(comment.length(), 500)));
        if (existing) feedbacks.updateById(feedback); else feedbacks.insert(feedback);
    }

    @Override
    public Map<String, Object> todos() {
        return todoFacade.currentUserTodos();
    }

    @Override
    public Map<String, Object> pageSuggestions(String route) {
        return Map.of("route", Objects.toString(route, ""), "suggestions", List.of("可询问当前页面的业务规则或创建低风险草稿"));
    }

    private String hash(String value) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private boolean isPendingDraft(AiActionDraft draft) {
        return Set.of("PENDING", "ACTIVE").contains(draft.getStatus());
    }

    private Map<String, String> draftRoutes() {
        return Map.of("profile", "/profile", "approval", "/approvals", "attendance", "/attendance",
                "salary", "/salary", "report", "/reports", "system", "/system", "organization", "/organization");
    }

    private void validateDraftPayload(String payload) {
        if (payload == null || payload.isBlank() || payload.length() > 4000) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "草稿内容必须是受限 JSON 对象");
        }
        try {
            JsonNode root = JSON.readTree(payload);
            if (!root.isObject() || containsForbiddenField(root)) throw new IllegalArgumentException();
        } catch (Exception exception) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "草稿内容包含非法结构或敏感字段");
        }
    }

    private boolean containsForbiddenField(JsonNode node) {
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var field = fields.next();
                String normalized = field.getKey().replace("_", "").toLowerCase();
                if (FORBIDDEN_DRAFT_FIELDS.contains(normalized) || containsForbiddenField(field.getValue())) return true;
            }
        } else if (node.isArray()) {
            for (JsonNode child : node) if (containsForbiddenField(child)) return true;
        }
        return false;
    }
}
