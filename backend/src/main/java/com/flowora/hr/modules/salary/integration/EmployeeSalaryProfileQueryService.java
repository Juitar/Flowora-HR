package com.flowora.hr.modules.salary.integration;

import java.util.List;

/**
 * 薪资模块消费员工档案模块的受控薪资档案批量查询契约。
 * 具体适配器由员工档案模块提供；薪资模块不得直接读取员工表。
 */
public interface EmployeeSalaryProfileQueryService {
    List<EmployeeSalaryProfileSource> query(EmployeeSalaryProfileQuery query);
}
