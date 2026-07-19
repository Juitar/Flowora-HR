package com.flowora.hr.modules.process.event;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessTaskEscalatedEvent(
        String eventId,
        Long instanceId,
        Long taskId,
        String processType,
        String businessKey,
        String title,
        Long applicantUserId,
        Long assigneeUserId,
        List<Long> candidateUserIds,
        LocalDateTime dueTime,
        LocalDateTime escalatedAt
) {
    public ProcessTaskEscalatedEvent {
        candidateUserIds = candidateUserIds == null ? List.of() : List.copyOf(candidateUserIds);
    }

    public ProcessTaskEscalatedEvent(String eventId, Long instanceId, Long taskId, String processType,
                                     String businessKey, String title, Long applicantUserId,
                                     Long assigneeUserId, LocalDateTime dueTime,
                                     LocalDateTime escalatedAt) {
        this(eventId, instanceId, taskId, processType, businessKey, title, applicantUserId,
                assigneeUserId, List.of(), dueTime, escalatedAt);
    }

    public ProcessTaskEscalatedEvent(String eventId, Long instanceId, Long taskId, String processType,
                                     String businessKey, String title, Long applicantUserId,
                                     List<Long> candidateUserIds, LocalDateTime dueTime,
                                     LocalDateTime escalatedAt) {
        this(eventId, instanceId, taskId, processType, businessKey, title, applicantUserId,
                null, candidateUserIds, dueTime, escalatedAt);
    }

    public List<Long> receiverUserIds() {
        return assigneeUserId == null ? candidateUserIds : List.of(assigneeUserId);
    }
}
