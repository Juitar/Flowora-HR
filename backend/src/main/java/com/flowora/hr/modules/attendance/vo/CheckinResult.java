package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;

@Value
@Builder
public class CheckinResult {
    boolean checkRequired;
    @JsonSerialize(using = ToStringSerializer.class)
    Long recordId;
    String status;
    String reason;
    LocalDateTime checkTime;
}
