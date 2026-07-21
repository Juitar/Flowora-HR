package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.modules.process.entity.ProcessHistory;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.entity.ProcessTask;
import com.flowora.hr.modules.process.event.ProcessTaskEscalatedEvent;
import com.flowora.hr.modules.process.mapper.ProcessHistoryMapper;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskCandidateMapper;
import com.flowora.hr.modules.process.model.ProcessAction;
import com.flowora.hr.modules.process.model.ProcessStatus;
import com.flowora.hr.modules.process.model.TaskStatus;
import com.flowora.hr.modules.process.port.ProcessEventPublisher;
import com.flowora.hr.modules.process.service.ProcessTimeoutEscalationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProcessTimeoutEscalationServiceImpl implements ProcessTimeoutEscalationService {
    static final long SYSTEM_USER_ID = 0L;
    static final String SYSTEM_OPERATOR_NAME = "系统超时扫描";
    static final String REQUEST_PREFIX = "TIMEOUT_ESCALATE:";

    private final ProcessTaskMapper taskMapper;
    private final ProcessTaskCandidateMapper candidateMapper;
    private final ProcessInstanceMapper instanceMapper;
    private final ProcessHistoryMapper historyMapper;
    private final ProcessEventPublisher eventPublisher;

    public ProcessTimeoutEscalationServiceImpl(ProcessTaskMapper taskMapper,
                                               ProcessTaskCandidateMapper candidateMapper,
                                               ProcessInstanceMapper instanceMapper,
                                               ProcessHistoryMapper historyMapper,
                                               ProcessEventPublisher eventPublisher) {
        this.taskMapper = taskMapper;
        this.candidateMapper = candidateMapper;
        this.instanceMapper = instanceMapper;
        this.historyMapper = historyMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public boolean escalateDueTask(Long taskId, LocalDateTime escalatedAt) {
        ProcessTask task = taskMapper.selectById(taskId);
        if (task == null || !TaskStatus.PENDING.name().equals(task.getStatus())
                || task.getDueTime() == null || task.getDueTime().isAfter(escalatedAt)) {
            return false;
        }
        ProcessInstance instance = instanceMapper.selectById(task.getInstanceId());
        if (instance == null || Boolean.TRUE.equals(instance.getIsDeleted())
                || !ProcessStatus.RUNNING.name().equals(instance.getStatus())) {
            return false;
        }
        if (taskMapper.escalateIfInstanceRunning(taskId, task.getVersion(), escalatedAt) != 1) {
            return false;
        }

        String eventId = REQUEST_PREFIX + taskId;
        historyMapper.insert(history(instance, task, eventId));
        ProcessTaskEscalatedEvent event = task.getAssigneeUserId() == null
                ? new ProcessTaskEscalatedEvent(eventId, instance.getId(), taskId,
                instance.getProcessType(), instance.getBusinessKey(), instance.getTitle(),
                instance.getApplicantUserId(), recipients(task), task.getDueTime(), escalatedAt)
                : new ProcessTaskEscalatedEvent(eventId, instance.getId(), taskId,
                instance.getProcessType(), instance.getBusinessKey(), instance.getTitle(),
                instance.getApplicantUserId(), task.getAssigneeUserId(), task.getDueTime(), escalatedAt);
        eventPublisher.publishTaskEscalated(event);
        return true;
    }

    private List<Long> recipients(ProcessTask task) {
        return task.getAssigneeUserId() == null
                ? candidateMapper.selectUserIdsByTaskId(task.getId())
                : List.of(task.getAssigneeUserId());
    }

    private ProcessHistory history(ProcessInstance instance, ProcessTask task, String requestId) {
        ProcessHistory history = new ProcessHistory();
        history.setInstanceId(instance.getId());
        history.setTaskId(task.getId());
        history.setAction(ProcessAction.ESCALATE.name());
        history.setOperatorUserId(SYSTEM_USER_ID);
        history.setOperatorName(SYSTEM_OPERATOR_NAME);
        history.setComment("审批任务已超过处理时限，保留原审批人并升级提醒");
        history.setRequestId(requestId);
        history.setFromStatus(ProcessStatus.RUNNING.name());
        history.setToStatus(ProcessStatus.RUNNING.name());
        return history;
    }
}
