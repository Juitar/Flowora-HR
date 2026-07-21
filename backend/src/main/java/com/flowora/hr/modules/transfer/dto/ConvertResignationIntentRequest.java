package com.flowora.hr.modules.transfer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** See {@link CreateResignationRequest} for resignation field semantics. */
public record ConvertResignationIntentRequest(
        @NotNull LocalDate resignDate,
        @NotBlank @Size(max = 64) String resignReason,
        @NotBlank @Pattern(regexp = "(?i)VOLUNTARY|INVOLUNTARY", message = "离职类型必须为 VOLUNTARY 或 INVOLUNTARY") String resignType,
        @Size(max = 512) String detailReason,
        @NotNull Long handoverPersonId,
        @Size(max = 512) String handoverNote,
        @Size(max = 512) String hrRemark,
        @NotNull Integer version,
        @NotBlank String requestId
) {}
