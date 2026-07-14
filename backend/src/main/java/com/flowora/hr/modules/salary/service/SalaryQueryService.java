package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.salary.dto.PayslipListView;
import com.flowora.hr.modules.salary.dto.SalaryBatchDetailsView;
import com.flowora.hr.modules.salary.dto.SalaryBatchView;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.dto.SalaryAccountView;

import java.util.List;

public interface SalaryQueryService {
    PageResult<SalaryAccountView> accounts(long page, long size, String status, String keyword);

    PageResult<SalaryBatchView> batches(long page, long size, String month, String status,
                                        List<Long> employeeIds);

    SalaryBatchDetailsView batchDetails(Long batchId);

    List<PayslipListView> myPayslips(Long employeeId);
}
