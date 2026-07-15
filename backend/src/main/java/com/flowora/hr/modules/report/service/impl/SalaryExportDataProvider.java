package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.DataQualitySubject;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.dto.SalaryQualitySource;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionGateway;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionQuery;
import com.flowora.hr.modules.report.integration.ReportEmployeeDimensionSource;
import com.flowora.hr.modules.report.integration.ReportOrganizationGateway;
import com.flowora.hr.modules.report.service.ReportDataQualityValidator;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportQueryParameterParser;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryDetailSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class SalaryExportDataProvider implements ReportExportDataProvider {
    private static final int EMPLOYEE_QUERY_CHUNK_SIZE = 500;
    private static final Set<String> SUPPORTED = Set.of("SALARY_DETAIL", "COST_ANALYSIS");
    private static final Set<String> EMPLOYEE_FIELDS = Set.of(
            "employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version");

    private final SalaryReportQueryService salaryService;
    private final ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider;
    private final ObjectProvider<ReportOrganizationGateway> organizationGatewayProvider;
    private final ReportDataQualityValidator qualityValidator;
    private final ReportQueryParameterParser parser;

    public SalaryExportDataProvider(SalaryReportQueryService salaryService,
                                    ObjectProvider<ReportEmployeeDimensionGateway> employeeGatewayProvider,
                                    ObjectProvider<ReportOrganizationGateway> organizationGatewayProvider,
                                    ReportDataQualityValidator qualityValidator,
                                    ReportQueryParameterParser parser) {
        this.salaryService = salaryService;
        this.employeeGatewayProvider = employeeGatewayProvider;
        this.organizationGatewayProvider = organizationGatewayProvider;
        this.qualityValidator = qualityValidator;
        this.parser = parser;
    }

    @Override
    public boolean supports(String reportType) {
        return SUPPORTED.contains(reportType);
    }

    @Override
    public ReportExportPayload load(ReportExportTask task, Map<String, Object> queryParams) {
        String month = parser.month(queryParams);
        String caliber = parser.caliber(queryParams);
        List<Long> employeeIds = parser.employeeIds(queryParams);
        SalaryReportQuery query = SalaryReportQuery.builder().salaryMonth(month)
                .caliber(caliber).employeeIds(employeeIds).build();
        List<SalaryCostSource> costs = salaryService.queryCostSources(query);
        List<SalaryDetailSource> details = salaryService.queryDetailSources(query);
        Map<Long, ReportEmployeeDimensionSource> dimensions = dimensions(task, month, employeeIds);
        Map<Long, String> departmentNames = departmentNames(task, month, dimensions);
        List<DataQualityViolation> violations = qualityViolations(month, caliber, employeeIds, costs, dimensions);
        List<DataQualitySubject> subjects = new ArrayList<>();
        employeeIds.forEach(employeeId -> subjects.add(
                new DataQualitySubject("EMPLOYEE", "EMPLOYEE_SUMMARY", employeeId)));
        costs.stream().map(SalaryCostSource::getBatchId).filter(Objects::nonNull).distinct().forEach(batchId -> {
            subjects.add(new DataQualitySubject("SALARY", "SALARY_BATCH", batchId));
            if ("SALARY_DETAIL".equals(task.getReportType())) {
                subjects.add(new DataQualitySubject("SALARY", "SALARY_DETAIL", batchId));
            }
        });
        if ("SALARY_DETAIL".equals(task.getReportType())) {
            ReportExportPayload payload = detailPayload(month, caliber, details, costs, dimensions, departmentNames, violations);
            return new ReportExportPayload(payload.fileName(), payload.sheetName(), payload.headers(), payload.rows(),
                    payload.qualityViolations(), subjects);
        }
        ReportExportPayload payload = costPayload(month, caliber, costs, dimensions, departmentNames, violations);
        return new ReportExportPayload(payload.fileName(), payload.sheetName(), payload.headers(), payload.rows(),
                payload.qualityViolations(), subjects);
    }

    private ReportExportPayload detailPayload(String month, String caliber, List<SalaryDetailSource> details,
                                              List<SalaryCostSource> costs,
                                              Map<Long, ReportEmployeeDimensionSource> dimensions,
                                              Map<Long, String> departmentNames,
                                              List<DataQualityViolation> violations) {
        Set<Long> employeesWithDetails = new HashSet<>();
        details.forEach(detail -> employeesWithDetails.add(detail.getEmployeeId()));
        for (SalaryCostSource cost : costs) {
            if (!employeesWithDetails.contains(cost.getEmployeeId())) {
                ReportEmployeeDimensionSource dimension = dimensions.get(cost.getEmployeeId());
                violations.add(new DataQualityViolation("SALARY", "SALARY_DETAIL", cost.getBatchId(),
                        dimension == null ? null : dimension.departmentId(), "REQUIRED_ASSOCIATION", "ERROR",
                        "工资条缺少薪资明细"));
            }
        }
        List<List<?>> rows = details.stream().<List<?>>map(detail -> {
            ReportEmployeeDimensionSource dimension = dimensions.get(detail.getEmployeeId());
            Long departmentId = dimension == null ? null : dimension.departmentId();
            return java.util.Arrays.asList(detail.getBatchId(), detail.getEmployeeId(),
                    dimension == null ? null : dimension.employeeNo(), dimension == null ? null : dimension.name(),
                    departmentId, departmentNames.get(departmentId), detail.getSalaryMonth(), caliber,
                    detail.getBatchStatus(), detail.getItemCode(), detail.getItemName(), detail.getAmount(),
                    detail.getSourceType());
        }).toList();
        return new ReportExportPayload("薪资明细-" + month + '-' + caliber + ".xlsx", "薪资明细",
                List.of("批次ID", "员工ID", "工号", "姓名", "部门ID", "部门", "月份", "成本口径",
                        "批次状态", "薪资项编码", "薪资项", "金额", "来源"), rows, violations);
    }

    private ReportExportPayload costPayload(String month, String caliber, List<SalaryCostSource> costs,
                                            Map<Long, ReportEmployeeDimensionSource> dimensions,
                                            Map<Long, String> departmentNames,
                                            List<DataQualityViolation> violations) {
        Map<Long, CostAggregate> aggregates = new LinkedHashMap<>();
        for (SalaryCostSource cost : costs) {
            ReportEmployeeDimensionSource dimension = dimensions.get(cost.getEmployeeId());
            if (dimension == null || dimension.departmentId() == null) continue;
            aggregates.computeIfAbsent(dimension.departmentId(), ignored -> new CostAggregate())
                    .add(cost.getGrossSalary(), cost.getNetSalary());
        }
        List<List<?>> rows = aggregates.entrySet().stream().<List<?>>map(entry -> java.util.Arrays.asList(
                entry.getKey(), departmentNames.get(entry.getKey()), month, caliber, entry.getValue().employeeCount,
                entry.getValue().gross, entry.getValue().net,
                entry.getValue().gross.divide(BigDecimal.valueOf(entry.getValue().employeeCount),
                        2, RoundingMode.HALF_UP))).toList();
        return new ReportExportPayload("人力成本-" + month + '-' + caliber + ".xlsx", "人力成本",
                List.of("部门ID", "部门", "月份", "成本口径", "计薪人数", "应发合计", "实发合计", "人均应发"),
                rows, violations);
    }

    private List<DataQualityViolation> qualityViolations(String month, String caliber, List<Long> employeeIds,
                                                         List<SalaryCostSource> costs,
                                                         Map<Long, ReportEmployeeDimensionSource> dimensions) {
        List<DataQualityViolation> violations = new ArrayList<>();
        for (Long employeeId : employeeIds) {
            if (!dimensions.containsKey(employeeId)) {
                violations.add(new DataQualityViolation("EMPLOYEE", "EMPLOYEE_SUMMARY", employeeId, null,
                        "REQUIRED_ASSOCIATION", "ERROR", "员工摘要缺失"));
            }
        }
        Map<BatchDepartment, BigDecimal> grouped = new LinkedHashMap<>();
        for (SalaryCostSource cost : costs) {
            ReportEmployeeDimensionSource dimension = dimensions.get(cost.getEmployeeId());
            if (dimension == null || dimension.departmentId() == null) {
                violations.add(new DataQualityViolation("SALARY", "SALARY_BATCH", cost.getBatchId(), null,
                        "REQUIRED_ASSOCIATION", "ERROR", "薪资来源缺少员工部门归属"));
                continue;
            }
            grouped.merge(new BatchDepartment(cost.getBatchId(), dimension.departmentId()),
                    value(cost.getGrossSalary()), BigDecimal::add);
        }
        List<SalaryQualitySource> qualitySources = grouped.entrySet().stream().map(entry -> {
            SalaryCostSource sample = costs.stream().filter(item -> Objects.equals(item.getBatchId(), entry.getKey().batchId))
                    .findFirst().orElseThrow();
            return new SalaryQualitySource(entry.getKey().batchId, entry.getKey().departmentId,
                    sample.getSalaryMonth(), sample.getBatchStatus(), entry.getValue());
        }).toList();
        violations.addAll(qualityValidator.validateSalarySources(month, caliber, qualitySources).violations());
        return violations;
    }

    private Map<Long, ReportEmployeeDimensionSource> dimensions(ReportExportTask task, String month,
                                                                 List<Long> employeeIds) {
        ReportEmployeeDimensionGateway gateway = employeeGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("员工摘要查询契约尚未装配");
        Map<Long, ReportEmployeeDimensionSource> result = new LinkedHashMap<>();
        Set<Long> requested = new HashSet<>(employeeIds);
        for (int start = 0; start < employeeIds.size(); start += EMPLOYEE_QUERY_CHUNK_SIZE) {
            List<Long> chunk = employeeIds.subList(
                    start, Math.min(start + EMPLOYEE_QUERY_CHUNK_SIZE, employeeIds.size()));
            List<ReportEmployeeDimensionSource> sources = gateway.query(new ReportEmployeeDimensionQuery(chunk,
                    EMPLOYEE_FIELDS, YearMonth.parse(month).atEndOfMonth().atTime(23, 59, 59),
                    task.getRequesterId()));
            for (ReportEmployeeDimensionSource source
                    : sources == null ? List.<ReportEmployeeDimensionSource>of() : sources) {
                if (source == null || source.employeeId() == null) continue;
                if (!requested.contains(source.employeeId())) {
                    throw new IllegalStateException("员工摘要查询返回了授权范围外记录");
                }
                if (result.putIfAbsent(source.employeeId(), source) != null) {
                    throw new IllegalStateException("员工摘要查询结果重复");
                }
            }
        }
        return result;
    }

    private Map<Long, String> departmentNames(ReportExportTask task, String month,
                                               Map<Long, ReportEmployeeDimensionSource> dimensions) {
        ReportOrganizationGateway gateway = organizationGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("组织架构查询契约尚未装配");
        Set<Long> departmentIds = dimensions.values().stream().map(ReportEmployeeDimensionSource::departmentId)
                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        return gateway.departmentNames(departmentIds,
                YearMonth.parse(month).atEndOfMonth().atTime(23, 59, 59), task.getRequesterId());
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record BatchDepartment(Long batchId, Long departmentId) {
    }

    private static final class CostAggregate {
        private int employeeCount;
        private BigDecimal gross = BigDecimal.ZERO;
        private BigDecimal net = BigDecimal.ZERO;

        private void add(BigDecimal grossValue, BigDecimal netValue) {
            employeeCount++;
            gross = gross.add(grossValue == null ? BigDecimal.ZERO : grossValue);
            net = net.add(netValue == null ? BigDecimal.ZERO : netValue);
        }
    }
}
