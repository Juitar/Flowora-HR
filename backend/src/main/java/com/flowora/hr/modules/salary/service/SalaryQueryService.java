package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.salary.vo.PayslipListView;
import com.flowora.hr.modules.salary.vo.SalaryBatchDetailsView;
import com.flowora.hr.modules.salary.vo.SalaryBatchView;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.vo.SalaryAccountView;
import com.flowora.hr.modules.salary.vo.SalaryItemView;
import com.flowora.hr.modules.salary.vo.SalaryOverviewView;

import java.util.List;

public interface SalaryQueryService {
    PageResult<SalaryAccountView> accounts(long page, long size, String status, String keyword);

    PageResult<SalaryItemView> items(Long accountId, long page, long size, String status, String keyword);

    PageResult<SalaryBatchView> batches(long page, long size, String month, String status,
                                        List<Long> employeeIds);

    SalaryBatchDetailsView batchDetails(Long batchId);

    List<PayslipListView> myPayslips(Long employeeId);

    SalaryOverviewView overview(String month, List<Long> employeeIds);
}
