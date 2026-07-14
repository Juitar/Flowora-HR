package com.flowora.hr.modules.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record RepairApplicationCommand(LocalDate workDate, String checkType, LocalDateTime repairTime,
                                       String reason, String requestId) {
}
