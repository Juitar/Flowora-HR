package com.flowora.hr.modules.attendance.dto;

import java.math.BigDecimal;

public record LeaveBalanceView(String leaveType, Integer year, BigDecimal totalHours,
                               BigDecimal usedHours, BigDecimal frozenHours, BigDecimal remainingHours) {
}
