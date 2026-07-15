package com.flowora.hr.modules.organization.vo;

public record PositionValidationItem(Long id, boolean valid, Long departmentId, String reason) {
}
