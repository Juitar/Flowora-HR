package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.definition.ProcessDefinition;
import com.flowora.hr.modules.process.definition.ProcessDefinitionRegistry;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.TaskActionRequest;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.entity.ProcessHistory;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.entity.ProcessTask;
import com.flowora.hr.modules.process.entity.ProcessTaskCandidate;
import com.flowora.hr.modules.process.mapper.ProcessHistoryMapper;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskCandidateMapper;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.model.ProcessStatus;
import com.flowora.hr.modules.process.model.TaskStatus;
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import com.flowora.hr.modules.process.routing.ProcessRoutingService;
import com.flowora.hr.modules.process.routing.ProcessRoutingService.ResolvedApprovalRoute;
import com.flowora.hr.modules.process.vo.ProcessConflictVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessApplicationServiceImplTests {
    @Mock private ProcessInstanceMapper instanceMapper;
    @Mock private ProcessTaskMapper taskMapper;
    @Mock private ProcessTaskCandidateMapper candidateMapper;
    @Mock private ProcessHistoryMapper historyMapper;
    @Mock private UserIdentityQueryService userIdentityQueryService;
    @Mock private DataScopeApplicationService dataScopes;
    @Mock private ProcessDefinitionRegistry definitionRegistry;
    @Mock private ProcessRoutingService routingService;
    @Mock private ProcessEventPublisher eventPublisher;

    @Test
    void startsRoleTaskWithCandidatePoolAndNoPreselectedAssignee() {
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        ProcessDefinition definition = new ProcessDefinition("SALARY_BATCH_APPROVAL", "Salary approval",
                List.of(new ApprovalNodeDefinition("FINANCE_REVIEW", "Finance review",
                        ApproverSource.FINANCE_SPECIALIST)), true);
        when(definitionRegistry.require("SALARY_BATCH_APPROVAL")).thenReturn(definition);
        when(routingService.resolve(any(ProcessInstance.class), any(ApprovalNodeDefinition.class)))
                .thenReturn(new ResolvedApprovalRoute(true, List.of(
                        new ResolvedApprovalActor(20L, 200L, "Finance A",
                                "FINANCE_SPECIALIST", "SALARY_RELATED", 3),
                        new ResolvedApprovalActor(30L, 300L, "Finance B",
                                "FINANCE_SPECIALIST", "SALARY_RELATED", 3))));
        doAnswer(invocation -> {
            ((ProcessInstance) invocation.getArgument(0)).setId(1000L);
            return 1;
        }).when(instanceMapper).insert(any(ProcessInstance.class));
        doAnswer(invocation -> {
            ((ProcessTask) invocation.getArgument(0)).setId(2000L);
            return 1;
        }).when(taskMapper).insert(any(ProcessTask.class));
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "Applicant");

        service().start(new StartProcessCommand("SALARY_BATCH_APPROVAL", "SALARY", 1L,
                "SAL-1", "Salary approval", "salaryCallback", Map.of(),
                "req-role-start", 1, null), applicant);

        ArgumentCaptor<ProcessTask> task = ArgumentCaptor.forClass(ProcessTask.class);
        verify(taskMapper).insert(task.capture());
        assertThat(task.getValue().getAssigneeUserId()).isNull();
        assertThat(task.getValue().getAssigneeEmployeeId()).isNull();
        ArgumentCaptor<ProcessTaskCandidate> candidates = ArgumentCaptor.forClass(ProcessTaskCandidate.class);
        verify(candidateMapper, org.mockito.Mockito.times(2)).insert(candidates.capture());
        assertThat(candidates.getAllValues()).extracting(ProcessTaskCandidate::getCandidateUserId)
                .containsExactly(20L, 30L);
    }

    @Test
    void eligibleCandidateClaimsAndApprovesRoleTaskAtomically() {
        AuthPrincipal finance = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        pending.setAssigneeUserId(null);
        pending.setAssigneeEmployeeId(null);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 1);
        when(definitionRegistry.restore("ATTENDANCE_CORRECTION", "DIRECT_MANAGER"))
                .thenReturn(attendanceDefinition());
        when(taskMapper.selectById(2000L)).thenReturn(pending);
        when(candidateMapper.countByTaskAndUser(2000L, 20L)).thenReturn(1L);
        when(instanceMapper.selectById(1000L)).thenReturn(running, approved);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "approve", 0,
                20L, 200L)).thenReturn(1);
        when(instanceMapper.transition(1000L, ProcessStatus.RUNNING.name(),
                ProcessStatus.APPROVED.name(), 0)).thenReturn(1);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "Applicant");

        service().approve(2000L, new TaskActionRequest(0, "req-candidate-approve", "approve"), finance);

        verify(taskMapper).complete(2000L, TaskStatus.APPROVED.name(), "approve", 0,
                20L, 200L);
    }

    @Test
    void startsSingleLevelFlowForDirectManager() {
        LocalDateTime startedAfter = LocalDateTime.now();
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        ProcessDefinition definition = attendanceDefinition();
        when(definitionRegistry.require("CHECKIN_FIX_APPROVAL")).thenReturn(definition);
        when(routingService.resolve(any(ProcessInstance.class), any(ApprovalNodeDefinition.class)))
                .thenReturn(new ResolvedApprovalRoute(false,
                        List.of(new ResolvedApprovalActor(20L, 200L, "主管"))));
        doAnswer(invocation -> {
            ((ProcessInstance) invocation.getArgument(0)).setId(1000L);
            return 1;
        }).when(instanceMapper).insert(any(ProcessInstance.class));
        doAnswer(invocation -> {
            ((ProcessTask) invocation.getArgument(0)).setId(2000L);
            return 1;
        }).when(taskMapper).insert(any(ProcessTask.class));
        doAnswer(invocation -> {
            ((ProcessHistory) invocation.getArgument(0)).setId(3000L);
            return 1;
        }).when(historyMapper).insert(any(ProcessHistory.class));
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().start(new StartProcessCommand(
                "CHECKIN_FIX_APPROVAL", "ATTENDANCE", 1L, "ATTENDANCE-1", "补卡申请",
                "attendanceRepairCallback", Map.of("requiresCeoReview", true, "majorDecision", true),
                "req-start-1", 1, null), applicant);

        assertThat(result.status()).isEqualTo(ProcessStatus.RUNNING.name());
        assertThat(result.currentTask().status()).isEqualTo(TaskStatus.PENDING.name());
        assertThat(result.currentTask().taskId()).isEqualTo("2000");
        ArgumentCaptor<ProcessInstance> insertedInstance = ArgumentCaptor.forClass(ProcessInstance.class);
        verify(instanceMapper).insert(insertedInstance.capture());
        assertThat(insertedInstance.getValue().getRouteNodeKeys()).isEqualTo("DIRECT_MANAGER");
        ArgumentCaptor<ProcessTask> insertedTask = ArgumentCaptor.forClass(ProcessTask.class);
        verify(taskMapper).insert(insertedTask.capture());
        assertThat(insertedTask.getValue().getDueTime())
                .isAfterOrEqualTo(startedAfter.plusHours(48))
                .isBeforeOrEqualTo(LocalDateTime.now().plusHours(48));
        verify(historyMapper).insert(any(ProcessHistory.class));
    }

    @Test
    void approvesOnlyOnceUsingTaskAndInstanceOptimisticVersions() {
        AuthPrincipal manager = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        approved.setCompletedAt(LocalDateTime.now());
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 1);
        when(definitionRegistry.restore("ATTENDANCE_CORRECTION", "DIRECT_MANAGER"))
                .thenReturn(attendanceDefinition());

        when(taskMapper.selectById(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(running, approved);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "同意", 0, 20L, 200L)).thenReturn(1);
        when(instanceMapper.transition(1000L, ProcessStatus.RUNNING.name(), ProcessStatus.APPROVED.name(), 0)).thenReturn(1);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().approve(2000L, new TaskActionRequest(0, "req-approve-1", "同意"), manager);

        assertThat(result.status()).isEqualTo(ProcessStatus.APPROVED.name());
        assertThat(result.allowedActions()).isEmpty();
        verify(historyMapper).insert(any(ProcessHistory.class));
        verify(definitionRegistry, never()).require(any(String.class),
                any(com.flowora.hr.modules.process.dto.ProcessRoutingContext.class));
        ArgumentCaptor<ProcessCallbackCompletedEvent> completion =
                ArgumentCaptor.forClass(ProcessCallbackCompletedEvent.class);
        verify(eventPublisher).publishCompletion(completion.capture());
        assertThat(completion.getValue().result()).isEqualTo("APPROVED");
        assertThat(completion.getValue().reason()).isEqualTo("同意");
    }

    @Test
    void originalAssigneeCanApproveEscalatedTask() {
        AuthPrincipal manager = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        approved.setCompletedAt(LocalDateTime.now());
        ProcessTask escalated = task(TaskStatus.ESCALATED.name(), 1);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 2);
        when(definitionRegistry.restore("ATTENDANCE_CORRECTION", "DIRECT_MANAGER"))
                .thenReturn(attendanceDefinition());
        when(taskMapper.selectById(2000L)).thenReturn(escalated);
        when(instanceMapper.selectById(1000L)).thenReturn(running, approved);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "同意", 1, 20L, 200L)).thenReturn(1);
        when(instanceMapper.transition(1000L, ProcessStatus.RUNNING.name(),
                ProcessStatus.APPROVED.name(), 0)).thenReturn(1);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().approve(2000L,
                new TaskActionRequest(1, "req-escalated-approve", "同意"), manager);

        assertThat(result.status()).isEqualTo(ProcessStatus.APPROVED.name());
        verify(taskMapper).complete(2000L, TaskStatus.APPROVED.name(), "同意", 1, 20L, 200L);
        verify(historyMapper).insert(any(ProcessHistory.class));
    }

    @Test
    void applicantCanCancelEscalatedTask() {
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessInstance cancelled = instance(ProcessStatus.CANCELLED.name(), 1);
        cancelled.setCompletedAt(LocalDateTime.now());
        ProcessTask escalated = task(TaskStatus.ESCALATED.name(), 1);
        ProcessTask cancelledTask = task(TaskStatus.CANCELLED.name(), 2);
        when(instanceMapper.selectById(1000L)).thenReturn(running, cancelled);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(escalated, cancelledTask);
        when(instanceMapper.transition(1000L, ProcessStatus.RUNNING.name(),
                ProcessStatus.CANCELLED.name(), 0)).thenReturn(1);
        when(taskMapper.cancelActive(1000L, "申请内容有误")).thenReturn(1);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().cancel(1000L,
                new CancelProcessRequest(0, "req-escalated-cancel", "申请内容有误"), applicant);

        assertThat(result.status()).isEqualTo(ProcessStatus.CANCELLED.name());
        assertThat(result.allowedActions()).isEmpty();
        verify(taskMapper).cancelActive(1000L, "申请内容有误");
        verify(historyMapper).insert(any(ProcessHistory.class));
    }

    @Test
    void approvalCreatesNextDistinctNodeWithoutCompletingInstance() {
        AuthPrincipal manager = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessDefinition definition = new ProcessDefinition("LONG_LEAVE", "多级请假审批", List.of(
                new ApprovalNodeDefinition("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                new ApprovalNodeDefinition("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                new ApprovalNodeDefinition("CEO_REVIEW", "CEO终审", ApproverSource.CEO)), true);
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        running.setProcessType("LONG_LEAVE");
        running.setRouteNodeKeys("DIRECT_MANAGER,HR_REVIEW,CEO_REVIEW");
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        ProcessTask nextTask = task(TaskStatus.PENDING.name(), 0);
        nextTask.setId(2001L);
        nextTask.setNodeKey("HR_REVIEW");
        nextTask.setNodeName("HR复核");
        nextTask.setAssigneeUserId(30L);
        nextTask.setAssigneeEmployeeId(300L);

        when(taskMapper.selectById(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(definitionRegistry.restore("LONG_LEAVE", "DIRECT_MANAGER,HR_REVIEW,CEO_REVIEW"))
                .thenReturn(definition);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "同意", 0, 20L, 200L)).thenReturn(1);
        when(instanceMapper.advance(1000L, 0)).thenReturn(1);
        when(routingService.resolve(running, definition.nodes().get(1)))
                .thenReturn(new ResolvedApprovalRoute(false,
                        List.of(new ResolvedApprovalActor(30L, 300L, "HR"))));
        doAnswer(invocation -> {
            ProcessTask inserted = invocation.getArgument(0);
            inserted.setId(2001L);
            return 1;
        }).when(taskMapper).insert(any(ProcessTask.class));
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(nextTask);
        when(taskMapper.countByInstanceAndAssignee(1000L, 20L)).thenReturn(1L);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().approve(2000L,
                new TaskActionRequest(0, "req-long-leave-approve-1", "同意"), manager);

        assertThat(result.status()).isEqualTo(ProcessStatus.RUNNING.name());
        assertThat(result.currentTask().taskId()).isEqualTo("2001");
        assertThat(result.currentTask().applicantSummary()).isEqualTo("申请人");
        verify(instanceMapper, never()).transition(any(), any(), any(), anyInt());
        verify(instanceMapper).advance(1000L, 0);
    }

    @Test
    void roleCandidateCannotEnterTheNextRoleNodeAfterClaimingCurrentTask() {
        AuthPrincipal finance = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessDefinition definition = new ProcessDefinition("SALARY_BATCH_APPROVAL", "Salary approval", List.of(
                new ApprovalNodeDefinition("FINANCE_REVIEW", "Finance review",
                        ApproverSource.FINANCE_SPECIALIST),
                new ApprovalNodeDefinition("CEO_REVIEW", "CEO review", ApproverSource.CEO)), true);
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        running.setProcessType("SALARY_BATCH_APPROVAL");
        running.setBusinessModule("SALARY");
        running.setRouteNodeKeys("FINANCE_REVIEW,CEO_REVIEW");
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        pending.setNodeKey("FINANCE_REVIEW");
        pending.setAssigneeUserId(null);
        pending.setAssigneeEmployeeId(null);
        ProcessTask nextTask = task(TaskStatus.PENDING.name(), 0);
        nextTask.setId(2001L);
        nextTask.setNodeKey("CEO_REVIEW");
        nextTask.setAssigneeUserId(null);
        nextTask.setAssigneeEmployeeId(null);

        when(taskMapper.selectById(2000L)).thenReturn(pending);
        when(candidateMapper.countByTaskAndUser(2000L, 20L)).thenReturn(1L);
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(definitionRegistry.restore("SALARY_BATCH_APPROVAL", "FINANCE_REVIEW,CEO_REVIEW"))
                .thenReturn(definition);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "approve", 0,
                20L, 200L)).thenReturn(1);
        when(instanceMapper.advance(1000L, 0)).thenReturn(1);
        when(routingService.resolve(running, definition.nodes().get(1)))
                .thenReturn(new ResolvedApprovalRoute(true, List.of(
                        new ResolvedApprovalActor(20L, 200L, "Same user", "CEO", "ALL", 4),
                        new ResolvedApprovalActor(30L, 300L, "Other CEO", "CEO", "ALL", 4))));
        doAnswer(invocation -> {
            ((ProcessTask) invocation.getArgument(0)).setId(2001L);
            return 1;
        }).when(taskMapper).insert(any(ProcessTask.class));
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(nextTask);
        when(taskMapper.countByInstanceAndAssignee(1000L, 20L)).thenReturn(1L);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "Applicant");

        service().approve(2000L,
                new TaskActionRequest(0, "req-role-separation", "approve"), finance);

        ArgumentCaptor<ProcessTaskCandidate> candidate = ArgumentCaptor.forClass(ProcessTaskCandidate.class);
        verify(candidateMapper).insert(candidate.capture());
        assertThat(candidate.getValue().getCandidateUserId()).isEqualTo(30L);
        assertThat(candidate.getValue().getRoleCode()).isEqualTo("CEO");
    }

    @Test
    void returnsLatestTaskStateOnVersionConflict() {
        AuthPrincipal manager = principal(20L, 200L, Set.of("process:task:approve"));
        ProcessTask alreadyApproved = task(TaskStatus.APPROVED.name(), 1);
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        when(taskMapper.selectById(2000L)).thenReturn(alreadyApproved);
        when(instanceMapper.selectById(1000L)).thenReturn(approved);

        assertThatThrownBy(() -> service().approve(2000L,
                new TaskActionRequest(0, "req-stale", null), manager))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.VERSION_CONFLICT);
                    assertThat(exception.getData()).isEqualTo(new ProcessConflictVO("APPROVED", 1, List.of()));
                });
    }

    @Test
    void replaysSameApprovalWithoutExecutingWriteAgain() {
        AuthPrincipal manager = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessHistory replay = history("APPROVE", 1000L, 2000L, 20L, "req-replay");
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 1);
        when(historyMapper.selectByRequestId("req-replay")).thenReturn(replay);
        when(instanceMapper.selectById(1000L)).thenReturn(approved);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of(replay));
        identity(10L, "申请人");

        var result = service().approve(2000L,
                new TaskActionRequest(0, "req-replay", "同意"), manager);

        assertThat(result.status()).isEqualTo(ProcessStatus.APPROVED.name());
        verify(taskMapper, never()).complete(any(), any(), any(), anyInt(), any(), any());
        verify(instanceMapper, never()).transition(any(), any(), any(), anyInt());
    }

    @Test
    void rejectsRequestIdReusedForAnotherApprovalTarget() {
        AuthPrincipal manager = principal(20L, 200L, Set.of("process:task:approve"));
        ProcessHistory replay = history("APPROVE", 1000L, 9999L, 20L, "req-reused");
        when(historyMapper.selectByRequestId("req-reused")).thenReturn(replay);

        assertThatThrownBy(() -> service().approve(2000L,
                new TaskActionRequest(0, "req-reused", "同意"), manager))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.IDEMPOTENCY_CONFLICT);
                    assertThat(exception.getStatus().value()).isEqualTo(409);
                });

        verify(taskMapper, never()).complete(any(), any(), any(), anyInt(), any(), any());
    }

    @Test
    void rejectsStartRequestIdReusedForAnotherBusinessDocument() {
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        ProcessHistory replay = history("SUBMIT", 1000L, 2000L, 10L, "req-start-reused");
        ProcessInstance original = instance(ProcessStatus.RUNNING.name(), 0);
        when(historyMapper.selectByRequestId("req-start-reused")).thenReturn(replay);
        when(instanceMapper.selectById(1000L)).thenReturn(original);

        assertThatThrownBy(() -> service().start(new StartProcessCommand(
                "CHECKIN_FIX_APPROVAL", "ATTENDANCE", 2L, "ATTENDANCE-2", "另一张补卡申请",
                "attendanceRepairCallback", Map.of(), "req-start-reused", 1, null), applicant))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.IDEMPOTENCY_CONFLICT));

        verify(instanceMapper, never()).insert(any(ProcessInstance.class));
    }

    @Test
    void applicantUrgesPendingTaskAndPublishesDurableEvent() {
        AuthPrincipal applicant = principal(10L, 100L,
                Set.of("process:task:list", "process:task:urge"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        ProcessHistory urged = history("URGE", 1000L, 2000L, 10L, "req-urge-1");
        urged.setCreateTime(LocalDateTime.now());
        when(taskMapper.selectByIdForUpdate(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(historyMapper.countUrgesByTaskId(2000L)).thenReturn(0L, 1L, 1L);
        when(historyMapper.selectLastUrgeByTaskId(2000L)).thenReturn(null, urged, urged);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of(urged));
        identity(10L, "申请人");

        var result = service().urge(2000L, new UrgeTaskRequest("req-urge-1", "请尽快处理"), applicant);

        assertThat(result.history()).hasSize(1);
        assertThat(result.currentTask().urgePolicy().usedTimes()).isEqualTo(1);
        assertThat(result.allowedActions()).contains("CANCEL").doesNotContain("URGE");
        ArgumentCaptor<ProcessTaskUrgedEvent> event = ArgumentCaptor.forClass(ProcessTaskUrgedEvent.class);
        verify(eventPublisher).publishTaskUrged(event.capture());
        assertThat(event.getValue().eventId()).isEqualTo("req-urge-1");
        assertThat(event.getValue().assigneeUserId()).isEqualTo(20L);
        assertThat(event.getValue().urgeCount()).isEqualTo(1);
        verify(historyMapper).insert(any(ProcessHistory.class));
    }

    @Test
    void rejectsUrgeDuringCooldown() {
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:urge"));
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        ProcessHistory latest = history("URGE", 1000L, 2000L, 10L, "previous-urge");
        latest.setCreateTime(LocalDateTime.now());
        when(taskMapper.selectByIdForUpdate(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(instance(ProcessStatus.RUNNING.name(), 0));
        when(historyMapper.countUrgesByTaskId(2000L)).thenReturn(1L);
        when(historyMapper.selectLastUrgeByTaskId(2000L)).thenReturn(latest);

        assertThatThrownBy(() -> service().urge(2000L,
                new UrgeTaskRequest("req-urge-too-soon", null), applicant))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.URGE_TOO_FREQUENT);
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                });

        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskUrged(any());
    }

    @Test
    void rejectsUrgeAfterTaskLimit() {
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:urge"));
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        when(taskMapper.selectByIdForUpdate(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(instance(ProcessStatus.RUNNING.name(), 0));
        when(historyMapper.countUrgesByTaskId(2000L)).thenReturn(3L);

        assertThatThrownBy(() -> service().urge(2000L,
                new UrgeTaskRequest("req-urge-limit", null), applicant))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.URGE_LIMIT_REACHED);
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                });

        verify(eventPublisher, never()).publishTaskUrged(any());
    }

    @Test
    void rejectsUrgeFromNonApplicant() {
        AuthPrincipal other = principal(20L, 200L, Set.of("process:task:urge"));
        when(taskMapper.selectByIdForUpdate(2000L)).thenReturn(task(TaskStatus.PENDING.name(), 0));
        when(instanceMapper.selectById(1000L)).thenReturn(instance(ProcessStatus.RUNNING.name(), 0));

        assertThatThrownBy(() -> service().urge(2000L,
                new UrgeTaskRequest("req-urge-forbidden", null), other))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode())
                                .isEqualTo(ProcessErrorCode.OPERATION_FORBIDDEN));

        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskUrged(any());
    }

    @Test
    void replaysSameUrgeWithoutPublishingAgain() {
        AuthPrincipal applicant = principal(10L, 100L,
                Set.of("process:task:list", "process:task:urge"));
        ProcessHistory replay = history("URGE", 1000L, 2000L, 10L, "req-urge-replay");
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        when(historyMapper.selectByRequestId("req-urge-replay")).thenReturn(replay);
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(pending);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of(replay));
        when(historyMapper.countUrgesByTaskId(2000L)).thenReturn(1L);
        when(historyMapper.selectLastUrgeByTaskId(2000L)).thenReturn(replay);
        identity(10L, "申请人");

        var result = service().urge(2000L,
                new UrgeTaskRequest("req-urge-replay", "重复请求"), applicant);

        assertThat(result.instanceId()).isEqualTo("1000");
        verify(taskMapper, never()).selectByIdForUpdate(any());
        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskUrged(any());
    }

    @Test
    void authorizedCustomRoleCanViewProcessWithinResolvedDataScope() {
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        AuthPrincipal viewer = principal(30L, 300L, List.of("CUSTOM_AUDITOR"),
                Set.of("process:instance:view"));
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(pending);
        when(taskMapper.countByInstanceAndAssignee(1000L, 30L)).thenReturn(0L);
        when(dataScopes.resolve(any(DataScopeResolveRequest.class))).thenReturn(
                new DataScopeContext(true, "ALL", Set.of(), Set.of(), 1, null));
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().detail(1000L, viewer);

        assertThat(result.instanceId()).isEqualTo("1000");
        ArgumentCaptor<DataScopeResolveRequest> scopeRequest =
                ArgumentCaptor.forClass(DataScopeResolveRequest.class);
        verify(dataScopes).resolve(scopeRequest.capture());
        assertThat(scopeRequest.getValue().targetEmployeeId()).isEqualTo(100L);
        assertThat(scopeRequest.getValue().moduleCode()).isEqualTo("ATTENDANCE");
    }

    @Test
    void detailShowsAssignedApproverForDirectTask() {
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(pending);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");
        identity(20L, "直属主管");

        var result = service().detail(1000L, applicant);

        assertThat(result.currentApproval().mode()).isEqualTo("ASSIGNED");
        assertThat(result.currentApproval().approvers()).singleElement().satisfies(approver -> {
            assertThat(approver.userId()).isEqualTo("20");
            assertThat(approver.employeeId()).isEqualTo("200");
            assertThat(approver.displayName()).isEqualTo("直属主管");
        });
        verify(candidateMapper, never()).selectByTaskId(any());
    }

    @Test
    void detailShowsPersistedCandidatePoolForUnclaimedRoleTask() {
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        pending.setAssigneeUserId(null);
        pending.setAssigneeEmployeeId(null);
        ProcessTaskCandidate first = candidate(20L, 200L);
        ProcessTaskCandidate second = candidate(30L, 300L);
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(pending);
        when(candidateMapper.selectByTaskId(2000L)).thenReturn(List.of(first, second));
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");
        identity(20L, "HR甲");
        identity(30L, "HR乙");

        var result = service().detail(1000L, applicant);

        assertThat(result.currentApproval().mode()).isEqualTo("CANDIDATE_POOL");
        assertThat(result.currentApproval().approvers())
                .extracting(approver -> approver.displayName())
                .containsExactly("HR甲", "HR乙");
    }

    @Test
    void detailDoesNotExposeCurrentApproversAfterProcessCompletes() {
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 1);
        AuthPrincipal applicant = principal(10L, 100L, Set.of("process:task:list"));
        when(instanceMapper.selectById(1000L)).thenReturn(approved);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        var result = service().detail(1000L, applicant);

        assertThat(result.currentApproval()).isNull();
        verify(userIdentityQueryService, never()).findByUserId(20L);
    }

    @Test
    void nonParticipantCannotViewProcessOutsideResolvedDataScope() {
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        AuthPrincipal viewer = principal(30L, 300L, List.of("CUSTOM_AUDITOR"),
                Set.of("process:instance:view"));
        when(instanceMapper.selectById(1000L)).thenReturn(running);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(pending);
        when(taskMapper.countByInstanceAndAssignee(1000L, 30L)).thenReturn(0L);
        when(dataScopes.resolve(any(DataScopeResolveRequest.class))).thenReturn(
                new DataScopeContext(false, "NONE", Set.of(), Set.of(), 1, "OUT_OF_SCOPE"));

        assertThatThrownBy(() -> service().detail(1000L, viewer))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(dataScopes).resolve(any(DataScopeResolveRequest.class));
    }

    @Test
    void stripsMarkupAndControlCharactersBeforePersistingApprovalComment() {
        AuthPrincipal manager = principal(20L, 200L,
                Set.of("process:task:list", "process:task:approve"));
        ProcessInstance running = instance(ProcessStatus.RUNNING.name(), 0);
        ProcessInstance approved = instance(ProcessStatus.APPROVED.name(), 1);
        ProcessTask pending = task(TaskStatus.PENDING.name(), 0);
        ProcessTask completed = task(TaskStatus.APPROVED.name(), 1);
        when(definitionRegistry.restore("ATTENDANCE_CORRECTION", "DIRECT_MANAGER"))
                .thenReturn(attendanceDefinition());
        when(taskMapper.selectById(2000L)).thenReturn(pending);
        when(instanceMapper.selectById(1000L)).thenReturn(running, approved);
        when(taskMapper.complete(2000L, TaskStatus.APPROVED.name(), "同意 alert(1) 完成", 0,
                20L, 200L)).thenReturn(1);
        when(instanceMapper.transition(1000L, ProcessStatus.RUNNING.name(), ProcessStatus.APPROVED.name(), 0))
                .thenReturn(1);
        when(taskMapper.selectCurrentByInstance(1000L)).thenReturn(completed);
        when(historyMapper.selectByInstanceId(1000L)).thenReturn(List.of());
        identity(10L, "申请人");

        service().approve(2000L, new TaskActionRequest(0, "req-clean-comment",
                "<b>同意</b>\u0000 <script>alert(1)</script> 完成"), manager);

        verify(taskMapper).complete(2000L, TaskStatus.APPROVED.name(), "同意 alert(1) 完成", 0,
                20L, 200L);
        ArgumentCaptor<ProcessHistory> history = ArgumentCaptor.forClass(ProcessHistory.class);
        verify(historyMapper).insert(history.capture());
        assertThat(history.getValue().getComment()).isEqualTo("同意 alert(1) 完成");
    }

    private ProcessApplicationServiceImpl service() {
        return new ProcessApplicationServiceImpl(instanceMapper, taskMapper, candidateMapper, historyMapper,
                userIdentityQueryService, dataScopes, definitionRegistry, routingService,
                eventPublisher, 3, 1800, 48);
    }

    private AuthPrincipal principal(Long userId, Long employeeId, Set<String> permissions) {
        return principal(userId, employeeId, List.of("EMPLOYEE"), permissions);
    }

    private AuthPrincipal principal(Long userId, Long employeeId, List<String> roles, Set<String> permissions) {
        return new AuthPrincipal(userId, employeeId, "E" + employeeId, "用户" + userId,
                1, roles, permissions);
    }

    private ProcessInstance instance(String status, int version) {
        ProcessInstance instance = new ProcessInstance();
        instance.setId(1000L);
        instance.setProcessType("ATTENDANCE_CORRECTION");
        instance.setBusinessModule("ATTENDANCE");
        instance.setBusinessId(1L);
        instance.setBusinessCode("ATTENDANCE-1");
        instance.setBusinessKey("attendance:1");
        instance.setCallbackKey("attendanceRepairCallback");
        instance.setSubmitRound(1);
        instance.setRouteNodeKeys("DIRECT_MANAGER");
        instance.setTitle("补卡申请");
        instance.setApplicantUserId(10L);
        instance.setApplicantEmployeeId(100L);
        instance.setStatus(status);
        instance.setVersion(version);
        instance.setSubmittedAt(LocalDateTime.now());
        instance.setIsDeleted(false);
        return instance;
    }

    private ProcessTask task(String status, int version) {
        ProcessTask task = new ProcessTask();
        task.setId(2000L);
        task.setInstanceId(1000L);
        task.setAssigneeUserId(20L);
        task.setAssigneeEmployeeId(200L);
        task.setNodeKey("DIRECT_MANAGER");
        task.setNodeName("直属上级审批");
        task.setStatus(status);
        task.setVersion(version);
        return task;
    }

    private ProcessDefinition attendanceDefinition() {
        return new ProcessDefinition("ATTENDANCE_CORRECTION", "补卡审批", List.of(
                new ApprovalNodeDefinition("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)), false);
    }

    private ProcessTaskCandidate candidate(Long userId, Long employeeId) {
        ProcessTaskCandidate candidate = new ProcessTaskCandidate();
        candidate.setTaskId(2000L);
        candidate.setCandidateUserId(userId);
        candidate.setCandidateEmployeeId(employeeId);
        return candidate;
    }

    private void identity(Long userId, String name) {
        when(userIdentityQueryService.findByUserId(userId)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(userId, null, name)));
    }

    private ProcessHistory history(String action, Long instanceId, Long taskId, Long operatorUserId,
                                   String requestId) {
        ProcessHistory history = new ProcessHistory();
        history.setId(3000L);
        history.setInstanceId(instanceId);
        history.setTaskId(taskId);
        history.setAction(action);
        history.setOperatorUserId(operatorUserId);
        history.setOperatorEmployeeId(200L);
        history.setOperatorName("审批人");
        history.setRequestId(requestId);
        history.setToStatus(ProcessStatus.APPROVED.name());
        history.setCreateTime(LocalDateTime.now());
        return history;
    }
}
