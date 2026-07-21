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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessTimeoutEscalationServiceImplTests {
    @Mock private ProcessTaskMapper taskMapper;
    @Mock private ProcessTaskCandidateMapper candidateMapper;
    @Mock private ProcessInstanceMapper instanceMapper;
    @Mock private ProcessHistoryMapper historyMapper;
    @Mock private ProcessEventPublisher eventPublisher;

    @Test
    void atomicallyEscalatesDueTaskAndWritesHistoryAndOutbox() {
        LocalDateTime dueTime = LocalDateTime.of(2026, 7, 15, 14, 0);
        LocalDateTime escalatedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        ProcessTask task = task(TaskStatus.PENDING.name(), dueTime);
        ProcessInstance instance = instance(ProcessStatus.RUNNING.name());
        when(taskMapper.selectById(2000L)).thenReturn(task);
        when(instanceMapper.selectById(1000L)).thenReturn(instance);
        when(taskMapper.escalateIfInstanceRunning(2000L, 0, escalatedAt)).thenReturn(1);

        boolean changed = service().escalateDueTask(2000L, escalatedAt);

        assertThat(changed).isTrue();
        ArgumentCaptor<ProcessHistory> history = ArgumentCaptor.forClass(ProcessHistory.class);
        verify(historyMapper).insert(history.capture());
        assertThat(history.getValue().getAction()).isEqualTo(ProcessAction.ESCALATE.name());
        assertThat(history.getValue().getOperatorUserId()).isZero();
        assertThat(history.getValue().getOperatorName()).isEqualTo("系统超时扫描");
        assertThat(history.getValue().getRequestId()).isEqualTo("TIMEOUT_ESCALATE:2000");
        assertThat(history.getValue().getFromStatus()).isEqualTo(ProcessStatus.RUNNING.name());
        assertThat(history.getValue().getToStatus()).isEqualTo(ProcessStatus.RUNNING.name());

        ArgumentCaptor<ProcessTaskEscalatedEvent> event =
                ArgumentCaptor.forClass(ProcessTaskEscalatedEvent.class);
        verify(eventPublisher).publishTaskEscalated(event.capture());
        assertThat(event.getValue().eventId()).isEqualTo("TIMEOUT_ESCALATE:2000");
        assertThat(event.getValue().taskId()).isEqualTo(2000L);
        assertThat(event.getValue().assigneeUserId()).isEqualTo(20L);
        assertThat(event.getValue().dueTime()).isEqualTo(dueTime);
        assertThat(event.getValue().escalatedAt()).isEqualTo(escalatedAt);
    }

    @Test
    void skipsTaskThatIsNotDue() {
        LocalDateTime scannedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        when(taskMapper.selectById(2000L))
                .thenReturn(task(TaskStatus.PENDING.name(), scannedAt.plusMinutes(1)));

        assertThat(service().escalateDueTask(2000L, scannedAt)).isFalse();

        verify(taskMapper, never()).escalateIfInstanceRunning(any(), any(Integer.class), any());
        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskEscalated(any());
    }

    @Test
    void writesNoSideEffectsWhenConcurrentCancellationDefeatsAtomicEscalation() {
        LocalDateTime scannedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        when(taskMapper.selectById(2000L))
                .thenReturn(task(TaskStatus.PENDING.name(), scannedAt.minusMinutes(1)));
        when(instanceMapper.selectById(1000L)).thenReturn(instance(ProcessStatus.RUNNING.name()));
        when(taskMapper.escalateIfInstanceRunning(2000L, 0, scannedAt)).thenReturn(0);

        assertThat(service().escalateDueTask(2000L, scannedAt)).isFalse();

        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskEscalated(any());
    }

    @Test
    void skipsAlreadyEscalatedTask() {
        LocalDateTime scannedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        when(taskMapper.selectById(2000L))
                .thenReturn(task(TaskStatus.ESCALATED.name(), scannedAt.minusMinutes(1)));

        assertThat(service().escalateDueTask(2000L, scannedAt)).isFalse();

        verify(instanceMapper, never()).selectById(any());
        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskEscalated(any());
    }

    @Test
    void skipsTaskWhenInstanceIsNoLongerRunning() {
        LocalDateTime scannedAt = LocalDateTime.of(2026, 7, 15, 14, 30);
        when(taskMapper.selectById(2000L))
                .thenReturn(task(TaskStatus.PENDING.name(), scannedAt.minusMinutes(1)));
        when(instanceMapper.selectById(1000L)).thenReturn(instance(ProcessStatus.CANCELLED.name()));

        assertThat(service().escalateDueTask(2000L, scannedAt)).isFalse();

        verify(taskMapper, never()).escalateIfInstanceRunning(any(), any(Integer.class), any());
        verify(historyMapper, never()).insert(any(ProcessHistory.class));
        verify(eventPublisher, never()).publishTaskEscalated(any());
    }

    private ProcessTimeoutEscalationServiceImpl service() {
        return new ProcessTimeoutEscalationServiceImpl(
                taskMapper, candidateMapper, instanceMapper, historyMapper, eventPublisher);
    }

    private ProcessTask task(String status, LocalDateTime dueTime) {
        ProcessTask task = new ProcessTask();
        task.setId(2000L);
        task.setInstanceId(1000L);
        task.setAssigneeUserId(20L);
        task.setAssigneeEmployeeId(200L);
        task.setStatus(status);
        task.setVersion(0);
        task.setDueTime(dueTime);
        return task;
    }

    private ProcessInstance instance(String status) {
        ProcessInstance instance = new ProcessInstance();
        instance.setId(1000L);
        instance.setProcessType("ATTENDANCE_CORRECTION");
        instance.setBusinessKey("attendance:1");
        instance.setTitle("补卡申请");
        instance.setApplicantUserId(10L);
        instance.setStatus(status);
        instance.setVersion(0);
        instance.setIsDeleted(false);
        return instance;
    }
}
