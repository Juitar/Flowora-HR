package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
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
import com.flowora.hr.modules.process.event.ProcessTaskUrgedEvent;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.process.mapper.ProcessHistoryMapper;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskCandidateMapper;
import com.flowora.hr.modules.process.model.ProcessAction;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.model.ProcessStatus;
import com.flowora.hr.modules.process.model.TaskStatus;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.service.ProcessQueryService;
import com.flowora.hr.modules.process.routing.ProcessRoutingService;
import com.flowora.hr.modules.process.routing.ProcessRoutingService.ResolvedApprovalRoute;
import com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessConflictVO;
import com.flowora.hr.modules.process.vo.ProcessApprovalActorVO;
import com.flowora.hr.modules.process.vo.ProcessCurrentApprovalVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessHistoryVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.process.vo.UrgePolicyVO;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ProcessApplicationServiceImpl implements ProcessApplicationService, ProcessQueryService {
    private final ProcessInstanceMapper instanceMapper;
    private final ProcessTaskMapper taskMapper;
    private final ProcessTaskCandidateMapper candidateMapper;
    private final ProcessHistoryMapper historyMapper;
    private final UserIdentityQueryService userIdentityQueryService;
    private final DataScopeApplicationService dataScopes;
    private final ProcessDefinitionRegistry definitionRegistry;
    private final ProcessRoutingService routingService;
    private final ProcessEventPublisher eventPublisher;
    private final int maxUrgesPerTask;
    private final long minUrgeIntervalSeconds;
    private final long taskTimeoutHours;

    public ProcessApplicationServiceImpl(ProcessInstanceMapper instanceMapper,
                                         ProcessTaskMapper taskMapper,
                                         ProcessTaskCandidateMapper candidateMapper,
                                         ProcessHistoryMapper historyMapper,
                                         UserIdentityQueryService userIdentityQueryService,
                                         DataScopeApplicationService dataScopes,
                                         ProcessDefinitionRegistry definitionRegistry,
                                         ProcessRoutingService routingService,
                                         ProcessEventPublisher eventPublisher,
                                         @Value("${process.urge.max-times:3}") int maxUrgesPerTask,
                                         @Value("${process.urge.min-interval-seconds:1800}") long minUrgeIntervalSeconds,
                                         @Value("${process.timeout.task-hours:48}") long taskTimeoutHours) {
        this.instanceMapper = instanceMapper;
        this.taskMapper = taskMapper;
        this.candidateMapper = candidateMapper;
        this.historyMapper = historyMapper;
        this.userIdentityQueryService = userIdentityQueryService;
        this.dataScopes = dataScopes;
        this.definitionRegistry = definitionRegistry;
        this.routingService = routingService;
        this.eventPublisher = eventPublisher;
        this.maxUrgesPerTask = Math.max(1, maxUrgesPerTask);
        this.minUrgeIntervalSeconds = Math.max(0, minUrgeIntervalSeconds);
        this.taskTimeoutHours = Math.max(1, taskTimeoutHours);
    }

    @Override
    @Transactional
    public ProcessDetailVO start(StartProcessCommand request, AuthPrincipal principal) {
        ProcessHistory replay = historyMapper.selectByRequestId(request.requestId());
        if (replay != null) {
            validateReplay(replay, ProcessAction.SUBMIT, null, null, principal);
            ProcessInstance original = requireInstance(replay.getInstanceId());
            if (!Objects.equals(original.getProcessType(), request.processType())
                    || !Objects.equals(original.getBusinessModule(), request.businessModule())
                    || !Objects.equals(original.getBusinessId(), request.businessId())
                    || !Objects.equals(original.getSubmitRound(), request.submitRound())) {
                throw idempotencyConflict();
            }
            return detail(replay.getInstanceId(), principal);
        }
        ProcessDefinition definition = request.routingContext() == null
                ? definitionRegistry.require(request.processType())
                : definitionRegistry.require(request.processType(), request.routingContext());
        routingService.ensureRouteAvailable(definition);
        if (principal.employeeId() == null) {
            throw new BusinessException(ProcessErrorCode.APPROVER_NOT_FOUND,
                    "当前账号未关联员工档案，不能发起审批", HttpStatus.CONFLICT);
        }
        ProcessInstance duplicate = instanceMapper.selectByBusiness(
                request.businessModule(), request.businessId(), request.submitRound());
        if (duplicate != null) {
            throw new BusinessException(ProcessErrorCode.DUPLICATE_BUSINESS,
                    "该业务单据已发起审批", HttpStatus.CONFLICT,
                    conflict(duplicate.getStatus(), duplicate.getVersion(), List.of()));
        }
        LocalDateTime now = LocalDateTime.now();
        ProcessInstance instance = new ProcessInstance();
        instance.setProcessType(request.processType());
        instance.setBusinessModule(request.businessModule());
        instance.setBusinessId(request.businessId());
        instance.setBusinessCode(request.businessCode());
        instance.setBusinessKey(request.businessModule() + ":" + request.businessId());
        instance.setTitle(request.title());
        instance.setCallbackKey(request.callbackKey());
        instance.setSubmitRound(request.submitRound());
        instance.setRouteNodeKeys(definition.nodes().stream().map(ApprovalNodeDefinition::key)
                .collect(Collectors.joining(",")));
        instance.setApplicantUserId(principal.userId());
        instance.setApplicantEmployeeId(principal.employeeId());
        instance.setStatus(ProcessStatus.RUNNING.name());
        instance.setVersion(0);
        instance.setSubmittedAt(now);
        instance.setIsDeleted(false);
        ApprovalNodeDefinition firstNode = definition.nodes().getFirst();
        ResolvedApprovalRoute route = routingService.resolve(instance, firstNode);
        instanceMapper.insert(instance);

        ProcessTask task = task(instance.getId(), firstNode, route, now);
        taskMapper.insert(task);
        persistCandidates(task.getId(), route);

        historyMapper.insert(history(instance.getId(), task.getId(), "SUBMIT", principal,
                null, request.requestId(), null, ProcessStatus.RUNNING.name()));
        return assemble(instance, task, principal);
    }

    @Override
    public PageVO<ProcessTaskVO> myPending(long page, long pageSize, String processType, String keyword,
                                           LocalDateTime submittedFrom, LocalDateTime submittedBefore,
                                           AuthPrincipal principal) {
        long[] paging = paging(page, pageSize);
        processType = filter(processType);
        keyword = filter(keyword);
        List<ProcessTaskVO> records = taskMapper.selectPending(principal.userId(), processType, keyword,
                        submittedFrom, submittedBefore, paging[2], paging[1])
                .stream().map(task -> taskView(task, requireInstance(task.getInstanceId()), principal)).toList();
        return new PageVO<>(taskMapper.countPending(principal.userId(), processType, keyword,
                        submittedFrom, submittedBefore),
                paging[0], paging[1], records);
    }

    @Override
    public PageVO<ProcessTaskVO> myCompleted(long page, long pageSize, String processType, String status,
                                             String keyword, LocalDateTime submittedFrom,
                                             LocalDateTime submittedBefore, AuthPrincipal principal) {
        long[] paging = paging(page, pageSize);
        processType = filter(processType);
        status = filter(status);
        keyword = filter(keyword);
        List<ProcessTaskVO> records = taskMapper.selectCompleted(principal.userId(), processType, status, keyword,
                        submittedFrom, submittedBefore, paging[2], paging[1])
                .stream().map(task -> taskView(task, requireInstance(task.getInstanceId()), principal)).toList();
        return new PageVO<>(taskMapper.countCompleted(principal.userId(), processType, status, keyword,
                        submittedFrom, submittedBefore),
                paging[0], paging[1], records);
    }

    @Override
    public PageVO<ProcessInstanceVO> myInstances(long page, long pageSize, String processType, String status,
                                                 String keyword, LocalDateTime submittedFrom,
                                                 LocalDateTime submittedBefore, AuthPrincipal principal) {
        long[] paging = paging(page, pageSize);
        processType = filter(processType);
        status = filter(status);
        keyword = filter(keyword);
        List<ProcessInstanceVO> records = instanceMapper.selectMy(principal.userId(), processType, status, keyword,
                        submittedFrom, submittedBefore, paging[2], paging[1])
                .stream().map(instance -> instanceView(instance, principal)).toList();
        return new PageVO<>(instanceMapper.countMy(principal.userId(), processType, status, keyword,
                        submittedFrom, submittedBefore),
                paging[0], paging[1], records);
    }

    @Override
    public ProcessDetailVO detail(Long instanceId, AuthPrincipal principal) {
        ProcessInstance instance = requireInstance(instanceId);
        ProcessTask task = taskMapper.selectCurrentByInstance(instanceId);
        if (!canView(instance, task, principal)) {
            throw new BusinessException(ProcessErrorCode.OPERATION_FORBIDDEN,
                    "无权访问该审批流程", HttpStatus.FORBIDDEN);
        }
        return assemble(instance, task, principal);
    }

    @Override
    @Transactional
    public ProcessDetailVO approve(Long taskId, TaskActionRequest request, AuthPrincipal principal) {
        return decide(taskId, request, principal, TaskStatus.APPROVED, ProcessStatus.APPROVED,
                ProcessAction.APPROVE);
    }

    @Override
    @Transactional
    public ProcessDetailVO reject(Long taskId, TaskActionRequest request, AuthPrincipal principal) {
        if (sanitizeComment(request.comment()) == null) {
            throw new BusinessException(ProcessErrorCode.OPERATION_FORBIDDEN, "驳回原因不能为空",
                    HttpStatus.BAD_REQUEST);
        }
        return decide(taskId, request, principal, TaskStatus.REJECTED, ProcessStatus.REJECTED,
                ProcessAction.REJECT);
    }

    @Override
    @Transactional
    public ProcessDetailVO urge(Long taskId, UrgeTaskRequest request, AuthPrincipal principal) {
        ProcessHistory replay = historyMapper.selectByRequestId(request.requestId());
        if (replay != null) {
            validateReplay(replay, ProcessAction.URGE, null, taskId, principal);
            return detail(replay.getInstanceId(), principal);
        }
        if (!principal.permissionCodes().contains("process:task:urge")) forbidden();
        ProcessTask task = requireTaskForUpdate(taskId);
        ProcessInstance instance = requireInstance(task.getInstanceId());
        if (!principal.userId().equals(instance.getApplicantUserId())) forbidden();
        if (!ProcessStatus.RUNNING.name().equals(instance.getStatus())
                || !TaskStatus.PENDING.name().equals(task.getStatus())) {
            throw conflict(task, principal);
        }
        UrgePolicyVO policy = urgePolicy(taskId);
        if (policy.usedTimes() >= policy.maxTimes()) {
            throw new BusinessException(ProcessErrorCode.URGE_LIMIT_REACHED,
                    "当前任务催办次数已达上限", HttpStatus.TOO_MANY_REQUESTS, policy);
        }
        LocalDateTime now = LocalDateTime.now();
        if (policy.nextUrgeAt() != null && now.isBefore(policy.nextUrgeAt())) {
            throw new BusinessException(ProcessErrorCode.URGE_TOO_FREQUENT,
                    "催办操作过于频繁", HttpStatus.TOO_MANY_REQUESTS, policy);
        }
        long urgeCount = policy.usedTimes() + 1;
        historyMapper.insert(history(instance.getId(), taskId, ProcessAction.URGE.name(), principal,
                sanitizeComment(request.comment()), request.requestId(), ProcessStatus.RUNNING.name(),
                ProcessStatus.RUNNING.name()));
        ProcessTaskUrgedEvent event = task.getAssigneeUserId() == null
                ? new ProcessTaskUrgedEvent(request.requestId(), instance.getId(), taskId,
                instance.getProcessType(), instance.getBusinessKey(), instance.getTitle(),
                instance.getApplicantUserId(), principal.realName(), taskRecipients(task), now, urgeCount)
                : new ProcessTaskUrgedEvent(request.requestId(), instance.getId(), taskId,
                instance.getProcessType(), instance.getBusinessKey(), instance.getTitle(),
                instance.getApplicantUserId(), principal.realName(), task.getAssigneeUserId(), now, urgeCount);
        eventPublisher.publishTaskUrged(event);
        return assemble(instance, task, principal);
    }

    private ProcessDetailVO decide(Long taskId, TaskActionRequest request, AuthPrincipal principal,
                                   TaskStatus taskStatus, ProcessStatus processStatus, ProcessAction action) {
        ProcessHistory replay = historyMapper.selectByRequestId(request.requestId());
        if (replay != null) {
            validateReplay(replay, action, null, taskId, principal);
            return detail(replay.getInstanceId(), principal);
        }
        ProcessTask task = requireTask(taskId);
        ProcessInstance instance = requireInstance(task.getInstanceId());
        String comment = sanitizeComment(request.comment());
        if (principal.userId().equals(instance.getApplicantUserId()) || !canHandle(task, principal.userId())) {
            forbidden();
        }
        if (!isActive(task) || !request.version().equals(task.getVersion())) {
            throw conflict(task, principal);
        }
        if (taskMapper.complete(taskId, taskStatus.name(), comment, request.version(),
                principal.userId(), principal.employeeId()) != 1) {
            throw conflict(requireTask(taskId), principal);
        }
        ProcessDefinition definition = definitionRegistry.restore(
                instance.getProcessType(), instance.getRouteNodeKeys());
        if (action == ProcessAction.APPROVE) {
            NextApproval next = nextApproval(definition, instance, task, principal.userId());
            if (next != null) {
                if (instanceMapper.advance(instance.getId(), instance.getVersion()) != 1) {
                    throw conflict(requireTask(taskId), principal);
                }
                ProcessTask nextTask = task(instance.getId(), next.node(), next.route(), LocalDateTime.now());
                taskMapper.insert(nextTask);
                persistCandidates(nextTask.getId(), next.route());
                historyMapper.insert(history(instance.getId(), task.getId(), action.name(), principal,
                        comment, request.requestId(), ProcessStatus.RUNNING.name(), ProcessStatus.RUNNING.name()));
                return detail(instance.getId(), principal);
            }
        }
        LocalDateTime completedAt = LocalDateTime.now();
        if (instanceMapper.transition(instance.getId(), ProcessStatus.RUNNING.name(),
                processStatus.name(), instance.getVersion()) != 1) throw conflict(requireTask(taskId), principal);
        historyMapper.insert(history(instance.getId(), task.getId(), action.name(), principal,
                comment, request.requestId(), ProcessStatus.RUNNING.name(), processStatus.name()));
        publishCompletion(instance, processStatus.name(), comment, completedAt);
        return detail(instance.getId(), principal);
    }

    @Override
    @Transactional
    public ProcessDetailVO cancel(Long instanceId, CancelProcessRequest request, AuthPrincipal principal) {
        ProcessHistory replay = historyMapper.selectByRequestId(request.requestId());
        if (replay != null) {
            validateReplay(replay, ProcessAction.CANCEL, instanceId, null, principal);
            return detail(replay.getInstanceId(), principal);
        }
        ProcessInstance instance = requireInstance(instanceId);
        String reason = sanitizeComment(request.reason());
        if (!principal.userId().equals(instance.getApplicantUserId())) forbidden();
        if (!ProcessStatus.RUNNING.name().equals(instance.getStatus()) || !request.version().equals(instance.getVersion())) {
            throw new BusinessException(ProcessErrorCode.VERSION_CONFLICT, "流程状态已变化",
                    HttpStatus.CONFLICT, conflict(instance.getStatus(), instance.getVersion(), actions(instance, null, principal)));
        }
        ProcessTask task = taskMapper.selectCurrentByInstance(instanceId);
        if (instanceMapper.transition(instanceId, ProcessStatus.RUNNING.name(),
                ProcessStatus.CANCELLED.name(), request.version()) != 1) {
            ProcessInstance latest = requireInstance(instanceId);
            throw new BusinessException(ProcessErrorCode.VERSION_CONFLICT, "流程状态已变化",
                    HttpStatus.CONFLICT, conflict(latest.getStatus(), latest.getVersion(), actions(latest, task, principal)));
        }
        taskMapper.cancelActive(instanceId, reason);
        historyMapper.insert(history(instanceId, task == null ? null : task.getId(), ProcessAction.CANCEL.name(),
                principal, reason, request.requestId(), ProcessStatus.RUNNING.name(), ProcessStatus.CANCELLED.name()));
        publishCompletion(instance, ProcessStatus.CANCELLED.name(), reason, LocalDateTime.now());
        return detail(instanceId, principal);
    }

    private void publishCompletion(ProcessInstance instance, String result, String reason, LocalDateTime occurredAt) {
        if (instance.getBusinessModule() == null
                || !Set.of("ATTENDANCE", "SALARY", "EMP_FLOW").contains(instance.getBusinessModule())) return;
        eventPublisher.publishCompletion(new ProcessCallbackCompletedEvent(
                "approval-" + UUID.randomUUID(), 1, "approval-center", instance.getId(),
                instance.getProcessType(), instance.getBusinessModule(), instance.getBusinessId(),
                instance.getBusinessCode(), result, instance.getCallbackKey(), filter(reason), occurredAt));
    }

    private ProcessDetailVO assemble(ProcessInstance instance, ProcessTask task, AuthPrincipal principal) {
        List<ProcessHistoryVO> history = historyMapper.selectByInstanceId(instance.getId()).stream()
                .map(item -> new ProcessHistoryVO(item.getId().toString(), id(item.getTaskId()), item.getAction(),
                        item.getOperatorName(), sanitizeComment(item.getComment()), item.getFromStatus(),
                        item.getToStatus(), item.getCreateTime()))
                .toList();
        return new ProcessDetailVO(instance.getId().toString(), instance.getProcessType(), instance.getBusinessKey(),
                instance.getTitle(), instance.getBusinessSummary(), userName(instance.getApplicantUserId()),
                instance.getStatus(), instance.getVersion(), instance.getSubmittedAt(), instance.getCompletedAt(),
                task == null ? null : taskView(task, instance, principal),
                currentApproval(instance, task), history, actions(instance, task, principal));
    }

    private ProcessCurrentApprovalVO currentApproval(ProcessInstance instance, ProcessTask task) {
        if (!ProcessStatus.RUNNING.name().equals(instance.getStatus()) || !isActive(task)) return null;
        if (task.getAssigneeUserId() != null) {
            return new ProcessCurrentApprovalVO("ASSIGNED", List.of(actor(
                    task.getAssigneeUserId(), task.getAssigneeEmployeeId())));
        }
        List<ProcessTaskCandidate> candidates = candidateMapper.selectByTaskId(task.getId());
        List<ProcessApprovalActorVO> approvers = (candidates == null ? List.<ProcessTaskCandidate>of() : candidates)
                .stream()
                .map(candidate -> actor(candidate.getCandidateUserId(), candidate.getCandidateEmployeeId()))
                .toList();
        return new ProcessCurrentApprovalVO("CANDIDATE_POOL", approvers);
    }

    private ProcessApprovalActorVO actor(Long userId, Long employeeId) {
        return new ProcessApprovalActorVO(id(userId), id(employeeId), userName(userId));
    }

    private ProcessTaskVO taskView(ProcessTask task, ProcessInstance instance, AuthPrincipal principal) {
        return new ProcessTaskVO(task.getId().toString(), instance.getId().toString(), task.getNodeKey(),
                task.getNodeName(), instance.getTitle(),
                instance.getProcessType(), userName(instance.getApplicantUserId()), instance.getSubmittedAt(),
                task.getDueTime(), task.getStatus(), task.getVersion(), taskActions(task, principal),
                urgePolicy(task.getId()));
    }

    private ProcessInstanceVO instanceView(ProcessInstance instance, AuthPrincipal principal) {
        ProcessTask task = taskMapper.selectCurrentByInstance(instance.getId());
        return new ProcessInstanceVO(instance.getId().toString(), instance.getTitle(), instance.getProcessType(),
                instance.getBusinessKey(), instance.getStatus(), instance.getVersion(), instance.getSubmittedAt(),
                instance.getCompletedAt(), actions(instance, task, principal));
    }

    private List<String> actions(ProcessInstance instance, ProcessTask task, AuthPrincipal principal) {
        if (!ProcessStatus.RUNNING.name().equals(instance.getStatus())) return List.of();
        if (principal.userId().equals(instance.getApplicantUserId())) {
            List<String> actions = new ArrayList<>();
            actions.add(ProcessAction.CANCEL.name());
            if (principal.permissionCodes().contains("process:task:urge") && canUrge(task)) {
                actions.add(ProcessAction.URGE.name());
            }
            return List.copyOf(actions);
        }
        return taskActions(task, principal);
    }

    private boolean canUrge(ProcessTask task) {
        if (task == null || !TaskStatus.PENDING.name().equals(task.getStatus())) return false;
        UrgePolicyVO policy = urgePolicy(task.getId());
        return policy.usedTimes() < policy.maxTimes()
                && (policy.nextUrgeAt() == null || !LocalDateTime.now().isBefore(policy.nextUrgeAt()));
    }

    private UrgePolicyVO urgePolicy(Long taskId) {
        long usedTimes = historyMapper.countUrgesByTaskId(taskId);
        ProcessHistory lastUrge = historyMapper.selectLastUrgeByTaskId(taskId);
        LocalDateTime lastUrgedAt = lastUrge == null ? null : lastUrge.getCreateTime();
        LocalDateTime nextUrgeAt = usedTimes >= maxUrgesPerTask || lastUrgedAt == null
                ? null : lastUrgedAt.plusSeconds(minUrgeIntervalSeconds);
        return new UrgePolicyVO(usedTimes, maxUrgesPerTask, lastUrgedAt, nextUrgeAt);
    }

    private List<String> taskActions(ProcessTask task, AuthPrincipal principal) {
        if (!isActive(task) || !canHandle(task, principal.userId())) return List.of();
        return List.of(ProcessAction.APPROVE.name(), ProcessAction.REJECT.name()).stream()
                .filter(action -> principal.permissionCodes().contains("process:task:" + action.toLowerCase()))
                .toList();
    }

    private boolean canView(ProcessInstance instance, ProcessTask task, AuthPrincipal principal) {
        if (principal.userId().equals(instance.getApplicantUserId())
                || (task != null && principal.userId().equals(task.getAssigneeUserId()))
                || (task != null && isActive(task) && canHandle(task, principal.userId()))
                || taskMapper.countByInstanceAndAssignee(instance.getId(), principal.userId()) > 0) {
            return true;
        }
        if (principal.employeeId() == null || instance.getApplicantEmployeeId() == null) return false;
        if (!principal.permissionCodes().contains("process:instance:view")) return false;
        DataScopeContext scope = dataScopes.resolve(new DataScopeResolveRequest(
                principal.userId(), principal.employeeId(), instance.getBusinessModule(),
                "process:instance:view", null, instance.getApplicantEmployeeId(),
                LocalDateTime.now(), "process-detail:" + instance.getId() + ":" + principal.userId()
        ));
        return scope != null && scope.allowed();
    }

    private ProcessHistory history(Long instanceId, Long taskId, String action, AuthPrincipal principal,
                                   String comment, String requestId, String from, String to) {
        ProcessHistory history = new ProcessHistory();
        history.setInstanceId(instanceId);
        history.setTaskId(taskId);
        history.setAction(action);
        history.setOperatorUserId(principal.userId());
        history.setOperatorEmployeeId(principal.employeeId());
        history.setOperatorName(principal.realName());
        history.setComment(sanitizeComment(comment));
        history.setRequestId(requestId);
        history.setFromStatus(from);
        history.setToStatus(to);
        return history;
    }

    private ProcessTask task(Long instanceId, ApprovalNodeDefinition node, ResolvedApprovalRoute route,
                             LocalDateTime now) {
        ProcessTask task = new ProcessTask();
        task.setInstanceId(instanceId);
        task.setNodeKey(node.key());
        task.setNodeName(node.name());
        if (!route.requiresClaim()) {
            ResolvedApprovalActor actor = route.candidates().getFirst();
            task.setAssigneeUserId(actor.userId());
            task.setAssigneeEmployeeId(actor.employeeId());
        }
        task.setStatus(TaskStatus.PENDING.name());
        task.setVersion(0);
        task.setDueTime(now.plusHours(taskTimeoutHours));
        return task;
    }

    private void persistCandidates(Long taskId, ResolvedApprovalRoute route) {
        if (!route.requiresClaim()) return;
        for (ResolvedApprovalActor actor : route.candidates()) {
            ProcessTaskCandidate candidate = new ProcessTaskCandidate();
            candidate.setTaskId(taskId);
            candidate.setCandidateUserId(actor.userId());
            candidate.setCandidateEmployeeId(actor.employeeId());
            candidate.setRoleCode(actor.roleCode());
            candidate.setScopeType(actor.scopeType());
            candidate.setScopeDataVersion(actor.scopeDataVersion());
            candidateMapper.insert(candidate);
        }
    }

    private boolean canHandle(ProcessTask task, Long userId) {
        if (task == null || userId == null) return false;
        if (task.getAssigneeUserId() != null) return userId.equals(task.getAssigneeUserId());
        return candidateMapper.countByTaskAndUser(task.getId(), userId) > 0;
    }

    private List<Long> taskRecipients(ProcessTask task) {
        return task.getAssigneeUserId() == null
                ? candidateMapper.selectUserIdsByTaskId(task.getId())
                : List.of(task.getAssigneeUserId());
    }

    private boolean isActive(ProcessTask task) {
        return task != null && (TaskStatus.PENDING.name().equals(task.getStatus())
                || TaskStatus.ESCALATED.name().equals(task.getStatus()));
    }

    private NextApproval nextApproval(ProcessDefinition definition, ProcessInstance instance,
                                      ProcessTask completedTask, Long completedByUserId) {
        int currentIndex = definition.nodeIndex(completedTask.getNodeKey());
        if (currentIndex < 0) {
            throw new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE,
                    "当前任务节点与流程定义不一致", HttpStatus.CONFLICT);
        }
        for (int index = currentIndex + 1; index < definition.nodes().size(); index++) {
            ApprovalNodeDefinition node = definition.nodes().get(index);
            ResolvedApprovalRoute route = routingService.resolve(instance, node);
            List<ResolvedApprovalActor> candidates = route.candidates().stream()
                    .filter(actor -> !actor.userId().equals(completedByUserId))
                    .toList();
            if (!candidates.isEmpty()) {
                return new NextApproval(node, new ResolvedApprovalRoute(route.requiresClaim(), candidates));
            }
        }
        return null;
    }

    private record NextApproval(ApprovalNodeDefinition node, ResolvedApprovalRoute route) {
    }

    private ProcessInstance requireInstance(Long id) {
        ProcessInstance instance = instanceMapper.selectById(id);
        if (instance == null || Boolean.TRUE.equals(instance.getIsDeleted())) {
            throw new BusinessException(ProcessErrorCode.INSTANCE_NOT_FOUND, "审批流程不存在", HttpStatus.NOT_FOUND);
        }
        return instance;
    }

    private ProcessTask requireTask(Long id) {
        ProcessTask task = taskMapper.selectById(id);
        if (task == null) throw new BusinessException(ProcessErrorCode.TASK_NOT_FOUND, "审批任务不存在", HttpStatus.NOT_FOUND);
        return task;
    }

    private ProcessTask requireTaskForUpdate(Long id) {
        ProcessTask task = taskMapper.selectByIdForUpdate(id);
        if (task == null) {
            throw new BusinessException(ProcessErrorCode.TASK_NOT_FOUND,
                    "审批任务不存在", HttpStatus.NOT_FOUND);
        }
        return task;
    }

    private BusinessException conflict(ProcessTask task, AuthPrincipal principal) {
        return new BusinessException(ProcessErrorCode.VERSION_CONFLICT, "任务已被处理或版本已变化",
                HttpStatus.CONFLICT, conflict(task.getStatus(), task.getVersion(), taskActions(task, principal)));
    }

    private void validateReplay(ProcessHistory replay, ProcessAction action, Long instanceId, Long taskId,
                                AuthPrincipal principal) {
        if (!Objects.equals(replay.getAction(), action.name())
                || !Objects.equals(replay.getOperatorUserId(), principal.userId())
                || (instanceId != null && !Objects.equals(replay.getInstanceId(), instanceId))
                || (taskId != null && !Objects.equals(replay.getTaskId(), taskId))) {
            throw idempotencyConflict();
        }
    }

    private BusinessException idempotencyConflict() {
        return new BusinessException(ProcessErrorCode.IDEMPOTENCY_CONFLICT,
                "requestId 已用于另一条审批命令", HttpStatus.CONFLICT);
    }

    private ProcessConflictVO conflict(String status, Integer version, List<String> actions) {
        return new ProcessConflictVO(status, version == null ? 0 : version, actions);
    }

    private void forbidden() {
        throw new BusinessException(ProcessErrorCode.OPERATION_FORBIDDEN, "无权执行该审批操作", HttpStatus.FORBIDDEN);
    }

    private long[] paging(long page, long pageSize) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, pageSize));
        return new long[]{safePage, safeSize, (safePage - 1) * safeSize};
    }

    private String userName(Long userId) {
        return userIdentityQueryService.findByUserId(userId)
                .map(UserIdentityQueryService.UserIdentity::displayName)
                .filter(name -> !name.isBlank())
                .orElse("未知用户");
    }

    private String id(Long value) {
        return value == null ? null : value.toString();
    }

    private String filter(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String sanitizeComment(String value) {
        String normalized = filter(value);
        if (normalized == null) return null;
        StringBuilder safe = new StringBuilder(normalized.length());
        boolean insideTag = false;
        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint == '<') {
                insideTag = true;
                continue;
            }
            if (insideTag) {
                if (codePoint == '>') insideTag = false;
                continue;
            }
            int type = Character.getType(codePoint);
            if (Character.isISOControl(codePoint) || type == Character.FORMAT) {
                safe.append(' ');
            } else {
                safe.appendCodePoint(codePoint);
            }
        }
        String result = safe.toString().trim().replaceAll("[\\p{Zs}\\t\\r\\n]+", " ");
        return result.isBlank() ? null : result;
    }
}
