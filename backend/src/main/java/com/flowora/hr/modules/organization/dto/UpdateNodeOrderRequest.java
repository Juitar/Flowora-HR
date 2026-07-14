package com.flowora.hr.modules.organization.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateNodeOrderRequest(
        @NotEmpty @Size(max = 500) List<@Valid NodeOrderItem> nodes,
        @NotBlank String version
) {
}
