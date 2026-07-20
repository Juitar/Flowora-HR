package com.flowora.hr.modules.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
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
import com.flowora.hr.modules.ai.service.AiStreamEvent;
import com.flowora.hr.modules.ai.service.AiIntentClassifier;
import com.flowora.hr.modules.ai.service.AiIntentDecision;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.tool.BusinessTool;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import com.flowora.hr.modules.ai.service.impl.AiAssistantServiceImpl;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.system.service.AuditService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
    private final AiIntentClassifier intents = mock(AiIntentClassifier.class);
    private final ToolRegistry tools = mock(ToolRegistry.class);
    private final com.flowora.hr.modules.ai.service.AiRuntimeSettings settings = mock(com.flowora.hr.modules.ai.service.AiRuntimeSettings.class);
    private final com.flowora.hr.modules.ai.service.AiCallLogService callLogs = mock(com.flowora.hr.modules.ai.service.AiCallLogService.class);
    private final com.flowora.hr.modules.ai.service.AiMetrics metrics = mock(com.flowora.hr.modules.ai.service.AiMetrics.class);
    private AiAssistantServiceImpl service;

    @BeforeEach
    void setUp() {
        reset(users, sessions, messages, drafts, feedbacks, gateway, audit, todoFacade, runtime, intents, tools, settings, callLogs, metrics);
        if (TableInfoHelper.getTableInfo(AiSession.class) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AiSession.class);
        }
        if (TableInfoHelper.getTableInfo(AiActionDraft.class) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AiActionDraft.class);
        }
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10",
                Set.of("profile:me:update", "att:leave:apply", "att:overtime:apply", "att:repair:apply")));
        when(runtime.acquireSessionCreation(anyLong(), anyString(), anyString())).thenReturn(true);
        when(runtime.acquireSessionRun(anyLong(), anyString())).thenReturn(true);
        when(runtime.eventsAfter(anyLong(), anyInt())).thenReturn(java.util.List.of());
        when(runtime.consumePrefill(anyString())).thenReturn(8L);
        when(settings.enabled()).thenReturn(true);
        when(settings.recoveryWindow()).thenReturn(java.time.Duration.ofSeconds(30));
        when(settings.maxToolRounds()).thenReturn(2);
        when(settings.maxToolCalls()).thenReturn(3);
        when(settings.toolCallTimeout()).thenReturn(java.time.Duration.ofSeconds(3));
        when(settings.totalToolTimeout()).thenReturn(java.time.Duration.ofSeconds(6));
        when(messages.finalizeMessage(anyLong(), any(), anyString(), anyInt(), any(), any())).thenReturn(1);
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.GENERAL_QA, 1D, null, false));
        service = new AiAssistantServiceImpl(users, sessions, messages, drafts, feedbacks, gateway, audit, todoFacade, runtime, intents, tools, new com.fasterxml.jackson.databind.ObjectMapper(), settings, callLogs, metrics);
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

        verify(messages, times(1)).finalizeMessage(eq(12L), anyString(), eq("CANCELLED"), eq(2), any(), any());
    }

    @Test
    void permitsOnlyLowAndMediumRiskDrafts() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectById(2L)).thenReturn(message(2L, 1L, 10L));

        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "LEAVE_DRAFT", "attendance", "HIGH", "{}"));
        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "LEAVE_DRAFT", "attendance", "CRITICAL", "{}"));
        verify(drafts, never()).insert(any(AiActionDraft.class));
    }

    @Test
    void rejectsDraftThatReferencesAMessageFromAnotherSession() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectById(2L)).thenReturn(message(2L, 3L, 10L));

        assertThrows(BusinessException.class,
                () -> service.createDraft(1L, 2L, "LEAVE_DRAFT", "attendance", "LOW", "{}"));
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
        when(drafts.updateById(active)).thenReturn(1);
        active.setActionType("LEAVE_DRAFT");
        active.setTargetModule("attendance");

        Map<String, Object> response = service.adoptDraft(5L, 0);

        assertEquals("/me/attendance/leaves/new", response.get("redirectRoute"));
        assertTrue(((String) response.get("prefillToken")).length() > 20);
        assertEquals("ADOPTED", active.getStatus());
        assertNotNull(active.getPrefillTokenHash());
        assertEquals(0, active.getVersion(), "乐观锁版本由 MyBatis-Plus 在持久化时递增，服务层不能预先修改它");
        verify(drafts).updateById(active);
        verify(audit).record(any());
    }

    @Test
    void createsResignationDraftOnlyAfterAnAuthorizedSingleEmployeeMatch() throws Exception {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "hr-10",
                Set.of("emp:detail:view", "emp-flow:resignation:create")));
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectOne(any())).thenReturn(null);
        AtomicReference<AiMessage> assistant = new AtomicReference<>();
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            if ("ASSISTANT".equals(value.getRole())) assistant.set(value);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(messages.selectById(12L)).thenAnswer(invocation -> assistant.get());
        doAnswer(invocation -> {
            AiActionDraft value = invocation.getArgument(0);
            value.setId(33L);
            return 1;
        }).when(drafts).insert(org.mockito.ArgumentMatchers.<AiActionDraft>any());
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.RESIGNATION_DRAFT, 0.95D,
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"operation\":\"CREATE\",\"employeeQuery\":\"陆川\"}"), true));
        when(tools.execute(any(), anyString(), eq("employee.search"), any(), any())).thenReturn(new BusinessTool.ToolResult("SUCCESS",
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"count\":1,\"candidates\":[{\"employeeId\":88,\"name\":\"陆川\"}]}"), "employee:88", null));

        service.stream(1L, "request-resign", "client-resign", "给他起草离职申请", "/dashboard");

        verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).insert(org.mockito.ArgumentMatchers.<AiActionDraft>argThat(draft ->
                "RESIGNATION_DRAFT".equals(draft.getActionType())
                        && "transfer".equals(draft.getTargetModule())
                        && draft.getBusinessPayload().contains("\"employeeId\":\"88\"")));
        verify(tools, timeout(TimeUnit.SECONDS.toMillis(1))).execute(any(), anyString(), eq("employee.search"),
                argThat(input -> input.path("keyword").asText().equals("陆川")), any());
        verify(gateway, never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
    }

    @Test
    void resolvesADuplicateEmployeeByVisibleDepartmentBeforeCreatingAResignationDraft() throws Exception {
        prepareResignationStream(new AiIntentDecision(AiIntentType.RESIGNATION_DRAFT, 0.95D,
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"operation\":\"CREATE\",\"employeeQuery\":\"林正远\",\"departmentName\":\"总公司\",\"resignType\":\"VOLUNTARY\",\"detailReason\":\"跳槽\"}"), true));
        when(tools.execute(any(), anyString(), eq("employee.search"), any(), any())).thenReturn(new BusinessTool.ToolResult("SUCCESS",
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"count\":2,\"candidates\":["
                        + "{\"employeeId\":88,\"employeeNo\":\"202601002\",\"name\":\"林正远\",\"departmentName\":\"总公司\",\"positionName\":\"CEO\"},"
                        + "{\"employeeId\":99,\"employeeNo\":\"202607003\",\"name\":\"林正远\",\"departmentName\":\"测试中心\",\"positionName\":\"工程师\"}]}"), "employee:search:林正远", null));
        when(gateway.complete(contains("-reason"), anyString(), eq("跳槽"))).thenReturn(java.util.Optional.of(
                "因个人职业发展规划调整，拟寻求新的发展机会，现申请办理主动离职。"));

        service.stream(1L, "request-resign-dept", "client-resign-dept", "总公司的，给他写个离职申请，他要跳槽了", "/dashboard");

        verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).insert(org.mockito.ArgumentMatchers.<AiActionDraft>argThat(draft ->
                draft.getBusinessPayload().contains("\"employeeId\":\"88\"")
                        && draft.getBusinessPayload().contains("\"detailReason\":\"因个人职业发展规划调整，拟寻求新的发展机会，现申请办理主动离职。\"")
                        && draft.getBusinessPayload().contains("\"resignReason\":\"VOLUNTARY\"")
                        && !draft.getBusinessPayload().contains("resignType")
                        && !draft.getBusinessPayload().contains("departmentName")));
    }

    @Test
    void resolvesADuplicateEmployeeByVisiblePositionBeforeCreatingAResignationDraft() throws Exception {
        prepareResignationStream(new AiIntentDecision(AiIntentType.RESIGNATION_DRAFT, 0.95D,
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"operation\":\"CREATE\",\"employeeQuery\":\"林正远\",\"positionName\":\"CEO\"}"), true));
        when(tools.execute(any(), anyString(), eq("employee.search"), any(), any())).thenReturn(new BusinessTool.ToolResult("SUCCESS",
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"count\":2,\"candidates\":["
                        + "{\"employeeId\":88,\"employeeNo\":\"202601002\",\"name\":\"林正远\",\"departmentName\":\"总公司\",\"positionName\":\"CEO\"},"
                        + "{\"employeeId\":99,\"employeeNo\":\"202607003\",\"name\":\"林正远\",\"departmentName\":\"测试中心\",\"positionName\":\"工程师\"}]}"), "employee:search:林正远", null));

        service.stream(1L, "request-resign-position", "client-resign-position", "给职位是 CEO 的林正远写离职申请", "/dashboard");

        verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).insert(org.mockito.ArgumentMatchers.<AiActionDraft>argThat(draft ->
                draft.getBusinessPayload().contains("\"employeeId\":\"88\"")
                        && !draft.getBusinessPayload().contains("positionName")));
    }

    @Test
    void doesNotCreateAResignationDraftWhenTheVisibleDiscriminatorMatchesNoAuthorizedCandidate() throws Exception {
        prepareResignationStream(new AiIntentDecision(AiIntentType.RESIGNATION_DRAFT, 0.95D,
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"operation\":\"CREATE\",\"employeeQuery\":\"林正远\",\"positionName\":\"CEO\"}"), true));
        when(tools.execute(any(), anyString(), eq("employee.search"), any(), any())).thenReturn(new BusinessTool.ToolResult("SUCCESS",
                new com.fasterxml.jackson.databind.ObjectMapper().readTree("{\"count\":1,\"candidates\":["
                        + "{\"employeeId\":99,\"employeeNo\":\"202607003\",\"name\":\"林正远\",\"departmentName\":\"测试中心\"}]}"), "employee:search:林正远", null));

        service.stream(1L, "request-resign-no-match", "client-resign-no-match", "给职位是 CEO 的林正远写离职申请", "/dashboard");

        verify(drafts, after(TimeUnit.SECONDS.toMillis(1)).never()).insert(any(AiActionDraft.class));
    }

    private void prepareResignationStream(AiIntentDecision decision) {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "hr-10",
                Set.of("emp:detail:view", "emp-flow:resignation:create")));
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectOne(any())).thenReturn(null);
        AtomicReference<AiMessage> assistant = new AtomicReference<>();
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            if ("ASSISTANT".equals(value.getRole())) assistant.set(value);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(messages.selectById(12L)).thenAnswer(invocation -> assistant.get());
        doAnswer(invocation -> {
            AiActionDraft value = invocation.getArgument(0);
            value.setId(33L);
            return 1;
        }).when(drafts).insert(org.mockito.ArgumentMatchers.<AiActionDraft>any());
        when(intents.classify(anyString(), anyString(), any())).thenReturn(decision);
    }

    @Test
    void rejectsDraftAdoptionWhenOptimisticLockUpdateMisses() {
        AiActionDraft active = draft(5L, "ACTIVE", LocalDateTime.now().plusMinutes(10), 0);
        active.setActionType("LEAVE_DRAFT");
        when(drafts.selectById(5L)).thenReturn(active);
        when(drafts.updateById(active)).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.adoptDraft(5L, 0));
        verify(audit, never()).record(any());
    }

    @Test
    void consumesAnAdoptedPrefillTokenOnlyWhenTheConditionalUpdateSucceeds() throws Exception {
        String token = "prefill-once";
        AiActionDraft adopted = draft(8L, "ADOPTED", LocalDateTime.now().plusMinutes(10), 1);
        adopted.setActionType("LEAVE_DRAFT");
        adopted.setTargetModule("attendance");
        adopted.setBusinessPayload("{\"leaveType\":\"ANNUAL\",\"employeeId\":499000000000000102}");
        adopted.setPrefillTokenHash(java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8))));
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of("att:leave:apply")));
        when(drafts.selectOne(any())).thenReturn(adopted);
        when(drafts.update(any(), any())).thenReturn(1);

        Map<String, Object> prefill = service.consumePrefill(token);

        assertEquals("/me/attendance/leaves/new", prefill.get("redirectRoute"));
        assertEquals("LEAVE_DRAFT", prefill.get("actionType"));
        assertEquals("499000000000000102", ((JsonNode) prefill.get("payload")).path("employeeId").asText());
        assertTrue(((JsonNode) prefill.get("payload")).path("employeeId").isTextual());
        verify(drafts).update(any(), any());
    }

    @Test
    void rejectsASecondPrefillConsumptionWhenTheConditionalUpdateMisses() throws Exception {
        String token = "prefill-used";
        AiActionDraft adopted = draft(8L, "ADOPTED", LocalDateTime.now().plusMinutes(10), 1);
        adopted.setActionType("LEAVE_DRAFT");
        adopted.setTargetModule("attendance");
        adopted.setBusinessPayload("{}");
        adopted.setPrefillTokenHash(java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8))));
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of("att:leave:apply")));
        when(drafts.selectOne(any())).thenReturn(adopted);
        when(drafts.update(any(), any())).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.consumePrefill(token));
    }

    @Test
    void createsLeaveDraftWithADirectReplyWithoutCallingTheLlm() {
        AiSession active = session(1L, 10L);
        AtomicReference<AiMessage> assistant = streamMessages(active);
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of("att:leave:apply")));
        var leaveSlots = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("operation", "CREATE");
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.LEAVE_DRAFT, 1D, leaveSlots, false));
        doAnswer(invocation -> { invocation.getArgument(0, AiActionDraft.class).setId(22L); return 1; }).when(drafts).insert(any(AiActionDraft.class));

        service.stream(1L, "request-leave", "client-leave", "我要申请一个病假，为期两天，7/17开始", "/dashboard");

        verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).insert(org.mockito.ArgumentMatchers.<AiActionDraft>argThat(draft ->
                "LEAVE_DRAFT".equals(draft.getActionType()) && draft.getBusinessPayload().contains("SICK")
                        && draft.getBusinessPayload().contains("2026-07-17") && draft.getBusinessPayload().contains("durationDays")
                        && draft.getBusinessPayload().contains("durationHours") && draft.getBusinessPayload().contains("startTime")
                        && draft.getBusinessPayload().contains("endTime")));
        verify(gateway, after(TimeUnit.MILLISECONDS.toMillis(200)).never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L),
                argThat(content -> content.contains("已创建病假申请草稿")), eq("SUCCESS"), anyInt(), any(), any());
        assertNotNull(assistant.get());
    }

    @Test
    void carriesTheAuthenticatedUserIntoTheAsynchronousStream() {
        AiSession active = session(1L, 10L);
        streamMessages(active);
        CurrentUserProvider securityContextUsers = () -> {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (!(principal instanceof AuthPrincipal authenticated)) throw new BusinessException(ErrorCodes.FORBIDDEN, "未获取到当前登录用户");
            return new CurrentUser(authenticated.userId(), authenticated.employeeId(), authenticated.employeeNo(), authenticated.permissionCodes());
        };
        AiAssistantServiceImpl securedService = new AiAssistantServiceImpl(
                securityContextUsers, sessions, messages, drafts, feedbacks, gateway,
                audit, todoFacade, runtime, intents, tools, new com.fasterxml.jackson.databind.ObjectMapper(), settings, callLogs, metrics);
        var leaveSlots = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("operation", "CREATE");
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.LEAVE_DRAFT, 1D, leaveSlots, false));
        doAnswer(invocation -> { invocation.getArgument(0, AiActionDraft.class).setId(22L); return 1; }).when(drafts).insert(any(AiActionDraft.class));
        AuthPrincipal principal = new AuthPrincipal(10L, 100L, "employee-10", "测试用户", 1, java.util.List.of(), Set.of("att:leave:apply"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, java.util.List.of()));

        try {
            securedService.stream(1L, "request-security", "client-security", "帮我准备请假申请", "/dashboard");
            verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).insert(any(AiActionDraft.class));
            verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L),
                    argThat(content -> content.contains("已创建请假申请草稿")), eq("SUCCESS"), anyInt(), any(), any());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void fillsPendingLeaveDraftFromFollowUpWithoutCallingTheLlm() {
        AiSession active = session(1L, 10L);
        streamMessages(active);
        AiActionDraft pending = draft(22L, "PENDING", LocalDateTime.now().plusMinutes(10), 0);
        pending.setSessionId(1L);
        pending.setActionType("LEAVE_DRAFT");
        pending.setTargetModule("attendance");
        pending.setBusinessPayload("{\"leaveType\":\"ANNUAL\"}");
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.GENERAL_QA, 0D, null, false));
        when(drafts.selectOne(any())).thenReturn(pending);
        when(drafts.updateById(pending)).thenReturn(1);

        service.stream(1L, "request-follow-up", "client-follow-up", "今天开始，后天结束，我家里有事情", "/dashboard");

        verify(drafts, timeout(TimeUnit.SECONDS.toMillis(1))).updateById(pending);
        assertTrue(pending.getBusinessPayload().contains("家庭事务"));
        assertTrue(pending.getBusinessPayload().contains(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString()));
        verify(gateway, after(TimeUnit.MILLISECONDS.toMillis(200)).never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L),
                argThat(content -> content.contains("已更新年假申请草稿")), eq("SUCCESS"), anyInt(), any(), any());
    }

    @Test
    void returnsActualToolFailureInsteadOfPromptingTheLlm() {
        AiSession active = session(1L, 10L);
        streamMessages(active);
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.TODO_SUMMARY, 1D, null, false));
        when(tools.execute(any(), any(), eq("self.todos"), any(), any()))
                .thenReturn(new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED"));

        service.stream(1L, "request-todos", "client-todos", "总结我的今日待办", "/dashboard");

        verify(gateway, after(TimeUnit.MILLISECONDS.toMillis(200)).never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L),
                argThat(content -> content.contains("工具无权访问") && !content.contains("TOOL_")), eq("PARTIAL_SUCCESS"), anyInt(), any(), any());
    }

    @Test
    void returnsBlockedForAnUnauthorizedDeterministicallySelectedToolInsteadOfCallingTheLlm() {
        AiSession active = session(1L, 10L);
        streamMessages(active);
        var slots = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("toolCode", "attendance.anomalySummary");
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.GENERAL_QA, 1D, slots, false));
        when(tools.execute(any(), any(), eq("attendance.anomalySummary"), any(), any()))
                .thenReturn(new BusinessTool.ToolResult("BLOCKED", null, null, "TOOL_PERMISSION_DENIED"));

        service.stream(1L, "request-denied-tool", "client-denied-tool", "查看本月考勤异常", "/dashboard");

        verify(tools, timeout(TimeUnit.SECONDS.toMillis(1))).execute(any(), any(), eq("attendance.anomalySummary"), any(), any());
        verify(gateway, after(TimeUnit.MILLISECONDS.toMillis(200)).never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
    }

    @Test
    void keepsTheTodoAnswerWhenTheOptionalNotificationToolFails() {
        AiSession active = session(1L, 10L);
        streamMessages(active);
        when(intents.classify(anyString(), anyString(), any())).thenReturn(new AiIntentDecision(AiIntentType.TODO_SUMMARY, 1D, null, false));
        when(tools.availableTo(any(), eq("notification.unreadSummary"))).thenReturn(true);
        when(tools.execute(any(), any(), eq("self.todos"), any(), any()))
                .thenReturn(new BusinessTool.ToolResult("SUCCESS", new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("total", 0).putArray("items"), "todos", null));
        when(tools.execute(any(), any(), eq("notification.unreadSummary"), any(), any()))
                .thenReturn(new BusinessTool.ToolResult("FAILED", null, null, "TOOL_EXECUTION_FAILED"));

        service.stream(1L, "request-multi", "client-multi", "总结我的今日待办", "/dashboard");

        verify(tools, timeout(TimeUnit.SECONDS.toMillis(1))).execute(any(), any(), eq("self.todos"), any(), any());
        verify(tools, timeout(TimeUnit.SECONDS.toMillis(1))).execute(any(), any(), eq("notification.unreadSummary"), any(), any());
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L), eq("暂时无待办。"), eq("SUCCESS"), anyInt(), any(), any());
    }

    @Test
    void returnsAPageSpecificSuggestionUsingOnlyTheMinimalContext() {
        Map<String, Object> response = service.pageSuggestions(new com.flowora.hr.modules.ai.service.PageContext(
                "/dashboard", "dashboard", null, null, null, Map.of(), 7));

        @SuppressWarnings("unchecked")
        Map<String, Object> suggestion = ((java.util.List<Map<String, Object>>) response.get("suggestions")).getFirst();
        assertEquals("总结我今天需要处理的事项", suggestion.get("text"));
        assertEquals(7, response.get("contextVersion"));
    }

    @Test
    void returnsAnAttendanceSpecificSuggestionInsteadOfTheGenericFallback() {
        Map<String, Object> response = service.pageSuggestions(new com.flowora.hr.modules.ai.service.PageContext(
                "/attendance/my-monthly-summary", "attendance", null, null, null, Map.of(), 8));

        @SuppressWarnings("unchecked")
        Map<String, Object> suggestion = ((java.util.List<Map<String, Object>>) response.get("suggestions")).getFirst();
        assertEquals("总结我本月考勤、异常和请假情况", suggestion.get("text"));
        assertEquals("/attendance/my-monthly-summary", suggestion.get("route"));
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
        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L), eq("已处理"), eq("SUCCESS"), anyInt(), any(), any());
    }

    @Test
    void returnsAnExplicitUnavailableResponseWithoutCallingAnUnrelatedTool() {
        when(sessions.selectById(1L)).thenReturn(session(1L, 10L));
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(intents.classify(anyString(), anyString(), any())).thenReturn(
                new AiIntentDecision(AiIntentType.TOOL_UNAVAILABLE, 1D, null, true));

        service.stream(1L, "request-unavailable", "client-unavailable", "最近有哪些失败的定时任务和审计异常？", "/dashboard");

        verify(messages, timeout(TimeUnit.SECONDS.toMillis(1))).finalizeMessage(eq(12L),
                eq("工具无权访问。当前账号没有读取该目标业务或系统数据的权限。"), eq("PARTIAL_SUCCESS"), anyInt(), any(), any());
        verify(tools, never()).execute(any(), anyString(), anyString(), any(), any());
        verify(gateway, never()).streamWithSystemEvents(any(), any(), any(), any(), any(), any());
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
        verify(messages, never()).finalizeMessage(anyLong(), any(), anyString(), anyInt(), any(), any());
        onDelta.get().accept(new LlmGateway.Delta("异步内容", LlmGateway.Delta.Type.ANSWER));
        verify(messages, never()).finalizeMessage(anyLong(), any(), anyString(), anyInt(), any(), any());
        onComplete.get().run();
        verify(messages).finalizeMessage(eq(12L), eq("异步内容"), eq("SUCCESS"), anyInt(), any(), any());
    }

    @Test
    void replaysCachedEventsBeforePublishingAConcurrentLiveDelta() throws Exception {
        AiSession active = session(1L, 10L);
        AtomicReference<AiMessage> assistant = new AtomicReference<>();
        CountDownLatch generationReady = new CountDownLatch(1);
        CountDownLatch allowDelta = new CountDownLatch(1);
        CountDownLatch replayStarted = new CountDownLatch(1);
        CountDownLatch releaseReplay = new CountDownLatch(1);
        when(sessions.selectById(1L)).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            if ("ASSISTANT".equals(value.getRole())) assistant.set(value);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(messages.selectById(12L)).thenAnswer(invocation -> assistant.get());
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked") Consumer<LlmGateway.Delta> onDelta = invocation.getArgument(3);
            generationReady.countDown();
            allowDelta.await(2, TimeUnit.SECONDS);
            onDelta.accept(new LlmGateway.Delta("并发内容", LlmGateway.Delta.Type.ANSWER));
            return null;
        }).when(gateway).streamWithSystemEvents(any(), any(), any(), any(), any(), any());

        service.stream(1L, "request-reconnect-order", "client-reconnect-order", "请继续", "/dashboard");
        assertTrue(generationReady.await(1, TimeUnit.SECONDS));
        AiStreamEvent cached = new AiStreamEvent(12L, 11L, 1L, "request-reconnect-order", 1,
                "STREAMING", "历史内容", "ANSWER", null, null, null, null);
        when(runtime.eventsAfter(12L, 0)).thenAnswer(invocation -> {
            replayStarted.countDown();
            assertTrue(releaseReplay.await(2, TimeUnit.SECONDS));
            return java.util.List.of(new AiRuntimeStore.CachedStreamEvent("content.delta", cached));
        });
        clearInvocations(runtime);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<?> reconnect = executor.submit(() -> service.reconnect(12L, 0));
        assertTrue(replayStarted.await(1, TimeUnit.SECONDS));
        allowDelta.countDown();
        Thread.sleep(100);
        verify(runtime, never()).cacheEvent(eq(12L), eq("content.delta"), any());
        releaseReplay.countDown();
        reconnect.get(2, TimeUnit.SECONDS);
        verify(runtime, timeout(1000)).cacheEvent(eq(12L), eq("content.delta"), any());
        executor.shutdownNow();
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
        verify(messages).finalizeMessage(eq(12L), anyString(), eq("FAILED"), anyInt(), any(), eq("AI_GATEWAY_ERROR"));
    }

    private AiSession session(Long id, Long userId) {
        AiSession value = new AiSession();
        value.setId(id); value.setUserId(userId); value.setStatus("ACTIVE"); value.setVersion(0); value.setIsDeleted(0);
        return value;
    }

    private AtomicReference<AiMessage> streamMessages(AiSession active) {
        AtomicReference<AiMessage> assistant = new AtomicReference<>();
        when(sessions.selectById(active.getId())).thenReturn(active);
        when(messages.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AiMessage value = invocation.getArgument(0);
            value.setId("USER".equals(value.getRole()) ? 11L : 12L);
            if ("ASSISTANT".equals(value.getRole())) assistant.set(value);
            return 1;
        }).when(messages).insert(any(AiMessage.class));
        when(messages.selectById(12L)).thenAnswer(invocation -> assistant.get());
        return assistant;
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
