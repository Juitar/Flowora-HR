package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;import java.time.LocalDate;
public record ConvertResignationIntentRequest(@NotNull LocalDate resignDate,@NotBlank String resignReason,@NotBlank String resignType,String detailReason,@NotNull Long handoverPersonId,String handoverNote,String hrRemark,@NotNull Integer version,@NotBlank String requestId){}
