package com.flowora.hr.modules.attendance.vo;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class CheckinResult {
    boolean checkRequired;
    Long recordId;
    String status;
    String reason;
    LocalDateTime checkTime;
}
