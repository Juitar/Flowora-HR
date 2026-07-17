package com.flowora.hr.modules.ai;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.entity.AiActionDraft;
import com.flowora.hr.modules.ai.entity.AiMessage;
import com.flowora.hr.modules.ai.entity.AiSession;
import com.flowora.hr.modules.ai.entity.AiFeedback;
import com.flowora.hr.modules.ai.mapper.AiActionDraftMapper;
import com.flowora.hr.modules.ai.mapper.AiFeedbackMapper;
import com.flowora.hr.modules.ai.mapper.AiMessageMapper;
import com.flowora.hr.modules.ai.mapper.AiSessionMapper;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.FloraSystemPrompt;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.ai.service.AiRuntimeStore;
import com.flowora.hr.modules.ai.service.impl.AiAssistantServiceImpl;
import com.flowora.hr.modules.system.service.AuditService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AiAssistantServiceImplTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final AiSessionMapper sessions = mock(AiSessionMapper.class);
    private final AiMessageMapper messages = mock(AiMessageMapper.class);
    private final AiActionDraftMapper drafts = mock(AiActionDraftMapper.class);
    private final AiFeedbackMapper feedbacks = mock(AiFeedbackMapper.class);
    private final LlmGateway gateway = mock(LlmGateway.class);
    private final AuditService audit = mock(AuditService.class);
    private final AiTodoFacade todoFacade = mock(AiTodoFacade.class);
    private final AiRuntimeStore runtime = mock(AiRuntimeStore.class);
    private AiAssistantServiceImpl service;

    @BeforeEach
    void setUp() {
        reset(users, sessions, messages, drafts, feedbacks, gateway, audit, todoFacade, runtime);
        if (TableInfoHelper.getTableInfo(AiSession.class) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AiSession.class);
        }
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of()));
        when(runtime.acquireSessionCreation(anyLong(), anyString(), anyString())).thenReturn(true);
        when(runtime.acquireSessionRun(anyLong(), anyString())).thenReturn(true);
        when(runtime.eventsAfter(anyLong(), anyInt())).thenReturn(java.util.List.of());
        service = new AiAssistantServiceImpl(users, sessions, messages, drafts, feedbacks, gateway, audit, todoFacade, runtime);
    }

    @Test
    void rejectsSessionOwnedByAnotherUser() {
        AiSession foreign = session(1L, 20L);
        when(sessions.selectById(1L)).thenReturn(foreign);

        assertThrows(BusinessException.class, () -> service.messages(1L));
    }

    @Test
    void createsANewDefaultTitledSessionWhenTheClientOmitsTheTitle() {
        AiSession result = service.createSession("request-1", null, "/dashboard");

        assertEquals("新会话", result.getTitle());
        verify(sessions).insert(result);
        verify(sessions, never()).selectOne(any());
    }

    @Test
    void reusesSessionForTheSameCreationRequest() {
        AiSession existing = session(9L, 10L);
        when(runtime.findCreatedSession(10L, "request-same")).thenReturn(9L);
        when(sessions.selectById(9L)).thenReturn(existing);

        assertSame(existing, service.createSession("request-same", "ignored", "/dashboard"));
        verify(sessions, never()).insert(any(AiSession.class));
    }

    @Test
    void rejectsASecondGenerationInTheSameSession() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectOne(any())).thenReturn(null);
        when(runtime.acquireSessionRun(eq(1L), anyString())).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> service.stream(1L, "request-lock", "client-lock", "继续生成", "/dashboard"));
        verify(messages, never()).insert(any(AiMessage.class));
    }

    @Test
    void updatesExistingFeedbackForTheSameUserAndMessage() {
        AiMessage assistant = message(12L, 1L, 10L);
        assistant.setRole("ASSISTANT");
        AiFeedback existing = new AiFeedback();
        existing.setId(20L);
        when(messages.selectById(12L)).thenReturn(assistant);
        when(feedbacks.selectOne(any())).thenReturn(existing);

        service.feedback(12L, "HELPFUL", null, "有帮助");

        assertEquals("HELPFUL", existing.getFeedbackType());
        verify(feedbacks).updateById(existing);
        verify(feedbacks, never()).insert(any(AiFeedback.class));
    }

    @Test
    void rejectsCancellationOfAnotherUsersMessage() {
        AiMessage foreign = message(8L, 1L, 20L);
        when(messages.selectById(8L)).thenReturn(foreign);

        assertThrows(BusinessException.class, () -> service.cancel(8L));
    }

    @Test
    void acceptsCancellationForCurrentUsersMessage() {
        when(messages.selectById(8L)).thenReturn(message(8L, 1L, 10L));

        assertDoesNotThrow(() -> service.cancel(8L));
    }

    @Test
    void cancellationFinalizesAnActiveStreamExactlyOnce() {
        AiSession active = session(1L, 10L);
        AtomicReference<AiMessage> assistant = new AtomicReference<>();
        when(sessions.selectById(1L)).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            if ("ASSISTANT".equals(value.getRole())) assistant.set(value);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(messages.selectById(12L)).thenAnswer(invocation -> assistant.get());
        doAnswer(invocation -> null).when(gateway).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.stream(1L, "request-cancel", "client-cancel", "请总结待办", "/dashboard");
        verify(gateway, timeout(TimeUnit.SECONDS.toMillis(1))).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.cancel(12L);
        service.cancel(12L);

        verify(messages, times(1)).updateById((AiMessage) argThat((AiMessage message) ->
                "CANCELLED".equals(message.getStatus()) && Integer.valueOf(1).equals(message.getLastSequence())));
    }

    @Test
    void permitsOnlyLowAndMediumRiskDrafts() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectById(2L)).thenReturn(message(2L, 1L, 10L));

        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "CREATE_LEAVE", "approval", "HIGH", "{}"));
        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "CREATE_LEAVE", "approval", "CRITICAL", "{}"));
        verify(drafts, never()).insert(any(AiActionDraft.class));
    }

    @Test
    void rejectsDraftThatReferencesAMessageFromAnotherSession() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectById(2L)).thenReturn(message(2L, 3L, 10L));

        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "CREATE_LEAVE", "approval", "LOW", "{}"));
    }

    @Test
    void rejectsExpiredDraftAdoption() {
        AiActionDraft expired = draft(5L, "ACTIVE", LocalDateTime.now().minusSeconds(1), 0);
        when(drafts.selectById(5L)).thenReturn(expired);

        assertThrows(BusinessException.class, () -> service.adoptDraft(5L, 0));
        verify(drafts, never()).updateById(any(AiActionDraft.class));
    }

    @Test
    void returnsOneTimePrefillTokenWhenAdoptingAnActiveDraft() {
        AiActionDraft active = draft(5L, "ACTIVE", LocalDateTime.now().plusMinutes(10), 0);
        when(drafts.selectById(5L)).thenReturn(active);

        Map<String, Object> response = service.adoptDraft(5L, 0);

        assertEquals("/approvals", response.get("redirectRoute"));
        assertTrue(((String) response.get("prefillToken")).length() > 20);
        assertEquals("ADOPTED", active.getStatus());
        assertNotNull(active.getPrefillTokenHash());
        assertEquals(1, active.getVersion());
        verify(drafts).updateById(active);
        verify(audit).record(any());
    }

    @Test
    void persistsSuccessfulAssistantMessageWhenTheStreamEnds() {
        AiSession active = session(1L, 10L);
        when(sessions.selectById(1L)).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked") java.util.function.Consumer<LlmGateway.Delta> onDelta = invocation.getArgument(3);
            Runnable onComplete = invocation.getArgument(5);
            onDelta.accept(new LlmGateway.Delta("已处理", LlmGateway.Delta.Type.ANSWER)); onComplete.run();
            return null;
        }).when(gateway).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.stream(1L, "request-1", "client-1", "请总结待办", "/dashboard");

        verify(gateway, timeout(TimeUnit.SECONDS.toMillis(1))).streamWithSystemEvents(any(),
                eq(FloraSystemPrompt.CONTENT), eq("请总结待办"), any(), any(), any());
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).updateById((AiMessage) argThat((AiMessage message) ->
                "SUCCESS".equals(message.getStatus()) && "已处理".equals(message.getContentSummary())));
    }

    @Test
    void waitsForAnAsynchronousGatewayCompletionBeforeFinalizingTheMessage() {
        AiSession active = session(1L, 10L);
        when(sessions.selectById(1L)).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        AtomicReference<Consumer<LlmGateway.Delta>> onDelta = new AtomicReference<>();
        AtomicReference<Runnable> onComplete = new AtomicReference<>();
        doAnswer(invocation -> {
            onDelta.set(invocation.getArgument(3));
            onComplete.set(invocation.getArgument(5));
            return null;
        }).when(gateway).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.stream(1L, "request-1", "client-async", "请总结待办", "/dashboard");

        verify(gateway, timeout(TimeUnit.SECONDS.toMillis(1))).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
        verify(messages, never()).updateById((AiMessage) argThat((AiMessage message) ->
                Set.of("SUCCESS", "PARTIAL_SUCCESS", "FAILED", "CANCELLED").contains(message.getStatus())
                        && message.getContentSummary() != null));
        onDelta.get().accept(new LlmGateway.Delta("异步内容", LlmGateway.Delta.Type.ANSWER));
        verify(messages, never()).updateById((AiMessage) argThat((AiMessage message) ->
                Set.of("SUCCESS", "PARTIAL_SUCCESS", "FAILED", "CANCELLED").contains(message.getStatus())
                        && message.getContentSummary() != null));
        onComplete.get().run();
        verify(messages).updateById((AiMessage) argThat((AiMessage message) ->
                "SUCCESS".equals(message.getStatus()) && "异步内容".equals(message.getContentSummary())));
    }

    @Test
    void marksTheMessageFailedWhenTheAsynchronousGatewayFails() {
        AiSession active = session(1L, 10L);
        when(sessions.selectById(1L)).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        AtomicReference<Consumer<Throwable>> onError = new AtomicReference<>();
        doAnswer(invocation -> {
            onError.set(invocation.getArgument(4));
            return null;
        }).when(gateway).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.stream(1L, "request-1", "client-error", "请总结待办", "/dashboard");

        verify(gateway, timeout(TimeUnit.SECONDS.toMillis(1))).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
        onError.get().accept(new IllegalStateException("模型超时"));
        verify(messages).updateById((AiMessage) argThat((AiMessage message) ->
                "FAILED".equals(message.getStatus()) && "AI_GATEWAY_ERROR".equals(message.getErrorCode())));
    }

    private AiSession session(Long id, Long userId) {
        AiSession value = new AiSession();
        value.setId(id); value.setUserId(userId); value.setStatus("ACTIVE"); value.setVersion(0); value.setIsDeleted(0);
        return value;
    }

    private AiMessage message(Long id, Long sessionId, Long userId) {
        AiMessage value = new AiMessage();
        value.setId(id); value.setSessionId(sessionId); value.setUserId(userId); value.setRole("USER"); value.setStatus("SUCCESS"); value.setIsDeleted(0);
        return value;
    }

    private AiActionDraft draft(Long id, String status, LocalDateTime expireTime, Integer version) {
        AiActionDraft value = new AiActionDraft();
        value.setId(id); value.setUserId(10L); value.setStatus(status); value.setExpireTime(expireTime); value.setVersion(version); value.setTargetModule("approval");
        return value;
    }
}
