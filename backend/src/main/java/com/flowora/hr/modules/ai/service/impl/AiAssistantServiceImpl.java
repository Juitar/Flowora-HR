package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.result.PageResult;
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
import com.flowora.hr.modules.ai.service.AiCallLogService;
import com.flowora.hr.modules.ai.service.AiMetrics;
import com.flowora.hr.modules.ai.service.AiRuntimeStore;
import com.flowora.hr.modules.ai.service.AiRuntimeSettings;
import com.flowora.hr.modules.ai.service.AiStreamEvent;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.ai.service.AiIntentClassifier;
import com.flowora.hr.modules.ai.service.AiIntentDecision;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.service.FloraSystemPrompt;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import com.flowora.hr.modules.ai.tool.BusinessTool;
import com.flowora.hr.modules.ai.tool.ToolExecutionBudget;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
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
    private final AiIntentClassifier intents;
    private final ToolRegistry tools;
    private final ObjectMapper objectMapper;
    private final AiRuntimeSettings settings;
    private final AiCallLogService callLogs;
    private final AiMetrics metrics;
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
    public PageResult<AiSession> sessions(long page, long size, String status) {
        Page<AiSession> result = sessions.selectPage(new Page<>(page, size), new LambdaQueryWrapper<AiSession>()
                .eq(AiSession::getUserId, users.currentUser().userId())
                .eq(AiSession::getIsDeleted, 0)
                .eq(status != null && !status.isBlank(), AiSession::getStatus, status)
                .orderByDesc(AiSession::getLastMessageTime)
                .orderByDesc(AiSession::getId));
        return new PageResult<>(result.getTotal(), page, size, result.getRecords());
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
    public PageResult<AiMessage> messages(Long sessionId, long page, long size) {
        ownSession(sessionId);
        Page<AiMessage> result = messages.selectPage(new Page<>(page, size), new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, sessionId).eq(AiMessage::getIsDeleted, 0).orderByDesc(AiMessage::getId));
        return new PageResult<>(result.getTotal(), page, size, new java.util.ArrayList<>(result.getRecords().reversed()));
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
    public SseEmitter stream(Long sessionId, String requestId, String clientMessageId, String question, PageContext context) {
        if (!settings.enabled()) throw new BusinessException(ErrorCodes.CONFLICT, "AI 助手当前未启用");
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
        assistant.setContextSnapshot(contextSnapshot(context));
        updateInitialState(assistant);

        SseEmitter emitter = new SseEmitter(emitterTimeoutMillis());
        ActiveStream active = new ActiveStream(emitter, assistant, lockToken, context);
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
        SecurityContext securityContext = captureSecurityContext();
        CompletableFuture.runAsync(() -> runStreamWithSecurityContext(active, question, securityContext));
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
        ActiveStream active = activeStreams.get(messageId);
        metrics.reconnect(moduleOf(stored.getContextSnapshot()));
        SseEmitter emitter = new SseEmitter(emitterTimeoutMillis());
        try {
            if (active != null) {
                synchronized (active.emitterLock) {
                    List<AiRuntimeStore.CachedStreamEvent> events = runtime.eventsAfter(messageId, sequence);
                    if (events.isEmpty() && sequence < Objects.requireNonNullElse(stored.getLastSequence(), 0)) {
                        throw new BusinessException(ErrorCodes.CONFLICT, "AI-03-004 流缓存已过期");
                    }
                    bindEmitterLocked(active, emitter);
                    for (AiRuntimeStore.CachedStreamEvent cached : events) sendEvent(emitter, cached.eventName(), cached.event());
                }
            } else {
                List<AiRuntimeStore.CachedStreamEvent> events = runtime.eventsAfter(messageId, sequence);
                for (AiRuntimeStore.CachedStreamEvent cached : events) sendEvent(emitter, cached.eventName(), cached.event());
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
        return stream(userMessage.getSessionId(), requestId, "replay-" + messageId + "-" + UUID.randomUUID(), userMessage.getContentSummary(), PageContext.legacy(null));
    }

    private void runStream(ActiveStream active, String question) {
        try {
            Orchestration result = orchestrate(active, question);
            if (result.directResponse() != null) {
                emitDelta(active, new LlmGateway.Delta(result.directResponse(), LlmGateway.Delta.Type.ANSWER));
                finishWithStatus(active, result.terminalStatus());
                return;
            }
            gateway.streamWithSystemEvents(active.message.getRequestId(), FloraSystemPrompt.CONTENT, result.prompt(),
                    delta -> emitDelta(active, delta),
                    error -> finishWithFailure(active, error),
                    () -> finishSuccessfully(active));
        } catch (Exception exception) {
            finishWithFailure(active, exception);
        }
    }

    private Orchestration orchestrate(ActiveStream active, String question) throws Exception {
        AiIntentDecision decision = intents.classify(active.message.getRequestId(), plannerConversation(active, question), active.context);
        active.message.setIntentType(decision.type().name());
        AiMessage intentUpdate = new AiMessage();
        intentUpdate.setId(active.message.getId());
        intentUpdate.setIntentType(active.message.getIntentType());
        messages.updateById(intentUpdate);
        publishAction(active, Map.of("type", "INTENT", "intent", decision.type().name(), "confidence", decision.confidence()));
        if (decision.type() == AiIntentType.PLANNER_FAILED) {
            return Orchestration.direct("AI 工具规划暂时不可用，请重试。本次没有查询业务数据。", "FAILED");
        }
        if (decision.type() == AiIntentType.TOOL_UNAVAILABLE) {
            return Orchestration.direct("工具无权访问。当前账号没有读取该目标业务或系统数据的权限。", "PARTIAL_SUCCESS");
        }
        if (decision.type() == AiIntentType.RESIGNATION_DRAFT) {
            if (!"CREATE".equalsIgnoreCase(decision.slots() == null ? "" : decision.slots().path("operation").asText())) {
                return Orchestration.direct("我不会据此创建离职申请草稿。请明确说明需要发起离职；如需了解进度，我会只查询现有流程。", "PARTIAL_SUCCESS");
            }
            return createResignationDraft(active, decision, question);
        }
        if (isDraftIntent(decision.type())) {
            if (!"CREATE".equalsIgnoreCase(decision.slots() == null ? "" : decision.slots().path("operation").asText())) {
                return Orchestration.direct("我需要先确认你希望创建这份草稿；确认后我只会预填表单，不会提交申请。", "PARTIAL_SUCCESS");
            }
            AiActionDraft draft = createDraft(active.message.getSessionId(), active.message.getId(), draftAction(decision.type()),
                    draftModule(decision.type()), "MEDIUM", draftPayload(decision, question));
            publishDraftAction(active, draft);
            return Orchestration.direct(draftResponse(draft, true), "SUCCESS");
        }
        AiActionDraft pendingDraft = latestPendingDraft(active.message.getSessionId());
        if (pendingDraft != null && isDraftFollowUp(decision.type(), question)) {
            updateDraftFromFollowUp(pendingDraft, decision, question);
            publishDraftAction(active, pendingDraft);
            return Orchestration.direct(draftResponse(pendingDraft, false), "SUCCESS");
        }
        String toolCode = toolFor(decision.type());
        if (toolCode == null && decision.slots() != null) {
            String proposed = decision.slots().path("toolCode").asText("");
            // The registry is the single authorization boundary. Preserve a deterministic
            // classifier choice so an unauthorized tool becomes a structured BLOCKED result
            // instead of silently falling back to an ungrounded model answer.
            if (!proposed.isBlank()) toolCode = proposed;
        }
        if (toolCode == null) {
            if (decision.type() == AiIntentType.NAVIGATE) publishAction(active, Map.of("type", "NAVIGATE", "route", navigationRoute(active.context.route())));
            return Orchestration.model(question);
        }
        ToolExecutionBudget budget = new ToolExecutionBudget(settings.maxToolRounds(), settings.maxToolCalls(),
                settings.toolCallTimeout(), settings.totalToolTimeout());
        budget.beginRound();
        ObjectNode input = (ObjectNode) toolInput(active.context, decision, question);
        Orchestration employeeResolution = resolveEmployeeReference(active, toolCode, decision, input, budget);
        if (employeeResolution != null) return employeeResolution;
        publishTool(active, "tool.start", toolCode, "RUNNING", null);
        active.message.setToolCalls(objectMapper.writeValueAsString(List.of(toolCode)));
        BusinessTool.ToolResult result = tools.execute(users.currentUser(), active.context.route(), toolCode,
                input, budget);
        publishTool(active, "tool.end", toolCode, result.status(), result.warning());
        if (!"SUCCESS".equals(result.status())) metrics.toolFailure(moduleOf(active.context.route()), toolCode, result.status());
        if (result.evidence() != null) {
            Object evidence = objectMapper.readTree("{\"source\":\"" + result.evidence().replace("\"", "") + "\"}");
            active.message.setEvidence(objectMapper.writeValueAsString(evidence));
            publish(active, "evidence", nextEvent(active, "STREAMING", null, null, null, evidence, null, null));
        }
        if (result.warning() != null) {
            active.message.setWarnings("[\"" + result.warning() + "\"]");
        }
        if (!"SUCCESS".equals(result.status())) {
            active.message.setWarnings("[\"TOOL_" + result.status() + "\"]");
            return Orchestration.direct(toolUnavailableResponse(toolCode, result.status(), result.warning()), "PARTIAL_SUCCESS");
        }
        publishToolActions(active, toolCode, result);
        if ("self.todos".equals(toolCode) && tools.availableTo(users.currentUser(), "notification.unreadSummary")) {
            publishTool(active, "tool.start", "notification.unreadSummary", "RUNNING", null);
            BusinessTool.ToolResult notification = tools.execute(users.currentUser(), active.context.route(),
                    "notification.unreadSummary", input, budget);
            publishTool(active, "tool.end", "notification.unreadSummary", notification.status(), notification.warning());
            if (notification.evidence() != null) publish(active, "evidence", nextEvent(active, "STREAMING", null, null,
                    null, Map.of("source", notification.evidence()), null, null));
            publishToolActions(active, "notification.unreadSummary", notification);
        }
        return Orchestration.direct(toolResponse(toolCode, result.data()), "SUCCESS");
    }

    private Orchestration resolveEmployeeReference(ActiveStream active, String toolCode, AiIntentDecision decision,
                                                   ObjectNode input, ToolExecutionBudget budget) throws Exception {
        if (!Set.of("employee.summary", "employee.completeness", "employee.changeSummary", "attendance.employeeSummary", "transfer.instanceSummary").contains(toolCode)
                || input.path("employeeId").canConvertToLong()) return null;
        String query = decision.slots() == null ? "" : decision.slots().path("employeeQuery").asText("").trim();
        if (query.isBlank()) return null;
        publishTool(active, "tool.start", "employee.search", "RUNNING", null);
        ObjectNode searchInput = objectMapper.createObjectNode().put("keyword", query.length() > 64 ? query.substring(0, 64) : query);
        BusinessTool.ToolResult search = tools.execute(users.currentUser(), active.context.route(), "employee.search", searchInput, budget);
        publishTool(active, "tool.end", "employee.search", search.status(), search.warning());
        if (!"SUCCESS".equals(search.status())) return Orchestration.direct(toolUnavailableResponse("employee.search", search.status(), search.warning()), "PARTIAL_SUCCESS");
        JsonNode candidates = search.data().path("candidates");
        if (candidates.size() != 1 || !candidates.get(0).path("employeeId").canConvertToLong()) {
            publishToolActions(active, "employee.search", search);
            return Orchestration.direct(candidates.isEmpty() ? "在你当前可查看的数据范围内没有找到该员工。" : "找到多位匹配员工，请先选择要查看的员工。", "PARTIAL_SUCCESS");
        }
        input.put("employeeId", candidates.get(0).path("employeeId").asLong());
        return null;
    }

    private void publishDraftAction(ActiveStream active, AiActionDraft draft) throws Exception {
        publishAction(active, Map.of("type", "DRAFT", "draftId", draft.getId(), "actionType", draft.getActionType(),
                "route", draftRoute(draft.getActionType()), "status", draft.getStatus(), "version", draft.getVersion()));
    }

    private AiActionDraft latestPendingDraft(Long sessionId) {
        return drafts.selectOne(new LambdaQueryWrapper<AiActionDraft>()
                .eq(AiActionDraft::getSessionId, sessionId).eq(AiActionDraft::getUserId, users.currentUser().userId())
                .in(AiActionDraft::getStatus, List.of("PENDING", "ACTIVE", "ADOPTED")).eq(AiActionDraft::getIsDeleted, 0)
                .gt(AiActionDraft::getExpireTime, LocalDateTime.now()).orderByDesc(AiActionDraft::getId).last("LIMIT 1"));
    }

    private void updateDraftFromFollowUp(AiActionDraft draft, AiIntentDecision decision, String question) {
        try {
            JsonNode stored = JSON.readTree(draft.getBusinessPayload());
            ObjectNode payload = stored instanceof ObjectNode object ? object.deepCopy() : JSON.createObjectNode();
            applyFollowUpFields(draft.getActionType(), payload, decision, question);
            draft.setBusinessPayload(JSON.writeValueAsString(payload));
            if (drafts.updateById(draft) != 1) throw new BusinessException(ErrorCodes.CONFLICT, "草稿已更新，请重新生成");
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "无法更新草稿内容");
        }
    }

    private void applyFollowUpFields(String action, ObjectNode payload, AiIntentDecision decision, String question) {
        if ("LEAVE_DRAFT".equals(action)) {
            applyLeaveDates(payload, question);
            if (question.contains("家里") || question.contains("家庭")) payload.put("reason", "家庭事务");
            java.util.regex.Matcher reason = java.util.regex.Pattern.compile("(?:原因是|因为|事由是)[:：]?([^，。；]{2,100})").matcher(question);
            if (reason.find()) payload.put("reason", reason.group(1).trim());
            java.util.regex.Matcher hours = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*小时").matcher(question);
            if (hours.find()) payload.put("durationHours", Double.parseDouble(hours.group(1)));
        }
        if ("RESIGNATION_DRAFT".equals(action) && decision.slots() != null && decision.slots().isObject()) {
            for (String field : List.of("resignDate", "resignType", "resignReason", "detailReason", "handoverNote")) {
                String value = decision.slots().path(field).asText("").trim();
                if (!value.isBlank() && value.length() <= 512) payload.put(field, value);
            }
        }
    }

    private void applyLeaveDates(ObjectNode payload, String question) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        List<LocalDate> dates = mentionedDates(question);
        LocalDate start = validDate(payload.path("startDate").asText(null));
        LocalDate end = validDate(payload.path("endDate").asText(null));
        if (start == null && !dates.isEmpty()) start = dates.getFirst();
        if (end == null && dates.size() > 1) end = dates.get(1);
        if (start == null && question.contains("今天")) start = today;
        else if (start == null && question.contains("明天")) start = today.plusDays(1);
        if (end == null && question.contains("后天")) end = today.plusDays(2);
        else if (end == null && question.contains("明天") && question.contains("结束")) end = today.plusDays(1);
        Integer days = mentionedDurationDays(question);
        if (start == null && days != null) start = today;
        if (end == null && start != null && days != null) end = start.plusDays(days - 1L);
        if (days == null && start != null && end != null) days = Math.toIntExact(ChronoUnit.DAYS.between(start, end) + 1);
        if (start != null) payload.put("startDate", start.toString());
        if (end != null) payload.put("endDate", end.toString());
        if (days != null) {
            payload.put("durationDays", days);
            if (!payload.has("durationHours")) payload.put("durationHours", days * 8D);
        }
        // Date-only language is intentionally converted into an editable workday interval.
        // The attendance form remains the final authority and asks the user to verify it.
        if (start != null && !payload.hasNonNull("startTime")) payload.put("startTime", LocalDateTime.of(start, LocalTime.of(9, 0)).toString());
        if (end != null && !payload.hasNonNull("endTime")) payload.put("endTime", LocalDateTime.of(end, LocalTime.of(18, 0)).toString());
    }

    private LocalDate validDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalDate.parse(value); }
        catch (RuntimeException ignored) { return null; }
    }

    private Orchestration createResignationDraft(ActiveStream active, AiIntentDecision decision, String question) throws Exception {
        JsonNode slots = decision.slots();
        String employeeQuery = slot(slots, "employeeQuery");
        String employeeNo = slot(slots, "employeeNo");
        String departmentName = slot(slots, "departmentName");
        String positionName = slot(slots, "positionName");
        if (employeeQuery.isBlank()) employeeQuery = employeeNo;
        if (employeeQuery.isBlank()) {
            return Orchestration.direct("请先告诉我需要办理离职的员工姓名或工号。", "PARTIAL_SUCCESS");
        }
        ToolExecutionBudget budget = new ToolExecutionBudget(settings.maxToolRounds(), settings.maxToolCalls(),
                settings.toolCallTimeout(), settings.totalToolTimeout());
        budget.beginRound();
        publishTool(active, "tool.start", "employee.search", "RUNNING", null);
        ObjectNode input = objectMapper.createObjectNode();
        input.put("keyword", employeeQuery.length() > 64 ? employeeQuery.substring(0, 64) : employeeQuery);
        BusinessTool.ToolResult search = tools.execute(users.currentUser(), active.context.route(), "employee.search", input, budget);
        publishTool(active, "tool.end", "employee.search", search.status(), search.warning());
        if (!"SUCCESS".equals(search.status())) {
            return Orchestration.direct(toolUnavailableResponse("employee.search", search.status(), search.warning()), "PARTIAL_SUCCESS");
        }
        List<JsonNode> candidates = filterEmployeeCandidates(search.data().path("candidates"), employeeNo,
                departmentName, positionName);
        if (candidates.size() != 1 || !candidates.get(0).path("employeeId").canConvertToLong()) {
            publishEmployeeCandidateActions(active, candidates);
            return Orchestration.direct(candidates.isEmpty()
                    ? "在你当前可查看的数据范围内，没有找到同时符合姓名、工号、部门或职位条件的员工，无法起草离职申请。"
                    : "找到多位匹配员工，请先选择要办理离职的员工。", "PARTIAL_SUCCESS");
        }
        long employeeId = candidates.get(0).path("employeeId").asLong();
        AiIntentDecision resolved = new AiIntentDecision(decision.type(), decision.confidence(),
                decision.slots() == null || !decision.slots().isObject() ? objectMapper.createObjectNode()
                        : ((ObjectNode) decision.slots()).deepCopy(), decision.modelClassified());
        ObjectNode resolvedSlots = (ObjectNode) resolved.slots();
        resolvedSlots.put("employeeId", String.valueOf(employeeId));
        normalizeResignationFields(resolvedSlots);
        expandResignationReason(active.message.getRequestId(), resolvedSlots);
        AiActionDraft draft = createDraft(active.message.getSessionId(), active.message.getId(), "RESIGNATION_DRAFT",
                "transfer", "MEDIUM", draftPayload(resolved, question));
        publishDraftAction(active, draft);
        return Orchestration.direct("已为 " + candidates.get(0).path("name").asText("该员工")
                + " 创建离职申请草稿。采用后会打开原离职表单，请补全离职日期、类型、交接人和原因后再提交。", "SUCCESS");
    }

    private void normalizeResignationFields(ObjectNode slots) {
        String category = normalizedResignationCategory(slots.path("resignReason").asText(""));
        String type = slots.path("resignType").asText("").trim();
        if (category == null) category = normalizedResignationCategory(type);
        if (category == null) slots.remove("resignReason");
        else slots.put("resignReason", category);
        if (normalizedResignationCategory(type) != null) slots.remove("resignType");
    }

    private String normalizedResignationCategory(String value) {
        return switch (Objects.toString(value, "").trim().toUpperCase(java.util.Locale.ROOT)) {
            case "VOLUNTARY", "主动离职" -> "VOLUNTARY";
            case "INVOLUNTARY", "非自愿离职" -> "INVOLUNTARY";
            default -> null;
        };
    }

    private void expandResignationReason(String requestId, ObjectNode slots) {
        String original = slots.path("detailReason").asText("").trim();
        if (original.isBlank() || original.length() >= 30) return;
        String systemPrompt = "你负责润色 HR 离职申请的详细说明。将用户原意改写为30至60个中文字符的完整申请说明，使用两句以内，语气客观、专业。"
                + "可以补充同义表达，但禁止添加日期、公司、岗位、薪酬、绩效、交接人、法律评价或用户未提供的具体事实。只输出改写结果，不要标题、引号或解释。";
        gateway.complete(requestId + "-reason", systemPrompt, original).map(this::safeExpandedReason)
                .filter(value -> !value.isBlank()).ifPresent(value -> slots.put("detailReason", value));
    }

    private String safeExpandedReason(String value) {
        String result = Objects.toString(value, "").replaceAll("[\\r\\n]+", " ").trim();
        if ((result.startsWith("\"") && result.endsWith("\""))
                || (result.startsWith("“") && result.endsWith("”"))) result = result.substring(1, result.length() - 1).trim();
        return result.length() > 512 ? result.substring(0, 512) : result;
    }

    private String slot(JsonNode slots, String field) {
        if (slots == null) return "";
        String value = slots.path(field).asText("").trim();
        return value.length() > 64 ? value.substring(0, 64) : value;
    }

    private List<JsonNode> filterEmployeeCandidates(JsonNode candidates, String employeeNo,
                                                     String departmentName, String positionName) {
        if (!candidates.isArray()) return List.of();
        List<JsonNode> filtered = new ArrayList<>();
        candidates.forEach(candidate -> {
            if (!employeeNo.isBlank() && !sameVisibleValue(candidate.path("employeeNo").asText(""), employeeNo)) return;
            if (!departmentName.isBlank() && !matchesVisibleValue(candidate.path("departmentName").asText(""), departmentName)) return;
            if (!positionName.isBlank() && !matchesVisibleValue(candidate.path("positionName").asText(""), positionName)) return;
            filtered.add(candidate);
        });
        return filtered;
    }

    private boolean sameVisibleValue(String actual, String expected) {
        return normalizeVisibleValue(actual).equals(normalizeVisibleValue(expected));
    }

    private boolean matchesVisibleValue(String actual, String expected) {
        String normalizedActual = normalizeVisibleValue(actual);
        String normalizedExpected = normalizeVisibleValue(expected);
        return !normalizedActual.isBlank() && !normalizedExpected.isBlank()
                && (normalizedActual.contains(normalizedExpected) || normalizedExpected.contains(normalizedActual));
    }

    private String normalizeVisibleValue(String value) {
        return Objects.toString(value, "").replaceAll("[\\s　]+", "").toLowerCase(java.util.Locale.ROOT);
    }

    private void publishEmployeeCandidateActions(ActiveStream active, List<JsonNode> candidates) throws Exception {
        for (JsonNode candidate : candidates) {
            if (!candidate.path("employeeId").canConvertToLong()) continue;
            String label = "选择 " + candidate.path("name").asText("员工")
                    + "（" + candidate.path("employeeNo").asText("--") + "）";
            publishAction(active, Map.of("type", "NAVIGATE", "label", label,
                    "route", "/organization/employees?employeeId=" + candidate.path("employeeId").asLong()));
        }
    }

    private String plannerConversation(ActiveStream active, String question) {
        List<AiMessage> recent = messages.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getSessionId, active.message.getSessionId()).eq(AiMessage::getIsDeleted, 0)
                .orderByDesc(AiMessage::getId).last("LIMIT 6"));
        StringBuilder context = new StringBuilder("Runtime context: current date is ")
                .append(LocalDate.now(ZoneId.of("Asia/Shanghai"))).append("; timezone is Asia/Shanghai.\n");
        if (recent != null && !recent.isEmpty()) {
            context.append("Recent conversation:\n");
            for (int index = recent.size() - 1; index >= 0; index--) {
                AiMessage message = recent.get(index);
                String content = Objects.toString(message.getContentSummary(), "").replaceAll("[\\r\\n]+", " ").trim();
                if (!content.isBlank()) context.append("USER".equals(message.getRole()) ? "User: " : "Assistant: ")
                        .append(content, 0, Math.min(content.length(), 300)).append('\n');
            }
        }
        return context.append("Current user request: ").append(question).toString();
    }

    private List<LocalDate> mentionedDates(String question) {
        java.util.List<LocalDate> dates = new java.util.ArrayList<>();
        java.util.regex.Matcher iso = java.util.regex.Pattern.compile("(\\d{4})-(\\d{1,2})-(\\d{1,2})").matcher(question);
        while (iso.find()) addDate(dates, iso.group(1), iso.group(2), iso.group(3));
        if (!dates.isEmpty()) return dates;
        java.util.regex.Matcher shortDate = java.util.regex.Pattern.compile("(?<!\\d)(\\d{1,2})[/.](\\d{1,2})(?!\\d)").matcher(question);
        while (shortDate.find()) addDate(dates, String.valueOf(LocalDate.now(ZoneId.of("Asia/Shanghai")).getYear()), shortDate.group(1), shortDate.group(2));
        java.util.regex.Matcher chineseDate = java.util.regex.Pattern.compile("(?<!\\d)(\\d{1,2})月(\\d{1,2})日?").matcher(question);
        while (chineseDate.find()) addDate(dates, String.valueOf(LocalDate.now(ZoneId.of("Asia/Shanghai")).getYear()), chineseDate.group(1), chineseDate.group(2));
        return dates;
    }

    private void addDate(List<LocalDate> dates, String year, String month, String day) {
        try { dates.add(LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day))); }
        catch (RuntimeException ignored) { }
    }

    private Integer mentionedDurationDays(String question) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?:为期|共|请假)?\\s*(\\d+|一|两|三|四|五|六|七|八|九|十)\\s*(?:天|日)").matcher(question);
        if (!matcher.find()) return null;
        String value = matcher.group(1);
        if (value.matches("\\d+")) return Integer.parseInt(value);
        return Map.of("一", 1, "两", 2, "三", 3, "四", 4, "五", 5, "六", 6, "七", 7, "八", 8, "九", 9, "十", 10).get(value);
    }

    private boolean isDraftFollowUp(AiIntentType type, String question) {
        if (type != AiIntentType.GENERAL_QA) return false;
        String value = question == null ? "" : question.trim();
        return value.contains("今天") || value.contains("明天") || value.contains("后天")
                || value.matches(".*\\d{4}-\\d{2}-\\d{2}.*") || value.matches(".*\\d{1,2}[/.]\\d{1,2}.*") || value.matches(".*\\d{1,2}月\\d{1,2}日?.*")
                || value.matches(".*(?:\\d+|一|两|三|四|五|六|七|八|九|十)\\s*(?:天|日).*") || value.matches(".*\\d+(?:\\.\\d+)?\\s*小时.*")
                || value.contains("家里") || value.contains("家庭") || value.contains("原因") || value.contains("事由")
                || value.contains("开始") || value.contains("结束") || value.matches("(?i).*(ok|好的|写一下|帮我写).*" );
    }

    private String draftResponse(AiActionDraft draft, boolean created) {
        try {
            JsonNode payload = JSON.readTree(draft.getBusinessPayload());
            if ("LEAVE_DRAFT".equals(draft.getActionType())) {
                java.util.List<String> missing = new java.util.ArrayList<>();
                if (!payload.hasNonNull("startTime") || !payload.hasNonNull("endTime")) missing.add("具体开始和结束时间");
                if (!payload.hasNonNull("durationHours")) missing.add("请假时长");
                if (!payload.hasNonNull("reason")) missing.add("请假原因");
                String range = payload.hasNonNull("startDate") || payload.hasNonNull("endDate")
                        ? "已记录日期范围 " + payload.path("startDate").asText("待确认") + " 至 " + payload.path("endDate").asText("待确认") + "。" : "";
                String leaveName = Map.of("ANNUAL", "年假", "SICK", "病假", "PERSONAL", "事假", "MARRIAGE", "婚假", "MATERNITY", "产假", "BEREAVEMENT", "丧假", "COMP_TIME", "调休")
                        .getOrDefault(payload.path("leaveType").asText(), "请假");
                String prefix = created ? "已创建" + leaveName + "申请草稿。" : "已更新" + leaveName + "申请草稿。";
                return prefix + range + (missing.isEmpty() ? "请打开草稿并采用，原表单会再次校验后提交。" : "还需要确认：" + String.join("、", missing) + "。你可以继续告诉我，或先打开草稿在原表单补全。");
            }
            return (created ? "已创建" : "已更新") + "草稿。请打开草稿抽屉核对并采用，原业务页面负责最终校验和提交。";
        } catch (Exception exception) {
            return "草稿已创建。请打开草稿抽屉核对并采用。";
        }
    }

    private String toolUnavailableResponse(String toolCode, String status, String warning) {
        return switch (Objects.toString(warning, "")) {
            case "TOOL_PERMISSION_DENIED" -> "工具无权访问。当前账号没有该业务数据的访问权限。";
            case "TOOL_INPUT_REQUIRED", "TOOL_INPUT_INVALID" -> "请补充查询对象或条件。";
            case "TOOL_DATA_UNAVAILABLE" -> "暂时没有可读取的数据。";
            case "TOOL_UNKNOWN" -> "暂时无法使用此查询。";
            default -> "BLOCKED".equals(status) ? "当前无法访问这项数据。" : "暂时无法读取该数据，请稍后再试。";
        };
    }

    private String toolResponse(String toolCode, JsonNode data) throws Exception {
        if ("employee.search".equals(toolCode)) {
            int count = data.path("count").asInt(0);
            if (count == 0) return "在你当前可查看的数据范围内没有找到匹配员工。请补充姓名或工号后再试。";
            StringBuilder response = new StringBuilder("找到 ").append(count).append(" 位匹配员工，请选择要查看的档案：");
            JsonNode candidates = data.path("candidates");
            for (int index = 0; index < Math.min(5, candidates.size()); index++) {
                JsonNode candidate = candidates.get(index);
                response.append("\n- ").append(candidate.path("name").asText("员工"))
                        .append("（").append(candidate.path("employeeNo").asText("--")).append("）")
                        .append(candidate.path("departmentName").asText("").isBlank() ? "" : "，" + candidate.path("departmentName").asText());
            }
            return response.toString();
        }
        if ("employee.summary".equals(toolCode)) {
            return "员工档案摘要：" + data.path("name").asText("--") + "（" + data.path("employeeNo").asText("--") + "），账号状态 "
                    + data.path("accountStatus").asText("--") + "，员工状态 " + data.path("status").asText("--") + "。";
        }
        if ("employee.completeness".equals(toolCode)) {
            JsonNode missing = data.path("missingFields");
            return missing.isEmpty() ? "该员工在你可查看的非敏感字段中资料完整。"
                    : "该员工仍缺少 " + String.join("、", objectMapper.convertValue(missing, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {})) + "。";
        }
        if ("employee.changeSummary".equals(toolCode)) {
            return "已读取该员工最近 " + data.path("changes").size() + " 条受控变更摘要。";
        }
        if ("self.todos".equals(toolCode)) {
            int total = data.path("total").asInt(0);
            StringBuilder response = total == 0
                    ? new StringBuilder("暂时无待办。")
                    : new StringBuilder("你有 ").append(total).append(" 项待办：");
            JsonNode items = data.path("items");
            for (int index = 0; index < Math.min(5, items.size()); index++) response.append("\n- ").append(items.get(index).path("title").asText("待办事项"));
            if (data.path("partial").asBoolean(false)) response.append("\n部分待办来源暂不可用。");
            return response.toString();
        }
        if ("salary.myPayslipStatus".equals(toolCode) || "salary.myPayslips".equals(toolCode)) {
            if (data.isEmpty()) return "暂无可查看工资条。";
            StringBuilder response = new StringBuilder("已读取你的真实工资条状态，共 ").append(data.size()).append(" 条。");
            for (int index = 0; index < Math.min(5, data.size()); index++) {
                JsonNode item = data.get(index);
                response.append("\n- ").append(item.path("salaryMonth").asText("未知月份"))
                        .append("：").append(item.path("publishStatus").asText("状态未知"));
            }
            return response.toString();
        }
        if ("notification.myUnread".equals(toolCode)) {
            int unread = data.path("unread").asInt(0);
            return unread == 0 ? "暂时没有未读通知。" : "你有 " + unread + " 条未读通知。";
        }
        if ("auth.mySecuritySummary".equals(toolCode)) return "账号安全摘要：账号状态 " + data.path("accountStatus").asText("--") + "，员工状态 " + data.path("employeeStatus").asText("--") + "。";
        if ("auth.myLoginSummary".equals(toolCode)) return data.path("count").asInt(0) == 0 ? "最近没有可展示的登录记录。" : "最近 " + data.path("count").asInt() + " 次登录均已按安全策略脱敏展示。";
        if ("permission.myCapabilitySummary".equals(toolCode)) return "你当前有 " + data.path("permissionCount").asInt(0) + " 项权限，角色：" + data.path("roles").toString() + "，数据范围：" + data.path("dataScope").asText("--") + "。";
        if ("org.departmentSummary".equals(toolCode)) return "部门摘要：" + data.path("name").asText("--") + "，负责人 " + data.path("managerName").asText("未设置") + "，员工 " + data.path("employeeCount").asLong(0) + " 人。";
        if ("org.mergePreview".equals(toolCode)) return "合并预检：将影响 " + data.path("affectedEmployeeCount").asLong(0) + " 名员工和 " + data.path("childDepartmentCount").asLong(0) + " 个子部门；未执行任何合并。";
        if ("transfer.instanceSummary".equals(toolCode)) {
            if (data.has("items")) {
                JsonNode items = data.path("items");
                if (items.isEmpty()) return "在你当前可查看的范围内，没有找到该员工的离职流程。";
                JsonNode latest = items.get(0);
                return "已找到 " + items.size() + " 条离职流程。最新一条状态：" + latest.path("statusDesc").asText("--")
                        + "，当前节点：" + latest.path("currentNodeName").asText("--") + "，最近更新：" + latest.path("updateTime").asText("--") + "。";
            }
            return "已读取该人事流程摘要。可通过下方操作查看受控详情。";
        }
        if ("profile.mySummary".equals(toolCode)) {
            return "已读取你的真实档案摘要。当前账号状态：" + data.path("accountStatus").asText("未知")
                    + "，员工状态：" + data.path("status").asText("未知") + "。";
        }
        if ("attendance.myBalances".equals(toolCode)) {
            return "已读取你的真实假期余额摘要。请在考勤页面查看各假期类型的受控明细。";
        }
        if ("attendance.mySummary".equals(toolCode)) {
            return "已读取你的真实月度考勤摘要。请在考勤月报页面核对出勤、异常、请假和加班明细。";
        }
        return "已读取该项真实数据。为保护隐私，助手仅展示脱敏摘要，请前往原业务页面核对明细。";
    }

    private void publishToolActions(ActiveStream active, String toolCode, BusinessTool.ToolResult result) throws Exception {
        if (!result.allowedActions().isEmpty()) {
            for (Map<String, Object> action : result.allowedActions()) publishAction(active, action);
            return;
        }
        // Compatibility for persisted/old tool responses while canonical tools move to allowedActions.
        if (Set.of("employee.summary", "employee.completeness", "employee.changeSummary").contains(toolCode)) {
            long employeeId = result.data().path("employeeId").asLong(0);
            if (employeeId > 0) publishAction(active, Map.of("type", "NAVIGATE", "label", "查看员工档案",
                    "route", "/organization/employees?employeeId=" + employeeId));
        }
    }

    private record Orchestration(String prompt, String directResponse, String terminalStatus) {
        static Orchestration model(String prompt) { return new Orchestration(prompt, null, null); }
        static Orchestration direct(String response, String status) { return new Orchestration(null, response, status); }
    }

    private void publishTool(ActiveStream active, String name, String code, String status, String warning) throws Exception {
        Map<String, Object> action = new java.util.LinkedHashMap<>();
        action.put("toolCode", code);
        action.put("status", status);
        if (warning != null) action.put("warning", warning);
        publish(active, name, nextEvent(active, status, null, null, null, null, action,
                warning == null ? null : List.of(warning)));
    }

    private void publishAction(ActiveStream active, Map<String, Object> action) throws Exception {
        publish(active, "action", nextEvent(active, "STREAMING", null, null, null, null, action, null));
    }

    private AiStreamEvent nextEvent(ActiveStream active, String status, String delta, String deltaType, String errorCode,
                                    Object evidence, Object action, Object warnings) {
        active.message.setLastSequence(active.message.getLastSequence() + 1);
        return new AiStreamEvent(active.message.getId(), active.message.getParentMessageId(), active.message.getSessionId(),
                active.message.getRequestId(), active.message.getLastSequence(), status, delta, deltaType, errorCode, evidence, action, warnings);
    }

    private JsonNode toolInput(PageContext context, AiIntentDecision decision, String question) {
        ObjectNode input = objectMapper.createObjectNode();
        input.put("month", Objects.toString(context.uiState() == null ? null : context.uiState().get("month"), ""));
        JsonNode slots = decision.slots();
        if (slots != null && slots.isObject()) {
            for (String field : List.of("departmentId", "positionId", "sourceId", "targetId", "leftRoleId", "rightRoleId", "processId", "instanceId", "fileId")) {
                if (slots.path(field).canConvertToLong() && slots.path(field).asLong() > 0) input.put(field, slots.path(field).asLong());
            }
            if (slots.path("hours").canConvertToInt()) input.put("hours", Math.max(24, Math.min(168, slots.path("hours").asInt())));
            String key = slots.path("key").asText("").trim();
            if (key.matches("[A-Za-z][A-Za-z0-9_.-]{1,63}")) input.put("key", key);
            for (String field : List.of("departmentName", "sourceName", "targetName", "processNo")) {
                String value = slots.path(field).asText("").trim();
                if (!value.isBlank() && value.length() <= 80) input.put(field, value);
            }
        }
        if (slots != null && slots.path("employeeId").canConvertToLong() && slots.path("employeeId").asLong() > 0) {
            input.put("employeeId", slots.path("employeeId").asLong());
        } else if (context.entity() != null && "EMPLOYEE".equalsIgnoreCase(Objects.toString(context.entity().get("type"), ""))) {
            try {
                long employeeId = Long.parseLong(Objects.toString(context.entity().get("id"), ""));
                if (employeeId > 0) input.put("employeeId", employeeId);
            } catch (NumberFormatException ignored) { }
        }
        String keyword = slots == null ? "" : slots.path("keyword").asText("").trim();
        if (keyword.isBlank() && decision.type() == AiIntentType.EMPLOYEE_SEARCH) keyword = question.trim();
        if (!keyword.isBlank()) input.put("keyword", keyword.length() > 64 ? keyword.substring(0, 64) : keyword);
        return input;
    }

    private boolean isDraftIntent(AiIntentType type) {
        return Set.of(AiIntentType.PROFILE_EDIT_DRAFT, AiIntentType.LEAVE_DRAFT, AiIntentType.OVERTIME_DRAFT, AiIntentType.REPAIR_DRAFT).contains(type);
    }

    private String draftAction(AiIntentType type) {
        return switch (type) { case PROFILE_EDIT_DRAFT -> "PROFILE_EDIT"; case LEAVE_DRAFT -> "LEAVE_DRAFT"; case OVERTIME_DRAFT -> "OVERTIME_DRAFT"; case REPAIR_DRAFT -> "REPAIR_DRAFT"; default -> throw new IllegalArgumentException(); };
    }

    private String draftModule(AiIntentType type) { return type == AiIntentType.PROFILE_EDIT_DRAFT ? "profile" : "attendance"; }

    private String draftPayload(AiIntentDecision decision, String question) {
        var payload = objectMapper.createObjectNode();
        if (decision.slots() != null && decision.slots().isObject()) payload.setAll((com.fasterxml.jackson.databind.node.ObjectNode) decision.slots());
        if (decision.type() == AiIntentType.PROFILE_EDIT_DRAFT) {
            java.util.regex.Matcher email = java.util.regex.Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").matcher(question);
            if (email.find()) payload.put("email", email.group());
        }
        if (decision.type() == AiIntentType.LEAVE_DRAFT && !payload.has("leaveType")) {
            Map<String, String> types = Map.of("年假", "ANNUAL", "病假", "SICK", "发烧", "SICK", "生病", "SICK", "事假", "PERSONAL", "婚假", "MARRIAGE", "产假", "MATERNITY", "丧假", "BEREAVEMENT", "调休", "COMP_TIME");
            types.forEach((label, code) -> { if (question.contains(label)) payload.put("leaveType", code); });
        }
        if (decision.type() == AiIntentType.LEAVE_DRAFT) applyLeaveDates(payload, question);
        if (decision.type() == AiIntentType.RESIGNATION_DRAFT) {
            for (String field : List.of("employeeQuery", "employeeNo", "departmentName", "positionName", "operation")) payload.remove(field);
        }
        normalizeIdentifierFields(payload);
        try { return objectMapper.writeValueAsString(payload); }
        catch (Exception exception) { throw new BusinessException(ErrorCodes.INVALID_REQUEST, "草稿字段格式非法"); }
    }

    private void normalizeIdentifierFields(ObjectNode payload) {
        List<String> fields = new ArrayList<>();
        payload.fieldNames().forEachRemaining(fields::add);
        for (String field : fields) {
            JsonNode value = payload.path(field);
            if (field.endsWith("Id") && value.isIntegralNumber()) {
                payload.put(field, value.asText());
            } else if (field.endsWith("Ids") && value.isArray()) {
                var normalized = objectMapper.createArrayNode();
                value.forEach(item -> {
                    if (item.isIntegralNumber()) normalized.add(item.asText());
                    else normalized.add(item);
                });
                payload.set(field, normalized);
            }
        }
    }

    private String toolFor(AiIntentType type) {
        return switch (type) { case TODO_SUMMARY, APPROVAL_TODOS, MY_APPLICATIONS -> "self.todos"; case PROFILE_SUMMARY -> "profile.overview"; case ATTENDANCE_SUMMARY -> "attendance.mySummary"; case LEAVE_BALANCE -> "attendance.leaveBalance"; case PAYSLIP_LIST -> "salary.myPayslipStatus"; case EMPLOYEE_SEARCH -> "employee.search"; case EMPLOYEE_SUMMARY -> "employee.summary"; case EMPLOYEE_COMPLETENESS -> "employee.completeness"; case EMPLOYEE_CHANGE_SUMMARY -> "employee.changeSummary"; default -> null; };
    }

    private String navigationRoute(String route) { return route == null || route.isBlank() ? "/dashboard" : route; }

    private void emitDelta(ActiveStream active, LlmGateway.Delta delta) {
        if (active.finalized.get()) return;
        if (runtime.isCancelled(active.message.getId())) { finishCancelled(active); return; }
        if (active.firstByte.compareAndSet(false, true)) {
            metrics.firstByte(moduleOf(active.context.route()), System.nanoTime() - active.startedNanos);
        }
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
        finishWithStatus(active, "SUCCESS");
    }

    private void finishWithStatus(ActiveStream active, String status) {
        if (!active.finalized.compareAndSet(false, true)) return;
        try {
            synchronized (active.content) {
                active.message.setContentSummary(active.content.toString());
            }
            active.message.setStatus(status);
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
            String errorCode = failureCode(error);
            active.message.setErrorCode(errorCode);
            sendTerminalEvent(active, "error", errorCode);
        } catch (Exception exception) {
            completeWithError(active, error == null ? exception : error);
        } finally {
            activeStreams.remove(active.message.getId(), active);
            runtime.releaseSessionRun(active.message.getSessionId(), active.lockToken);
        }
    }

    private String failureCode(Throwable error) {
        if (!(error instanceof BusinessException business)) return "AI_GATEWAY_ERROR";
        return switch (business.getCode()) {
            case ErrorCodes.FORBIDDEN -> "AI_FORBIDDEN";
            case ErrorCodes.CONFLICT -> "AI_CONFLICT";
            case ErrorCodes.INVALID_REQUEST -> "AI_INVALID_REQUEST";
            default -> "AI_REQUEST_ERROR";
        };
    }

    @Override
    public void cancel(Long messageId) {
        AiMessage message = message(messageId);
        if (!"STREAMING".equals(message.getStatus())) return;
        runtime.markCancelled(messageId);
        metrics.cancel(moduleOf(message.getContextSnapshot()));
        ActiveStream active = activeStreams.get(messageId);
        if (active != null) {
            finishCancelled(active);
            return;
        }
        messages.finalizeMessage(messageId, message.getContentSummary(), "CANCELLED",
                Objects.requireNonNullElse(message.getLastSequence(), 0) + 1, message.getWarnings(), null);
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
        int updated = messages.finalizeMessage(active.message.getId(), active.message.getContentSummary(), active.message.getStatus(),
                active.message.getLastSequence(), active.message.getWarnings(), errorCode);
        if (updated != 1) {
            // A concurrent cancellation or timeout already won the conditional update. Always
            // close this subscriber with the persisted terminal state instead of stranding the UI.
            AiMessage stored = messages.selectById(active.message.getId());
            if (stored != null && !Set.of("PENDING", "STREAMING").contains(stored.getStatus())) {
                SseEmitter emitter = active.emitter;
                if (emitter != null) {
                    sendEvent(emitter, "message.end", terminalEvent(stored));
                    emitter.complete();
                }
                return;
            }
            active.message.setStatus("FAILED");
            active.message.setErrorCode("AI_CONFLICT");
            publish(active, "error", new AiStreamEvent(active.message.getId(), active.message.getParentMessageId(),
                    active.message.getSessionId(), active.message.getRequestId(), active.message.getLastSequence(), "FAILED",
                    null, null, "AI_CONFLICT", null, null, active.message.getWarnings()));
            if (active.emitter != null) active.emitter.complete();
            return;
        }
        publish(active, eventName, new AiStreamEvent(active.message.getId(),
                active.message.getParentMessageId(), active.message.getSessionId(), active.message.getRequestId(),
                active.message.getLastSequence(), active.message.getStatus(), null, null, errorCode,
                null, null, active.message.getWarnings()));
        long elapsed = System.nanoTime() - active.startedNanos;
        try {
            metrics.completed(moduleOf(active.context.route()), active.message.getStatus(), elapsed);
            callLogs.record(active.message, active.context.route(), firstTool(active.message.getToolCalls()),
                    active.message.getStatus(), errorCode, "ALLOWED", TimeUnit.NANOSECONDS.toMillis(elapsed));
        } catch (RuntimeException observabilityFailure) {
            log.warn("AI observability write failed, requestId={}", active.message.getRequestId(), observabilityFailure);
        }
        SseEmitter emitter = active.emitter;
        if (emitter != null) emitter.complete();
    }

    private void sendEvent(SseEmitter emitter, String name, AiStreamEvent event) throws Exception {
        emitter.send(SseEmitter.event().name(name).id(event.requestId() + ":" + event.sequence()).data(event));
    }

    private void publish(ActiveStream active, String name, AiStreamEvent event) throws Exception {
        synchronized (active.emitterLock) {
            try { runtime.cacheEvent(active.message.getId(), name, event); }
            catch (RuntimeException exception) { log.warn("AI stream cache unavailable, messageId={}", active.message.getId()); }
            SseEmitter emitter = active.emitter;
            if (emitter != null) sendEvent(emitter, name, event);
        }
    }

    private void bindEmitter(ActiveStream active, SseEmitter emitter) {
        synchronized (active.emitterLock) {
            bindEmitterLocked(active, emitter);
        }
    }

    private void bindEmitterLocked(ActiveStream active, SseEmitter emitter) {
        SseEmitter previous = active.emitter;
        active.emitter = emitter;
        runtime.markStreamAttached(active.message.getId(), active.message.getRequestId());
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
        runtime.clearStreamAttached(active.message.getId());
        CompletableFuture.delayedExecutor(settings.recoveryWindow().toSeconds(), TimeUnit.SECONDS).execute(() -> {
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

    private String contextSnapshot(PageContext context) {
        try { return objectMapper.writeValueAsString(context); }
        catch (Exception exception) { throw new BusinessException(ErrorCodes.INVALID_REQUEST, "页面上下文格式非法"); }
    }

    private static final class ActiveStream {
        private volatile SseEmitter emitter;
        private final Object emitterLock = new Object();
        private final AiMessage message;
        private final String lockToken;
        private final StringBuilder content = new StringBuilder();
        private final AtomicBoolean finalized = new AtomicBoolean(false);
        private final AtomicLong connectionGeneration = new AtomicLong();
        private final AtomicBoolean firstByte = new AtomicBoolean(false);
        private final long startedNanos = System.nanoTime();
        private final PageContext context;

        private ActiveStream(SseEmitter emitter, AiMessage message, String lockToken, PageContext context) {
            this.emitter = emitter;
            this.message = message;
            this.lockToken = lockToken;
            this.context = context;
        }
    }

    @Override
    public AiActionDraft createDraft(Long sessionId, Long messageId, String action, String module, String risk, String payload) {
        ownSession(sessionId);
        AiMessage source = message(messageId);
        if (!Objects.equals(source.getSessionId(), sessionId)) throw new BusinessException(ErrorCodes.NOT_FOUND, "消息不属于该会话");
        if (!Set.of("LOW", "MEDIUM").contains(risk)) throw new BusinessException(ErrorCodes.FORBIDDEN, "仅允许创建低风险或中风险草稿");
        String expectedModule = draftModuleForAction(action);
        if (!Objects.equals(expectedModule, module)) throw new BusinessException(ErrorCodes.INVALID_REQUEST, "草稿动作与目标模块不匹配");
        requireDraftPermission(action);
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
    public PageResult<AiActionDraft> drafts(long page, long size, String status) {
        Page<AiActionDraft> result = drafts.selectPage(new Page<>(page, size), new LambdaQueryWrapper<AiActionDraft>()
                .eq(AiActionDraft::getUserId, users.currentUser().userId())
                .eq(AiActionDraft::getIsDeleted, 0)
                .eq(status != null && !status.isBlank(), AiActionDraft::getStatus, status)
                .orderByDesc(AiActionDraft::getId));
        return new PageResult<>(result.getTotal(), page, size, result.getRecords());
    }

    @Override
    public AiActionDraft draft(Long id) {
        AiActionDraft draft = drafts.selectById(id);
        if (draft == null || !Objects.equals(draft.getUserId(), users.currentUser().userId())
                || Integer.valueOf(1).equals(draft.getIsDeleted())) {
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
        requireDraftPermission(draft.getActionType());
        String prefillToken = UUID.randomUUID().toString();
        draft.setPrefillTokenHash(hash(prefillToken));
        draft.setStatus("ADOPTED");
        if (drafts.updateById(draft) != 1) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿已更新");
        }
        runtime.rememberPrefill(draft.getPrefillTokenHash(), draft.getId());
        audit.record(new AuditEvent(users.currentUser().userId(), "ai", "ADOPT_DRAFT", "AI_DRAFT", id, null, null, null, "SUCCESS", null));
        metrics.draftAdopted(draft.getTargetModule());
        return Map.of("redirectRoute", draftRoute(draft.getActionType()), "prefillToken", prefillToken,
                "expiresAt", draft.getExpireTime().toString());
    }

    @Override
    public Map<String, Object> consumePrefill(String token) {
        if (token == null || token.isBlank()) throw new BusinessException(ErrorCodes.INVALID_REQUEST, "预填令牌不能为空");
        String tokenHash = hash(token);
        Long cachedDraftId = runtime.consumePrefill(tokenHash);
        if (cachedDraftId == null) throw new BusinessException(ErrorCodes.CONFLICT, "预填令牌无效、已使用或已过期");
        AiActionDraft draft = drafts.selectOne(new LambdaQueryWrapper<AiActionDraft>()
                .eq(AiActionDraft::getId, cachedDraftId).eq(AiActionDraft::getUserId, users.currentUser().userId()).eq(AiActionDraft::getPrefillTokenHash, tokenHash)
                .eq(AiActionDraft::getStatus, "ADOPTED").eq(AiActionDraft::getIsDeleted, 0));
        if (draft == null || draft.getExpireTime().isBefore(LocalDateTime.now())) throw new BusinessException(ErrorCodes.CONFLICT, "预填令牌无效或已过期");
        requireDraftPermission(draft.getActionType());
        int updated = drafts.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AiActionDraft>()
                .eq(AiActionDraft::getId, draft.getId()).eq(AiActionDraft::getUserId, users.currentUser().userId())
                .eq(AiActionDraft::getStatus, "ADOPTED").eq(AiActionDraft::getPrefillTokenHash, tokenHash)
                .set(AiActionDraft::getPrefillTokenHash, null));
        if (updated != 1) throw new BusinessException(ErrorCodes.CONFLICT, "预填令牌已使用");
        try {
            JsonNode storedPayload = JSON.readTree(draft.getBusinessPayload());
            ObjectNode payload = storedPayload instanceof ObjectNode object ? object.deepCopy() : JSON.createObjectNode();
            normalizeIdentifierFields(payload);
            return Map.of("draftId", draft.getId(), "actionType", draft.getActionType(), "targetModule", draft.getTargetModule(),
                    "redirectRoute", draftRoute(draft.getActionType()), "payload", payload, "expiresAt", draft.getExpireTime().toString());
        } catch (Exception exception) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿内容不可用");
        }
    }

    @Override
    public void cancelDraft(Long id, Integer version) {
        AiActionDraft draft = draft(id);
        if (!isPendingDraft(draft) || !Objects.equals(version, draft.getVersion())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿不可取消");
        }
        draft.setStatus("CANCELLED");
        if (drafts.updateById(draft) != 1) {
            throw new BusinessException(ErrorCodes.CONFLICT, "草稿已更新");
        }
    }

    @Override
    public void feedback(Long messageId, String type, String reason, String comment) {
        AiMessage target = message(messageId);
        if (!"ASSISTANT".equals(target.getRole())) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "仅助手消息可反馈");
        }
        if (!Set.of("SUCCESS", "PARTIAL_SUCCESS", "FAILED", "BLOCKED", "CANCELLED").contains(target.getStatus())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "生成结束后才能反馈");
        }
        if (!Set.of("HELPFUL", "NOT_HELPFUL", "REPORTED").contains(type)) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "非法反馈类型");
        }
        if ("REPORTED".equals(type) && (reason == null || !Set.of("WRONG_DATA", "UNSAFE", "IRRELEVANT", "OTHER").contains(reason))) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "报告原因无效");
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
        String safeComment = comment == null ? null : comment.replaceAll("(?i)(password|token|authorization|idcard|bankcard|salary)[^,;}]*", "[REDACTED]");
        feedback.setCommentSummary(safeComment == null ? null : safeComment.substring(0, Math.min(safeComment.length(), 500)));
        if (existing) feedbacks.updateById(feedback); else feedbacks.insert(feedback);
    }

    @Override
    public Map<String, Object> todos() {
        return todoFacade.currentUserTodos();
    }

    @Override
    public Map<String, Object> pageSuggestions(PageContext context) {
        String route = Objects.toString(context.route(), "/dashboard");
        List<Map<String, Object>> suggestions = new java.util.ArrayList<>();
        if (route.startsWith("/dashboard")) suggestions.add(Map.of("type", "ASK", "text", "总结我今天需要处理的事项", "route", "/dashboard", "requiredPermission", "ai:assistant:todo:view"));
        else if (route.startsWith("/profile/attendance")) suggestions.add(Map.of("type", "ASK", "text", "总结我的考勤和假期余额", "route", "/profile/attendance", "requiredPermission", "profile:attendance:view"));
        else if (route.startsWith("/attendance")) suggestions.add(Map.of("type", "ASK", "text", "总结我本月考勤、异常和请假情况", "route", route, "requiredPermission", "ai:assistant:use"));
        else if (route.startsWith("/profile/applications")) addApplicationDraftSuggestions(suggestions);
        else if (route.startsWith("/profile")) suggestions.add(Map.of("type", "ASK", "text", "帮我查看和整理个人资料", "route", "/profile/info", "requiredPermission", "profile:me:view"));
        else if (route.startsWith("/approvals")) suggestions.add(Map.of("type", "ASK", "text", "查看我的审批待办和申请进度", "route", "/approvals?tab=mine", "requiredPermission", "process:instance:view"));
        else if (route.startsWith("/me/attendance")) addApplicationDraftSuggestions(suggestions);
        if (suggestions.isEmpty()) suggestions.add(Map.of("type", "ASK", "text", "需要我帮你理解当前页面吗？", "route", route, "requiredPermission", "ai:assistant:use"));
        return Map.of("route", route, "contextVersion", Objects.requireNonNullElse(context.contextVersion(), 0), "suggestions", suggestions.stream().limit(5).toList());
    }

    private long emitterTimeoutMillis() {
        // One generation can include a planning completion and a content stream. SseEmitter's
        // timeout is absolute, so it must cover both rather than only the replay window.
        return Math.min(TimeUnit.MINUTES.toMillis(5), settings.modelTimeout().multipliedBy(2)
                .plus(settings.recoveryWindow()).plusSeconds(5).toMillis());
    }

    private SecurityContext captureSecurityContext() {
        SecurityContext copied = SecurityContextHolder.createEmptyContext();
        copied.setAuthentication(SecurityContextHolder.getContext().getAuthentication());
        return copied;
    }

    private void runStreamWithSecurityContext(ActiveStream active, String question, SecurityContext securityContext) {
        try {
            SecurityContextHolder.setContext(securityContext);
            runStream(active, question);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void addApplicationDraftSuggestions(List<Map<String, Object>> suggestions) {
        if (users.currentUser().hasAuthority("att:leave:apply")) suggestions.add(Map.of("type", "DRAFT", "text", "帮我准备请假申请", "route", "/me/attendance/leaves/new", "requiredPermission", "att:leave:apply"));
        if (users.currentUser().hasAuthority("att:overtime:apply")) suggestions.add(Map.of("type", "DRAFT", "text", "帮我准备加班申请", "route", "/me/attendance/overtimes/new", "requiredPermission", "att:overtime:apply"));
        if (users.currentUser().hasAuthority("att:repair:apply")) suggestions.add(Map.of("type", "DRAFT", "text", "帮我准备补卡申请", "route", "/me/attendance/repairs/new", "requiredPermission", "att:repair:apply"));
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

    private String draftRoute(String action) {
        return switch (action) {
            case "LEAVE_DRAFT" -> "/me/attendance/leaves/new";
            case "OVERTIME_DRAFT" -> "/me/attendance/overtimes/new";
            case "REPAIR_DRAFT" -> "/me/attendance/repairs/new";
            case "PROFILE_EDIT" -> "/profile";
            case "RESIGNATION_DRAFT" -> "/hr/flows/resignation/new";
            default -> throw new BusinessException(ErrorCodes.INVALID_REQUEST, "不支持的草稿动作");
        };
    }

    private String draftModuleForAction(String action) {
        return switch (Objects.toString(action, "")) {
            case "LEAVE_DRAFT", "OVERTIME_DRAFT", "REPAIR_DRAFT" -> "attendance";
            case "PROFILE_EDIT" -> "profile";
            case "RESIGNATION_DRAFT" -> "transfer";
            default -> throw new BusinessException(ErrorCodes.INVALID_REQUEST, "不支持的草稿动作");
        };
    }

    private void requireDraftPermission(String action) {
        String permission = switch (action) {
            case "LEAVE_DRAFT" -> "att:leave:apply";
            case "OVERTIME_DRAFT" -> "att:overtime:apply";
            case "REPAIR_DRAFT" -> "att:repair:apply";
            case "PROFILE_EDIT" -> "profile:me:update";
            case "RESIGNATION_DRAFT" -> "emp-flow:resignation:create";
            default -> "ai:assistant:draft:create";
        };
        if (!users.currentUser().hasAuthority(permission)) throw new BusinessException(ErrorCodes.FORBIDDEN, "当前账号无草稿目标权限");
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

    private String moduleOf(String routeOrSnapshot) {
        String value = Objects.toString(routeOrSnapshot, "");
        int routeIndex = value.indexOf("\"route\":\"");
        if (routeIndex >= 0) value = value.substring(routeIndex + 9);
        if (value.startsWith("/")) value = value.substring(1);
        int end = value.indexOf('/');
        if (end < 0) end = value.indexOf('"');
        return end > 0 ? value.substring(0, end) : (value.isBlank() ? "dashboard" : value);
    }

    private String firstTool(String toolCalls) {
        if (toolCalls == null || toolCalls.isBlank()) return null;
        try { return JSON.readTree(toolCalls).path(0).asText(null); }
        catch (Exception ignored) { return null; }
    }
}
