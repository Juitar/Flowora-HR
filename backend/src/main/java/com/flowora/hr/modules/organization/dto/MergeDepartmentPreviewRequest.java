package com.flowora.hr.modules.organization.dto;

import jakarta.validation.constraints.NotNull;

public record MergeDepartmentPreviewRequest(@NotNull Long sourceId, @NotNull Long targetId) {
}
