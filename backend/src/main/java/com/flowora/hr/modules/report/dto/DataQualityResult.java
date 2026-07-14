package com.flowora.hr.modules.report.dto;

import java.util.List;

public record DataQualityResult(List<DataQualityViolation> violations) {
    public DataQualityResult {
        violations = List.copyOf(violations);
    }

    public boolean hasErrors() {
        return violations.stream().anyMatch(item -> "ERROR".equals(item.severity()));
    }

    public String qualityStatus() {
        return hasErrors() ? "INVALID" : "VALID";
    }
}
