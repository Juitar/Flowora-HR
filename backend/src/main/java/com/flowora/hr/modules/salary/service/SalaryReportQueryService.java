package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryDetailSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;

import java.util.List;

public interface SalaryReportQueryService {
    List<SalaryCostSource> queryCostSources(SalaryReportQuery query);

    List<SalaryDetailSource> queryDetailSources(SalaryReportQuery query);

    long countAbnormalBatches(SalaryReportQuery query);
}
