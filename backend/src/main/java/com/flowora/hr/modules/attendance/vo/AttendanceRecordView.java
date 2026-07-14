package com.flowora.hr.modules.attendance.vo;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceRecordView(Long id, Long employeeId, LocalDate workDate, String checkType,
                                   LocalDateTime checkTime, String status, String abnormalReason) {
}
