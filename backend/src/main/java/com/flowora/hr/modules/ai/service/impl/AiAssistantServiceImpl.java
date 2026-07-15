package com.flowora.hr.modules.ai.service.impl;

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
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
public class AiAssistantServiceImpl implements AiAssistantService {
    private final CurrentUserProvider users;
    private final AiSessionMapper sessions;
    private final AiMessageMapper messages;
    private final AiActionDraftMapper drafts;
    private final AiFeedbackMapper feedbacks;
    private final LlmGateway gateway;
    private final AuditService audit;
    private final Map<Long, Boolean> cancelled = new ConcurrentHashMap<>();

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
        String normalizedTitle = title == null || title.isBlank() ? "新会话" : title.trim();
        AiSession old = sessions.selectOne(new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getUserId, users.currentUser().userId())
                .eq(AiSession::getLastPageRoute, route)
                .eq(AiSession::getTitle, normalizedTitle)
                .eq(AiSession::getStatus, "ACTIVE")
                .last("LIMIT 1"));
        if (old != null) return old;
        AiSession session = new AiSession();
        session.setUserId(users.currentUser().userId());
        session.setTitle(normalizedTitle);
        session.setLastPageRoute(route);
        session.setStatus("ACTIVE");
        session.setLastMessageTime(LocalDateTime.now());
        session.setVersion(0);
        sessions.insert(session);
        return session;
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
        session.setVersion(session.getVersion() + 1);
        sessions.updateById(session);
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
        if (duplicate != null) throw new BusinessException(ErrorCodes.CONFLICT, "消息已提交");

        AiMessage user = new AiMessage();
        user.setSessionId(sessionId);
        user.setUserId(users.currentUser().userId());
        user.setClientMessageId(clientMessageId);
        user.setRole("USER");
        user.setContentSummary(question);
        user.setStatus("SUCCESS");
        user.setLastSequence(0);
        messages.insert(user);

        AiMessage assistant = new AiMessage();
        assistant.setSessionId(sessionId);
        assistant.setUserId(users.currentUser().userId());
        assistant.setParentMessageId(user.getId());
        assistant.setRequestId(requestId);
        assistant.setRole("ASSISTANT");
        assistant.setContentSummary("");
        assistant.setStatus("STREAMING");
        assistant.setLastSequence(0);
        messages.insert(assistant);

        SseEmitter emitter = new SseEmitter(30_000L);
        CompletableFuture.runAsync(() -> runStream(emitter, assistant, question));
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

    private void runStream(SseEmitter emitter, AiMessage message, String question) {
        StringBuilder content = new StringBuilder();
        AtomicBoolean finalized = new AtomicBoolean(false);
        try {
            gateway.stream(message.getRequestId(), question,
                    delta -> emitDelta(emitter, message, content, delta),
                    error -> finishWithFailure(emitter, message, finalized, error),
                    () -> finishSuccessfully(emitter, message, content, finalized));
        } catch (Exception exception) {
            finishWithFailure(emitter, message, finalized, exception);
        }
    }

    private void emitDelta(SseEmitter emitter, AiMessage message, StringBuilder content, String delta) {
        if (Boolean.TRUE.equals(cancelled.get(message.getId()))) return;
        synchronized (content) {
            content.append(delta);
        }
        message.setLastSequence(message.getLastSequence() + 1);
        try {
            emitter.send(SseEmitter.event().name("message.delta").id(String.valueOf(message.getLastSequence())).data(delta));
        } catch (Exception exception) {
            cancelled.put(message.getId(), true);
        }
    }

    private void finishSuccessfully(SseEmitter emitter, AiMessage message, StringBuilder content, AtomicBoolean finalized) {
        if (!finalized.compareAndSet(false, true)) return;
        try {
            synchronized (content) {
                message.setContentSummary(content.toString());
            }
            message.setStatus(Boolean.TRUE.equals(cancelled.get(message.getId())) ? "CANCELLED" : "SUCCESS");
            messages.updateById(message);
            emitter.send(SseEmitter.event().name("message.end").data(Map.of("messageId", message.getId(), "status", message.getStatus())));
            emitter.complete();
        } catch (Exception exception) {
            emitter.completeWithError(exception);
        } finally {
            cancelled.remove(message.getId());
        }
    }

    private void finishWithFailure(SseEmitter emitter, AiMessage message, AtomicBoolean finalized, Throwable error) {
        if (!finalized.compareAndSet(false, true)) return;
        try {
            message.setStatus("FAILED");
            message.setErrorCode("AI_GATEWAY_ERROR");
            messages.updateById(message);
            emitter.completeWithError(error == null ? new IllegalStateException("AI 网关调用失败") : error);
        } finally {
            cancelled.remove(message.getId());
        }
    }

    @Override
    public void cancel(Long messageId) {
        AiMessage message = message(messageId);
        if ("STREAMING".equals(message.getStatus())) cancelled.put(messageId, true);
    }

    @Override
    public AiActionDraft createDraft(Long sessionId, Long messageId, String action, String module, String risk, String payload) {
        ownSession(sessionId);
        AiMessage source = message(messageId);
        if (!Objects.equals(source.getSessionId(), sessionId)) throw new BusinessException(ErrorCodes.NOT_FOUND, "消息不属于该会话");
        if (!Set.of("LOW", "MEDIUM").contains(risk)) throw new BusinessException(ErrorCodes.FORBIDDEN, "仅允许创建低风险或中风险草稿");
        AiActionDraft draft = new AiActionDraft();
        draft.setSessionId(sessionId);
        draft.setMessageId(messageId);
        draft.setUserId(users.currentUser().userId());
        draft.setActionType(action);
        draft.setTargetModule(module);
        draft.setRiskLevel(risk);
        draft.setBusinessPayload(payload);
        draft.setStatus("ACTIVE");
        draft.setExpireTime(LocalDateTime.now().plusMinutes(15));
        draft.setVersion(0);
        drafts.insert(draft);
        return draft;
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
        if (draft == null || !Objects.equals(draft.getUserId(), users.currentUser().userId()) || !"ACTIVE".equals(draft.getStatus())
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
        return Map.of("redirectRoute", "/" + draft.getTargetModule(), "prefillToken", prefillToken, "expiresAt", draft.getExpireTime().toString());
    }

    @Override
    public void cancelDraft(Long id, Integer version) {
        AiActionDraft draft = draft(id);
        if (!"ACTIVE".equals(draft.getStatus()) || !Objects.equals(version, draft.getVersion())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿不可取消");
        }
        draft.setStatus("CANCELLED");
        draft.setVersion(draft.getVersion() + 1);
        drafts.updateById(draft);
    }

    @Override
    public void feedback(Long messageId, String type, String reason, String comment) {
        message(messageId);
        AiFeedback feedback = new AiFeedback();
        feedback.setMessageId(messageId);
        feedback.setUserId(users.currentUser().userId());
        feedback.setFeedbackType(type);
        feedback.setReasonCode(reason);
        feedback.setCommentSummary(comment);
        feedbacks.insert(feedback);
    }

    @Override
    public Map<String, Object> todos() {
        return Map.of("items", List.of(), "source", "approval/attendance facades pending integration", "generatedAt", OffsetDateTime.now().toString());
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
}
