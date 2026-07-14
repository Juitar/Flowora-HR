package com.flowora.hr.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ConfirmedMonthlySummaryQuery {
    @NotEmpty
    private List<Long> employeeIds;
    @NotBlank
    private String summaryMonth;
}
