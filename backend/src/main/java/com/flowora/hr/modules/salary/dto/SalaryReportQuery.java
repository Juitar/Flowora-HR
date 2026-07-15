package com.flowora.hr.modules.salary.dto;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class SalaryReportQuery {
    String salaryMonth;
    List<Long> employeeIds;
    String caliber;
}
