package com.flowora.hr.modules.transfer.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDate;

public record RegularizationCandidateVO(
        @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
        String employeeNo, String name,
        @JsonSerialize(using = ToStringSerializer.class) Long departmentId,
        @JsonSerialize(using = ToStringSerializer.class) Long positionId,
        String jobLevel, LocalDate hireDate, Integer probationMonths) {
}
