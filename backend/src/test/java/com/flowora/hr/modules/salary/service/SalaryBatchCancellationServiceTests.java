package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyLockService;
import com.flowora.hr.modules.salary.dto.CancelSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchCancelOperation;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryTaxAccumulationContribution;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchCancelOperationMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryTaxAccumulationContributionMapper;
import com.flowora.hr.modules.salary.mapper.TaxAccumulationMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryBatchCancellationServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryBatchCancellationServiceTests {
    private final SalaryBatchMapper batchMapper = mock(SalaryBatchMapper.class);
    private final SalaryBatchMemberMapper memberMapper = mock(SalaryBatchMemberMapper.class);
    private final PayslipMapper payslipMapper = mock(PayslipMapper.class);
    private final TaxAccumulationMapper taxMapper = mock(TaxAccumulationMapper.class);
    private final SalaryTaxAccumulationContributionMapper contributionMapper =
            mock(SalaryTaxAccumulationContributionMapper.class);
    private final SalaryBatchCancelOperationMapper operationMapper = mock(SalaryBatchCancelOperationMapper.class);
    private final AttendanceMonthlyLockService attendanceLockService = mock(AttendanceMonthlyLockService.class);
    private final SalaryBatchCancellationService service = new SalaryBatchCancellationServiceImpl(batchMapper,
            memberMapper, payslipMapper, taxMapper, contributionMapper, operationMapper, attendanceLockService,
            new SalaryBatchStateMachine());

    @Test
    void cancelsCalculatedBatchAndRestoresOwnedSideEffects() {
        SalaryBatch batch = batch("CALCULATED", 2);
        Payslip payslip = new Payslip();
        payslip.setBatchId(1L);
        payslip.setEmployeeId(7L);
        SalaryBatchMember member = new SalaryBatchMember();
        member.setBatchId(1L);
        member.setEmployeeId(7L);
        SalaryTaxAccumulationContribution contribution = contribution();
        TaxAccumulation current = currentAfterContribution();
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));
        when(contributionMapper.selectList(any())).thenReturn(List.of(contribution));
        when(taxMapper.selectOne(any())).thenReturn(current);
        when(taxMapper.updateById(current)).thenReturn(1);
        when(memberMapper.selectList(any())).thenReturn(List.of(member));
        when(batchMapper.updateById(batch)).thenReturn(1);

        SalaryBatch result = service.cancel(new CancelSalaryBatchCommand(1L, 2, "员工范围错误",
                "cancel-request", 9L));

        assertEquals("CANCELED", result.getStatus());
        assertEquals(new BigDecimal("1000.00"), current.getAccumulatedIncome());
        assertEquals(new BigDecimal("100.00"), current.getAccumulatedPaidTax());
        verify(payslipMapper).delete(any());
        verify(attendanceLockService).unlockIfOwned(any(), any(), any(), any());
        verify(batchMapper).updateById(batch);
    }

    @Test
    void rejectsCancellationAfterALaterMonthChangedTaxAccumulation() {
        SalaryBatch batch = batch("CALCULATED", 2);
        Payslip payslip = new Payslip();
        payslip.setBatchId(1L);
        payslip.setEmployeeId(7L);
        TaxAccumulation changed = currentAfterContribution();
        changed.setAccumulatedIncome(new BigDecimal("9999.00"));
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));
        when(contributionMapper.selectList(any())).thenReturn(List.of(contribution()));
        when(taxMapper.selectOne(any())).thenReturn(changed);

        assertThrows(BusinessException.class, () -> service.cancel(new CancelSalaryBatchCommand(
                1L, 2, "放弃批次", "cancel-request", 9L)));

        verify(payslipMapper, never()).delete(any());
        verify(attendanceLockService, never()).unlockIfOwned(any(), any(), any(), any());
    }

    @Test
    void returnsTheOriginalResultForTheSameRequestId() {
        SalaryBatch canceled = batch("CANCELED", 3);
        SalaryBatchCancelOperation operation = new SalaryBatchCancelOperation();
        operation.setRequestId("cancel-request");
        operation.setBatchId(1L);
        operation.setExpectedVersion(2);
        operation.setOperatorId(9L);
        operation.setReason("放弃批次");
        when(operationMapper.selectOne(any())).thenReturn(operation);
        when(batchMapper.selectById(1L)).thenReturn(canceled);

        SalaryBatch result = service.cancel(new CancelSalaryBatchCommand(
                1L, 2, "放弃批次", "cancel-request", 9L));

        assertEquals("CANCELED", result.getStatus());
        verify(operationMapper, never()).insertIgnore(any());
        verify(payslipMapper, never()).selectList(any());
    }

    @Test
    void rejectsCancellationAfterApproval() {
        SalaryBatch approved = batch("APPROVED", 2);
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(batchMapper.selectById(1L)).thenReturn(approved);

        assertThrows(BusinessException.class, () -> service.cancel(new CancelSalaryBatchCommand(
                1L, 2, "放弃批次", "cancel-request", 9L)));

        verify(operationMapper, never()).insertIgnore(any());
    }

    private SalaryBatch batch(String status, int version) {
        SalaryBatch batch = new SalaryBatch();
        batch.setId(1L);
        batch.setSalaryMonth("2026-07");
        batch.setStatus(status);
        batch.setVersion(version);
        return batch;
    }

    private SalaryTaxAccumulationContribution contribution() {
        SalaryTaxAccumulationContribution value = new SalaryTaxAccumulationContribution();
        value.setBatchId(1L);
        value.setEmployeeId(7L);
        value.setTaxYear(2026);
        value.setBeforeAccumulatedIncome(new BigDecimal("1000.00"));
        value.setBeforeAccumulatedDeduction(new BigDecimal("5000.00"));
        value.setBeforeAccumulatedSpecialDeduction(new BigDecimal("200.00"));
        value.setBeforeAccumulatedTaxableIncome(BigDecimal.ZERO.setScale(2));
        value.setBeforeAccumulatedTax(BigDecimal.ZERO.setScale(2));
        value.setBeforeAccumulatedPaidTax(new BigDecimal("100.00"));
        value.setAfterAccumulatedIncome(new BigDecimal("6000.00"));
        value.setAfterAccumulatedDeduction(new BigDecimal("10000.00"));
        value.setAfterAccumulatedSpecialDeduction(new BigDecimal("400.00"));
        value.setAfterAccumulatedTaxableIncome(new BigDecimal("500.00"));
        value.setAfterAccumulatedTax(new BigDecimal("150.00"));
        value.setAfterAccumulatedPaidTax(new BigDecimal("250.00"));
        return value;
    }

    private TaxAccumulation currentAfterContribution() {
        SalaryTaxAccumulationContribution contribution = contribution();
        TaxAccumulation current = new TaxAccumulation();
        current.setId(10L);
        current.setEmployeeId(7L);
        current.setTaxYear(2026);
        current.setAccumulatedIncome(contribution.getAfterAccumulatedIncome());
        current.setAccumulatedDeduction(contribution.getAfterAccumulatedDeduction());
        current.setAccumulatedSpecialDeduction(contribution.getAfterAccumulatedSpecialDeduction());
        current.setAccumulatedTaxableIncome(contribution.getAfterAccumulatedTaxableIncome());
        current.setAccumulatedTax(contribution.getAfterAccumulatedTax());
        current.setAccumulatedPaidTax(contribution.getAfterAccumulatedPaidTax());
        current.setVersion(1);
        return current;
    }
}
