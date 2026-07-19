package com.flowora.hr.modules.process.event;

import java.time.LocalDateTime;
import java.util.List;

public record ProcessTaskUrgedEvent(
        String eventId,
        Long instanceId,
        Long taskId,
        String processType,
        String businessKey,
        String title,
        Long applicantUserId,
        String applicantName,
        Long assigneeUserId,
        List<Long> candidateUserIds,
        LocalDateTime urgedAt,
        long urgeCount
) {
    public ProcessTaskUrgedEvent {
        candidateUserIds = candidateUserIds == null ? List.of() : List.copyOf(candidateUserIds);
    }

    public ProcessTaskUrgedEvent(String eventId, Long instanceId, Long taskId, String processType,
                                  String businessKey, String title, Long applicantUserId,
                                  String applicantName, Long assigneeUserId,
                                  LocalDateTime urgedAt, long urgeCount) {
        this(eventId, instanceId, taskId, processType, businessKey, title, applicantUserId,
                applicantName, assigneeUserId, List.of(), urgedAt, urgeCount);
    }

    public ProcessTaskUrgedEvent(String eventId, Long instanceId, Long taskId, String processType,
                                  String businessKey, String title, Long applicantUserId,
                                  String applicantName, List<Long> candidateUserIds,
                                  LocalDateTime urgedAt, long urgeCount) {
        this(eventId, instanceId, taskId, processType, businessKey, title, applicantUserId,
                applicantName, null, candidateUserIds, urgedAt, urgeCount);
    }

    public List<Long> receiverUserIds() {
        return assigneeUserId == null ? candidateUserIds : List.of(assigneeUserId);
    }
}
