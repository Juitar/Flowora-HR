package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDate;

public record ResignationIntentResult(
        @JsonSerialize(using = ToStringSerializer.class) Long intentId,
        String intentNo,
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeName,
        String employeeNo,
        LocalDate expectedResignDate,
        String reasonType,
        String reasonDetail,
        Integer status,
        String statusDesc,
        @JsonSerialize(using = ToStringSerializer.class) Long relatedProcessId,
        Integer version,
        boolean replayed
) {}
