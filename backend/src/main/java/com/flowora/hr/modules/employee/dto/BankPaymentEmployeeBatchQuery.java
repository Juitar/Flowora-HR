package com.flowora.hr.modules.employee.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record BankPaymentEmployeeBatchQuery(
        @NotEmpty @Size(max = 500) List<Long> employeeIds,
        @NotNull YearMonth salaryMonth,
        @NotNull @FutureOrPresent LocalDate effectiveDate,
        @NotEmpty String requestId) {
}
