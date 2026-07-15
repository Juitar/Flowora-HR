package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.vo.DecisionDashboardData;
import com.flowora.hr.modules.report.vo.DepartmentDashboardRow;
import com.flowora.hr.modules.report.vo.HrDashboardData;
import com.flowora.hr.modules.report.vo.PersonalDashboardData;
import com.flowora.hr.modules.report.vo.ReportQualityResponse;

import java.util.List;

public interface ReportDashboardService {
    ReportQualityResponse<HrDashboardData> hr(String month, List<Long> employeeIds,
                                              List<Long> departmentIds, Long requesterId);

    ReportQualityResponse<List<DepartmentDashboardRow>> department(String month, List<Long> employeeIds,
                                                                    List<Long> departmentIds, Long requesterId);

    ReportQualityResponse<PersonalDashboardData> personal(String month, Long employeeId);

    ReportQualityResponse<DecisionDashboardData> decision(String month, List<Long> employeeIds,
                                                           List<Long> departmentIds, Long requesterId);
}
