package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryReportQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SalaryReportQueryServiceTests {
    private final SalaryBatchMapper batchMapper = mock(SalaryBatchMapper.class);
    private final SalaryBatchMemberMapper memberMapper = mock(SalaryBatchMemberMapper.class);
    private final PayslipMapper payslipMapper = mock(PayslipMapper.class);
    private final SalaryDetailMapper detailMapper = mock(SalaryDetailMapper.class);
    private final SalaryReportQueryService service = new SalaryReportQueryServiceImpl(
            batchMapper, memberMapper, payslipMapper, detailMapper);

    @Test
    void returnsOnlyDataFromSalaryOwnedQueryFacade() {
        SalaryBatch batch = new SalaryBatch();
        batch.setId(5L);
        batch.setSalaryMonth("2026-07");
        batch.setStatus("APPROVED");
        Payslip payslip = new Payslip();
        payslip.setBatchId(5L);
        payslip.setEmployeeId(9L);
        payslip.setGrossSalary(new BigDecimal("1000"));
        payslip.setDeductionAmount(new BigDecimal("100"));
        payslip.setTaxAmount(new BigDecimal("10"));
        payslip.setNetSalary(new BigDecimal("890"));
        when(batchMapper.selectList(any())).thenReturn(List.of(batch));
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));

        var result = service.queryCostSources(query("ESTIMATED", List.of(9L)));

        assertEquals(1, result.size());
        assertEquals("APPROVED", result.getFirst().getBatchStatus());
        assertEquals(new BigDecimal("890"), result.getFirst().getNetSalary());
        verify(payslipMapper).selectList(any());
    }

    @Test
    void emptyPermissionScopeDoesNotGenerateAnUnboundedQuery() {
        assertEquals(List.of(), service.queryCostSources(query("ESTIMATED", List.of())));
        verifyNoInteractions(batchMapper, memberMapper, payslipMapper, detailMapper);
    }

    @Test
    void rejectsUnknownCaliber() {
        assertThrows(BusinessException.class,
                () -> service.queryCostSources(query("PUBLISHED", List.of(9L))));
    }

    @Test
    void rejectsDuplicateEmployeesInTheAuthorizedScope() {
        assertThrows(BusinessException.class,
                () -> service.queryCostSources(query("ACTUAL", List.of(9L, 9L))));
    }

    @Test
    void countsFailedBlockedAndWarningBatchesOnceWithinEmployeeScope() {
        SalaryBatchMember firstMember = new SalaryBatchMember();
        firstMember.setBatchId(5L); firstMember.setEmployeeId(9L);
        SalaryBatchMember secondMember = new SalaryBatchMember();
        secondMember.setBatchId(6L); secondMember.setEmployeeId(9L);
        when(memberMapper.selectList(any())).thenReturn(List.of(firstMember, secondMember));
        SalaryBatch failed = new SalaryBatch();
        failed.setId(5L); failed.setSalaryMonth("2026-07"); failed.setStatus("FAILED");
        SalaryBatch calculated = new SalaryBatch();
        calculated.setId(6L); calculated.setSalaryMonth("2026-07"); calculated.setStatus("CALCULATED");
        when(batchMapper.selectList(any())).thenReturn(List.of(failed, calculated));
        Payslip warning = new Payslip();
        warning.setBatchId(6L); warning.setEmployeeId(9L); warning.setCalculationStatus("WARN");
        when(payslipMapper.selectList(any())).thenReturn(List.of(warning));

        assertEquals(2, service.countAbnormalBatches(query("ACTUAL", List.of(9L))));
    }

    private SalaryReportQuery query(String caliber, List<Long> employeeIds) {
        return SalaryReportQuery.builder()
                .salaryMonth("2026-07")
                .caliber(caliber)
                .employeeIds(employeeIds)
                .build();
    }
}
