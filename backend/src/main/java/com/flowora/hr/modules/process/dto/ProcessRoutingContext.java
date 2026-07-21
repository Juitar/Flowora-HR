package com.flowora.hr.modules.process.dto;

import java.math.BigDecimal;

/**
 * Typed, business-supplied facts used only while the process definition is
 * expanded into its persisted task snapshot.
 */
public record ProcessRoutingContext(
        String leaveType,
        BigDecimal leaveDurationDays,
        Boolean majorDecision,
        Boolean requiresCeoReview
) {
}
