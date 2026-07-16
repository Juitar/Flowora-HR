package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.integration.SalaryNotificationGateway;
import com.flowora.hr.modules.salary.service.impl.SalaryBatchLifecycleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryBatchLifecycleServiceTests {
    private final SalaryBatchMapper batchMapper = mock(SalaryBatchMapper.class);
    private final PayslipMapper payslipMapper = mock(PayslipMapper.class);
    private final ObjectProvider<SalaryNotificationGateway> notificationProvider = mock(ObjectProvider.class);
    private final SalaryBatchLifecycleService service = new SalaryBatchLifecycleServiceImpl(
            batchMapper, payslipMapper, new SalaryBatchStateMachine(), notificationProvider);

    @Test
    void publishesDraftPayslipsAndBatchInOneLifecycleOperation() {
        SalaryBatch batch = batch("APPROVED", 2);
        Payslip payslip = new Payslip();
        payslip.setId(20L);
        payslip.setBatchId(1L);
        payslip.setEmployeeId(100L);
        payslip.setSalaryMonth("2026-07");
        payslip.setPublishStatus("DRAFT");
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));
        when(payslipMapper.updateById(payslip)).thenReturn(1);
        when(batchMapper.updateById(batch)).thenReturn(1);

        SalaryBatch result = service.publish(1L, 2, LocalDateTime.of(2026, 7, 14, 16, 0));

        assertEquals("PUBLISHED", result.getStatus());
        assertEquals("PUBLISHED", payslip.getPublishStatus());
        verify(payslipMapper).updateById(payslip);
        verify(batchMapper).updateById(batch);
    }

    @Test
    void duplicatePublishIsIdempotent() {
        SalaryBatch batch = batch("PUBLISHED", 3);
        Payslip payslip = new Payslip();
        payslip.setId(20L);
        payslip.setEmployeeId(100L);
        payslip.setSalaryMonth("2026-07");
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));

        assertEquals("PUBLISHED", service.publish(1L, 2, LocalDateTime.now()).getStatus());
        verify(payslipMapper).selectList(any());
        verify(batchMapper, never()).updateById(any(SalaryBatch.class));
    }

    @Test
    void sendsPublishedNotificationsAfterTheLifecycleOperation() {
        SalaryNotificationGateway gateway = mock(SalaryNotificationGateway.class);
        when(notificationProvider.getIfAvailable()).thenReturn(gateway);
        SalaryBatch batch = batch("APPROVED", 2);
        Payslip payslip = new Payslip();
        payslip.setId(20L);
        payslip.setBatchId(1L);
        payslip.setEmployeeId(100L);
        payslip.setSalaryMonth("2026-07");
        payslip.setPublishStatus("DRAFT");
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));
        when(payslipMapper.updateById(payslip)).thenReturn(1);
        when(batchMapper.updateById(batch)).thenReturn(1);

        service.publish(1L, 2, LocalDateTime.now());

        verify(gateway).sendPayslipsPublished(eq(1L), argThat(recipients -> {
            var recipient = recipients.iterator().next();
            return recipient.payslipId().equals(20L)
                    && recipient.employeeId().equals(100L)
                    && recipient.salaryMonth().equals("2026-07");
        }));
    }

    @Test
    void marksPaidOnlyWithPaymentReferenceAndMatchingVersion() {
        SalaryBatch batch = batch("PUBLISHED", 3);
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(batchMapper.updateById(batch)).thenReturn(1);

        SalaryBatch result = service.markPaid(1L, "BANK-001", 8L, 3, LocalDateTime.now());

        assertEquals("PAID", result.getStatus());
        assertEquals("BANK-001", result.getPaymentReference());
        assertThrows(BusinessException.class,
                () -> service.markPaid(1L, "", 8L, 3, LocalDateTime.now()));
    }

    @Test
    void archivesOnlyPaidBatchAndTreatsRepeatedArchiveAsIdempotent() {
        SalaryBatch paid = batch("PAID", 4);
        when(batchMapper.selectById(1L)).thenReturn(paid);
        when(batchMapper.updateById(paid)).thenReturn(1);

        assertEquals("LOCKED", service.archive(1L, 4).getStatus());
        verify(batchMapper).updateById(paid);

        SalaryBatch locked = batch("LOCKED", 5);
        when(batchMapper.selectById(2L)).thenReturn(locked);
        assertEquals("LOCKED", service.archive(2L, 0).getStatus());
    }

    private SalaryBatch batch(String status, int version) {
        SalaryBatch batch = new SalaryBatch();
        batch.setId(1L);
        batch.setStatus(status);
        batch.setVersion(version);
        return batch;
    }
}
