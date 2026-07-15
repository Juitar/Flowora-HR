package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;import java.time.LocalDateTime;
public record ApprovalResultCommand(@NotNull Long processInstanceId,@NotNull Long processId,@NotBlank String status,@NotNull LocalDateTime actionTime,@NotNull Long operatorId,Long taskId,@NotNull Integer version,@Size(max=500) String reason,@NotBlank String requestId){}
