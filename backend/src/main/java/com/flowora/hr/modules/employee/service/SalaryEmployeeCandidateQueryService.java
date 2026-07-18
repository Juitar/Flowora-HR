package com.flowora.hr.modules.employee.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.employee.vo.SalaryEmployeeCandidateVO;

import java.util.List;

/**
 * Exported, salary-only employee candidate projection.  This deliberately does
 * not expose directory details or personal contact data.
 */
public interface SalaryEmployeeCandidateQueryService {
    PageResult<SalaryEmployeeCandidateVO> salaryCandidates(String keyword, List<Long> departmentIds,
                                                            long page, long pageSize);
}
