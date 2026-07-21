package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.AttendanceQualitySource;
import com.flowora.hr.modules.report.dto.DataQualityResult;
import com.flowora.hr.modules.report.dto.DepartmentSummaryCandidate;
import com.flowora.hr.modules.report.dto.ReconciliationCandidate;
import com.flowora.hr.modules.report.dto.SalaryQualitySource;

import java.math.BigDecimal;
import java.util.List;

public interface ReportDataQualityValidator {
    DataQualityResult validateDepartmentSummary(DepartmentSummaryCandidate candidate);

    DataQualityResult validateAttendanceSources(String expectedMonth, List<AttendanceQualitySource> sources);

    DataQualityResult validateSalarySources(String expectedMonth, String caliber, List<SalaryQualitySource> sources);

    DataQualityResult validateReconciliation(ReconciliationCandidate candidate);

    BigDecimal divideOrNull(BigDecimal numerator, BigDecimal denominator, int scale);
}
