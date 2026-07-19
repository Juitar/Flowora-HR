package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.modules.salary.integration.SalaryCurrentUserGateway;
import com.flowora.hr.modules.salary.service.AiSalaryReadFacade;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service @RequiredArgsConstructor
public class AiSalaryReadFacadeImpl implements AiSalaryReadFacade {
    private final SalaryQueryService queries; private final ObjectProvider<SalaryCurrentUserGateway> currentUsers;
    @Override public List<Map<String, Object>> batchStatuses(String month, int size) { return batches(month, size).stream().map(value -> { Map<String, Object> item = new LinkedHashMap<>(); item.put("batchId", value.id()); item.put("month", value.salaryMonth()); item.put("status", value.status()); item.put("publishTime", value.publishTime()); return item; }).toList(); }
    @Override public List<Map<String, Object>> batchAnomalies(String month, int size) { return batches(month, size).stream().filter(value -> value.lastFailureType() != null || value.lastFailureMessage() != null).map(value -> Map.<String, Object>of("batchId", value.id(), "status", value.status(), "failureType", value.lastFailureType() == null ? "UNKNOWN" : value.lastFailureType())).toList(); }
    @Override public Map<String, Object> costSummary(String month) { var value = queries.overview(validMonth(month), current().resolveEmployeeScope("report:decision:view", List.of())); Map<String, Object> result = new LinkedHashMap<>(); result.put("month", value.salaryMonth()); result.put("employeeCount", value.employeeCount()); result.put("batchCount", value.batchCount()); result.put("statusDistribution", value.statusDistribution()); result.put("trend", value.netSalaryTrend().stream().limit(12).toList()); return result; }
    private List<com.flowora.hr.modules.salary.vo.SalaryBatchView> batches(String month, int size) { return queries.batches(1, Math.max(1, Math.min(20, size)), validMonth(month), null, current().resolveEmployeeScope("salary:batch:calculate", List.of())).getRecords(); }
    private SalaryCurrentUserGateway current() { SalaryCurrentUserGateway gateway = currentUsers.getIfAvailable(); if (gateway == null) throw new IllegalStateException("当前用户上下文尚未装配"); return gateway; }
    private String validMonth(String month) { return YearMonth.parse(month).toString(); }
}
