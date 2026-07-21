package com.flowora.hr.modules.attendance.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record TodayCheckinStatusView(LocalDate workDate,
                                     boolean checkRequired,
                                     String reason,
                                     String nextAction,
                                     CheckinRecordView onDuty,
                                     CheckinRecordView offDuty,
                                     LocalTime workStartTime,
                                     LocalTime workEndTime) {
    public record CheckinRecordView(@JsonSerialize(using = ToStringSerializer.class) Long recordId,
                                    String checkType,
                                    LocalDateTime checkTime,
                                    String status,
                                    String abnormalReason) {
    }
}
