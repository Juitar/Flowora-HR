package com.flowora.hr.modules.transfer.dto;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.time.YearMonth;
public record EffectiveDepartureCountQuery(@NotNull YearMonth statMonth,@Valid @NotNull AuthorizedScope authorizedScope,@NotBlank String requestId){}
