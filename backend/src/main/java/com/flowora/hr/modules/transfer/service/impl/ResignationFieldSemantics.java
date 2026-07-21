package com.flowora.hr.modules.transfer.service.impl;

import java.util.Locale;

/**
 * Keeps the public resignation contract and historical reversed records compatible.
 */
final class ResignationFieldSemantics {
    private ResignationFieldSemantics() {
    }

    static Fields normalize(String resignReason, String resignType) {
        if (isResignationType(resignReason) && !isResignationType(resignType)) {
            return new Fields(resignType, resignReason);
        }
        return new Fields(resignReason, resignType);
    }

    static boolean isResignationType(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return "VOLUNTARY".equals(normalized) || "INVOLUNTARY".equals(normalized);
    }

    record Fields(String resignReason, String resignType) {
    }
}
