package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;
public record TransferActionRequest(@NotNull Integer version,@NotBlank String requestId,String reason){}
