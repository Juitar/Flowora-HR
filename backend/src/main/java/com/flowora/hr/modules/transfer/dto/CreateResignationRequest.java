package com.flowora.hr.modules.transfer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Formal resignation contract: {@code resignType} is VOLUNTARY or INVOLUNTARY;
 * {@code resignReason} is the concrete business reason, such as FAMILY or PERSONAL.
 */
public record CreateResignationRequest(
        @NotNull Long employeeId,
        @NotNull LocalDate resignDate,
        @NotBlank @Size(max = 64) String resignReason,
        @NotBlank @Pattern(regexp = "(?i)VOLUNTARY|INVOLUNTARY", message = "离职类型必须为 VOLUNTARY 或 INVOLUNTARY") String resignType,
        @Size(max = 512) String detailReason,
        @NotNull Long handoverPersonId,
        @Size(max = 512) String handoverNote,
        List<Long> attachmentIds,
        @NotBlank String requestId
) {}
