package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentMissing;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentQuery;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentResult;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentSource;
import com.flowora.hr.modules.report.service.impl.SalaryBankPaymentExportDataProvider;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryBankPaymentExportDataProviderTests {
    @Test
    void freezesPaymentDateAndProducesFullBankPaymentRow() {
        SalaryReportQueryService salaryService = mock(SalaryReportQueryService.class);
        when(salaryService.queryCostSources(any())).thenReturn(List.of(salary(11L, "8888.88")));
        ReportEmployeeBankPaymentGateway gateway = mock(ReportEmployeeBankPaymentGateway.class);
        when(gateway.query(any())).thenReturn(new ReportEmployeeBankPaymentResult(List.of(
                new ReportEmployeeBankPaymentSource(11L, "E0011", "测试员工", "FULL_ACCOUNT_VALUE", "测试银行")),
                List.of()));
        SalaryBankPaymentExportDataProvider provider = provider(salaryService, gateway);

        ReportExportPayload payload = provider.load(task(), params());

        assertTrue(payload.qualityViolations().isEmpty());
        assertEquals(List.of(11L, "E0011", "测试员工", "测试银行", "FULL_ACCOUNT_VALUE",
                new BigDecimal("8888.88"), LocalDate.of(2026, 7, 31)), payload.rows().getFirst());
        ArgumentCaptor<ReportEmployeeBankPaymentQuery> query =
                ArgumentCaptor.forClass(ReportEmployeeBankPaymentQuery.class);
        verify(gateway).query(query.capture());
        assertEquals(LocalDate.of(2026, 7, 31), query.getValue().paymentDate());
        assertEquals("2026-07", query.getValue().salaryMonth());
        assertEquals("report:salary:export", query.getValue().permissionCode());
        assertEquals(7L, query.getValue().requesterId());
    }

    @Test
    void marksMissingBankProfileAsCriticalAndDoesNotProducePartialRow() {
        SalaryReportQueryService salaryService = mock(SalaryReportQueryService.class);
        when(salaryService.queryCostSources(any())).thenReturn(List.of(salary(11L, "8888.88")));
        ReportEmployeeBankPaymentGateway gateway = mock(ReportEmployeeBankPaymentGateway.class);
        when(gateway.query(any())).thenReturn(new ReportEmployeeBankPaymentResult(List.of(),
                List.of(new ReportEmployeeBankPaymentMissing(11L, "BANK_ACCOUNT_MISSING"))));
        SalaryBankPaymentExportDataProvider provider = provider(salaryService, gateway);

        ReportExportPayload payload = provider.load(task(), params());

        assertTrue(payload.rows().isEmpty());
        assertEquals(1, payload.qualityViolations().size());
        assertEquals("ERROR", payload.qualityViolations().getFirst().severity());
        assertEquals("BANK_PAYMENT_PROFILE_MISSING_BANK_ACCOUNT_MISSING",
                payload.qualityViolations().getFirst().ruleCode());
    }

    private SalaryBankPaymentExportDataProvider provider(SalaryReportQueryService salaryService,
                                                          ReportEmployeeBankPaymentGateway gateway) {
        @SuppressWarnings("unchecked")
        ObjectProvider<ReportEmployeeBankPaymentGateway> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(gateway);
        return new SalaryBankPaymentExportDataProvider(salaryService, provider, new ReportQueryParameterParser());
    }

    private SalaryCostSource salary(Long employeeId, String netSalary) {
        return SalaryCostSource.builder().batchId(5L).employeeId(employeeId).salaryMonth("2026-07")
                .batchStatus("APPROVED").grossSalary(new BigDecimal("10000"))
                .netSalary(new BigDecimal(netSalary)).build();
    }

    private ReportExportTask task() {
        ReportExportTask task = new ReportExportTask();
        task.setId(1L);
        task.setRequesterId(7L);
        task.setRequestId("bank-export-request");
        task.setReportType("SALARY_BANK_PAYMENT");
        return task;
    }

    private Map<String, Object> params() {
        return Map.of("salaryMonth", "2026-07", "paymentDate", "2026-07-31",
                "employeeIds", List.of(11L), "departmentIds", List.of(3L));
    }
}
