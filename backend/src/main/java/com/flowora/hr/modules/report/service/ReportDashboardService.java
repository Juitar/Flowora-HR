package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.DecisionDashboardData;
import com.flowora.hr.modules.report.dto.DepartmentDashboardRow;
import com.flowora.hr.modules.report.dto.HrDashboardData;
import com.flowora.hr.modules.report.dto.PersonalDashboardData;
import com.flowora.hr.modules.report.dto.ReportQualityResponse;

import java.util.List;

public interface ReportDashboardService {
    ReportQualityResponse<HrDashboardData> hr(String month);

    ReportQualityResponse<List<DepartmentDashboardRow>> department(String month, List<Long> departmentIds);

    ReportQualityResponse<PersonalDashboardData> personal(String month, Long employeeId);

    ReportQualityResponse<DecisionDashboardData> decision(String month, List<Long> departmentIds);
}
