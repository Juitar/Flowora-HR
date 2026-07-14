package com.flowora.hr.modules.attendance.vo;

import java.math.BigDecimal;

public record LeaveBalanceView(String leaveType, Integer year, BigDecimal totalHours,
                               BigDecimal usedHours, BigDecimal frozenHours, BigDecimal remainingHours) {
}
