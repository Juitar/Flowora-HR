package com.flowora.hr.modules.transfer.dto;import jakarta.validation.constraints.*;import java.time.LocalDate;
public record CreateResignationIntentRequest(@FutureOrPresent LocalDate expectedResignDate,@NotBlank String reasonType,String reasonDetail,String contactPhone,@NotBlank String requestId){}
