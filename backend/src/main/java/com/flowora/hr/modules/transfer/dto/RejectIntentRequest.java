package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;
public record RejectIntentRequest(@NotBlank String hrRemark,@NotNull Integer version,@NotBlank String requestId){}
