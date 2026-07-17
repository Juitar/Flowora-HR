package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TodayCheckinStatusView(LocalDate workDate,
                                     boolean checkRequired,
                                     String reason,
                                     String nextAction,
                                     CheckinRecordView onDuty,
                                     CheckinRecordView offDuty) {
    public record CheckinRecordView(@JsonSerialize(using = ToStringSerializer.class) Long recordId,
                                    String checkType,
                                    LocalDateTime checkTime,
                                    String status,
                                    String abnormalReason) {
    }
}
