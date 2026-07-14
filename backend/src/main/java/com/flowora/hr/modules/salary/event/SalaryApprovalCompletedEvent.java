package com.flowora.hr.modules.salary.event;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class SalaryApprovalCompletedEvent {
    String eventId;
    Long processInstanceId;
    String processType;
    String businessModule;
    Long batchId;
    String businessCode;
    String result;
    String callbackKey;
    String reason;
    LocalDateTime occurredAt;
}
