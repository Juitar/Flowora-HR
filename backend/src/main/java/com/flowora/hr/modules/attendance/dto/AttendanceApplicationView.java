package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceApplicationView(Long id, String applicationType, String businessCode,
                                        Long employeeId, String subtype, LocalDate workDate,
                                        LocalDateTime startTime, LocalDateTime endTime,
                                        BigDecimal durationHours, String reason,
                                        String approvalStatus, Long processInstanceId,
                                        LocalDateTime submitTime) {
}
