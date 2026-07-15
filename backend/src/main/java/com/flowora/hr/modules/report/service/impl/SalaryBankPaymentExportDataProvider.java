package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.DataQualitySubject;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentMissing;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentQuery;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentResult;
import com.flowora.hr.modules.report.integration.ReportEmployeeBankPaymentSource;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportQueryParameterParser;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class SalaryBankPaymentExportDataProvider implements ReportExportDataProvider {
    private static final String REPORT_TYPE = "SALARY_BANK_PAYMENT";
    private static final String PERMISSION = "report:salary:export";
    private static final int EMPLOYEE_QUERY_CHUNK_SIZE = 500;

    private final SalaryReportQueryService salaryService;
    private final ObjectProvider<ReportEmployeeBankPaymentGateway> bankGatewayProvider;
    private final ReportQueryParameterParser parser;

    public SalaryBankPaymentExportDataProvider(
            SalaryReportQueryService salaryService,
            ObjectProvider<ReportEmployeeBankPaymentGateway> bankGatewayProvider,
            ReportQueryParameterParser parser) {
        this.salaryService = salaryService;
        this.bankGatewayProvider = bankGatewayProvider;
        this.parser = parser;
    }

    @Override
    public boolean supports(String reportType) {
        return REPORT_TYPE.equals(reportType);
    }

    @Override
    public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
        String salaryMonth = parser.month(queryParams);
        LocalDate paymentDate = parser.paymentDate(queryParams);
        List<Long> authorizedEmployees = parser.employeeIds(queryParams);
        List<DataQualityViolation> violations = new ArrayList<>();
        Map<Long, SalaryCostSource> salaryByEmployee = salarySources(salaryMonth, authorizedEmployees, violations);
        Map<Long, ReportEmployeeBankPaymentSource> bankByEmployee = bankSources(
                task, salaryMonth, paymentDate, salaryByEmployee.keySet(), violations);

        List<List<?>> rows = new ArrayList<>();
        for (SalaryCostSource salary : salaryByEmployee.values()) {
            ReportEmployeeBankPaymentSource bank = bankByEmployee.get(salary.getEmployeeId());
            if (bank == null) continue;
            rows.add(List.of(bank.employeeId(), bank.employeeNo(), bank.name(), bank.bankName(),
                    bank.bankAccount(), value(salary.getNetSalary()), paymentDate));
        }
        return new ReportExportPayload(
                "银行代发表-" + salaryMonth + '-' + paymentDate + ".xlsx",
                "银行代发",
                List.of("员工ID", "工号", "姓名", "开户行", "银行账号", "代发金额", "付款日期"),
                rows,
                violations,
                authorizedEmployees.stream().map(employeeId -> new DataQualitySubject(
                        "EMPLOYEE", "BANK_PAYMENT_PROFILE", employeeId)).toList());
    }

    private Map<Long, SalaryCostSource> salarySources(String salaryMonth, List<Long> employeeIds,
                                                       List<DataQualityViolation> violations) {
        List<SalaryCostSource> sources = salaryService.queryCostSources(SalaryReportQuery.builder()
                .salaryMonth(salaryMonth).caliber("ESTIMATED").employeeIds(employeeIds).build());
        Map<Long, SalaryCostSource> result = new LinkedHashMap<>();
        for (SalaryCostSource source : sources == null ? List.<SalaryCostSource>of() : sources) {
            if (source == null || source.getEmployeeId() == null || !employeeIds.contains(source.getEmployeeId())) {
                throw new IllegalStateException("薪资代发数据源返回了范围外记录");
            }
            if (result.putIfAbsent(source.getEmployeeId(), source) != null) {
                violations.add(error(source.getEmployeeId(), "DUPLICATE_SALARY_PAYMENT_SOURCE",
                        "员工存在重复的待代发薪资记录"));
            }
        }
        for (Long employeeId : employeeIds) {
            SalaryCostSource source = result.get(employeeId);
            if (source == null) {
                violations.add(error(employeeId, "SALARY_PAYMENT_SOURCE_MISSING", "员工缺少已审批的待代发薪资记录"));
            } else if (source.getNetSalary() == null || source.getNetSalary().signum() < 0) {
                violations.add(error(employeeId, "INVALID_NET_SALARY", "员工代发金额缺失或小于零"));
            }
        }
        return result;
    }

    private Map<Long, ReportEmployeeBankPaymentSource> bankSources(
            ReportExportTask task,
            String salaryMonth,
            LocalDate paymentDate,
            Set<Long> employeeIds,
            List<DataQualityViolation> violations) {
        if (employeeIds.isEmpty()) return Map.of();
        ReportEmployeeBankPaymentGateway gateway = bankGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("员工银行代发资料查询契约尚未装配");
        List<Long> requestedEmployees = List.copyOf(employeeIds);
        Set<Long> requested = new LinkedHashSet<>(requestedEmployees);
        Map<Long, ReportEmployeeBankPaymentSource> result = new LinkedHashMap<>();
        Set<Long> missing = new LinkedHashSet<>();
        for (int start = 0; start < requestedEmployees.size(); start += EMPLOYEE_QUERY_CHUNK_SIZE) {
            int chunkIndex = start / EMPLOYEE_QUERY_CHUNK_SIZE;
            List<Long> chunk = requestedEmployees.subList(
                    start, Math.min(start + EMPLOYEE_QUERY_CHUNK_SIZE, requestedEmployees.size()));
            ReportEmployeeBankPaymentResult response = gateway.query(new ReportEmployeeBankPaymentQuery(
                    chunk, salaryMonth, paymentDate, task.getRequesterId(), PERMISSION,
                    derivedRequestId(task, chunkIndex)));
            if (response == null) throw new IllegalStateException("员工银行代发资料查询未返回结果");
            for (ReportEmployeeBankPaymentSource source : response.records()) {
                validateSourceScope(source == null ? null : source.employeeId(), new LinkedHashSet<>(chunk));
                if (result.containsKey(source.employeeId())) {
                    violations.add(error(source.employeeId(), "DUPLICATE_BANK_PAYMENT_PROFILE",
                            "员工银行代发资料重复"));
                } else if (blank(source.employeeNo()) || blank(source.name()) || blank(source.bankAccount())
                        || blank(source.bankName())) {
                    violations.add(error(source.employeeId(), "INCOMPLETE_BANK_PAYMENT_PROFILE",
                            "员工银行代发资料不完整"));
                } else {
                    result.put(source.employeeId(), source);
                }
            }
            for (ReportEmployeeBankPaymentMissing item : response.missingEmployees()) {
                validateSourceScope(item == null ? null : item.employeeId(), new LinkedHashSet<>(chunk));
                if (!missing.add(item.employeeId())) {
                    violations.add(error(item.employeeId(), "DUPLICATE_BANK_PAYMENT_MISSING_RESULT",
                            "员工银行代发缺失结果重复"));
                } else {
                    violations.add(error(item.employeeId(), missingRule(item.reason()),
                            "员工银行代发资料缺失"));
                }
            }
        }
        for (Long employeeId : requested) {
            if (!result.containsKey(employeeId) && !missing.contains(employeeId)) {
                violations.add(error(employeeId, "BANK_PAYMENT_PROFILE_RESULT_MISSING",
                        "员工银行代发资料查询结果缺失"));
            }
        }
        return result;
    }

    private void validateSourceScope(Long employeeId, Set<Long> requested) {
        if (employeeId == null || !requested.contains(employeeId)) {
            throw new IllegalStateException("员工银行代发资料查询返回了范围外记录");
        }
    }

    private DataQualityViolation error(Long employeeId, String ruleCode, String message) {
        return new DataQualityViolation("EMPLOYEE", "BANK_PAYMENT_PROFILE", employeeId, null,
                ruleCode, "ERROR", message);
    }

    private String missingRule(String reason) {
        if (reason == null || reason.isBlank()) return "BANK_PAYMENT_PROFILE_MISSING";
        String normalized = reason.toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        if (normalized.isBlank()) return "BANK_PAYMENT_PROFILE_MISSING";
        String suffix = normalized.length() > 28 ? normalized.substring(0, 28) : normalized;
        return "BANK_PAYMENT_PROFILE_MISSING_" + suffix;
    }

    private String derivedRequestId(ReportExportTask task, int chunkIndex) {
        return UUID.nameUUIDFromBytes((task.getRequestId() + ":BANK_PROFILE:" + chunkIndex)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
