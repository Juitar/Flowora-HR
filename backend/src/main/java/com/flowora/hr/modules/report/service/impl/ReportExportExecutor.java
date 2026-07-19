package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.dto.ReportExportPayload;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.integration.ReportFileGateway;
import com.flowora.hr.modules.report.integration.ReportNotificationGateway;
import com.flowora.hr.modules.report.integration.ReportExportAuthorizationGateway;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportExportAuthorizationException;
import com.flowora.hr.modules.report.service.ReportExportPolicy;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.XlsxReportWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class ReportExportExecutor {
    private static final Logger LOG = LoggerFactory.getLogger(ReportExportExecutor.class);
    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportExportTaskMapper taskMapper;
    private final ReportExportTaskService taskService;
    private final List<ReportExportDataProvider> dataProviders;
    private final ObjectProvider<ReportFileGateway> fileGatewayProvider;
    private final ObjectProvider<ReportNotificationGateway> notificationGatewayProvider;
    private final ObjectProvider<ReportExportAuthorizationGateway> authorizationGatewayProvider;
    private final ReportDataQualityIssueService qualityIssueService;
    private final XlsxReportWriter xlsxWriter;
    private final ObjectMapper objectMapper;

    public ReportExportExecutor(ReportExportTaskMapper taskMapper, ReportExportTaskService taskService,
                                List<ReportExportDataProvider> dataProviders,
                                ObjectProvider<ReportFileGateway> fileGatewayProvider,
                                ObjectProvider<ReportNotificationGateway> notificationGatewayProvider,
                                ObjectProvider<ReportExportAuthorizationGateway> authorizationGatewayProvider,
                                ReportDataQualityIssueService qualityIssueService,
                                XlsxReportWriter xlsxWriter, ObjectMapper objectMapper) {
        this.taskMapper = taskMapper;
        this.taskService = taskService;
        this.dataProviders = dataProviders;
        this.fileGatewayProvider = fileGatewayProvider;
        this.notificationGatewayProvider = notificationGatewayProvider;
        this.authorizationGatewayProvider = authorizationGatewayProvider;
        this.qualityIssueService = qualityIssueService;
        this.xlsxWriter = xlsxWriter;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${flowora.report.export-poll-ms:5000}")
    public void executePending() {
        LocalDateTime now = LocalDateTime.now();
        recoverTimedOutRunning(now);
        List<ReportExportTask> pending = taskMapper.selectList(new LambdaQueryWrapper<ReportExportTask>()
                .eq(ReportExportTask::getStatus, "PENDING")
                .orderByAsc(ReportExportTask::getCreateTime)
                .last("LIMIT 10"));
        for (ReportExportTask task : pending) {
            LocalDateTime startTime = LocalDateTime.now();
            if (taskMapper.begin(task.getId(), "PENDING", startTime) != 1) continue;
            task.setStatus("RUNNING");
            task.setStartTime(startTime);
            executeClaimed(task);
        }
    }

    /**
     * A process crash can leave a claimed task in RUNNING forever. Marking it
     * FAILED keeps the explicit retry path and avoids duplicate export files.
     */
    public int recoverTimedOutRunning(LocalDateTime now) {
        if (now == null) throw new IllegalArgumentException("now must not be null");
        return taskMapper.failTimedOutRunning(now.minus(exportRunningTimeout()), now);
    }

    private Duration exportRunningTimeout() {
        return Duration.ofMinutes(30);
    }

    public void executeClaimed(ReportExportTask task) {
        try {
            ReportExportDataProvider provider = dataProviders.stream()
                    .filter(candidate -> candidate.supports(task.getReportType())).findFirst()
                    .orElseThrow(() -> new BusinessException(2_12_002, "报表类型尚未装配数据提供器"));
            Map<String, Object> params = deserialize(task.getQueryParams());
            revalidateAuthorization(task, params);
            ReportExportPayload payload = provider.load(task, params);
            List<DataQualityViolation> errors = payload.qualityViolations().stream()
                    .filter(item -> "ERROR".equals(item.severity())).toList();
            synchronizeQualityIssues(task, params, payload);
            if (!errors.isEmpty()) {
                notifyQualityAlerts(task, params, errors);
                String summary = errors.stream().map(DataQualityViolation::ruleCode).distinct().limit(5)
                        .collect(Collectors.joining(","));
                taskService.fail(task.getId(), ReportExportPolicy.DATA_QUALITY_BLOCKED,
                        "范围内存在 " + errors.size() + " 个关键数据异常，规则：" + summary, LocalDateTime.now());
                notifyResult(task, "REPORT_EXPORT_FAILED", ReportExportPolicy.DATA_QUALITY_BLOCKED);
                return;
            }
            ReportFileGateway fileGateway = fileGatewayProvider.getIfAvailable();
            if (fileGateway == null) throw new IllegalStateException("文件附件模块导出上传契约尚未装配");
            byte[] content = xlsxWriter.write(payload.sheetName(), payload.headers(), payload.rows());
            Long fileId = fileGateway.uploadAndBind(payload.fileName(), XLSX_CONTENT_TYPE, content,
                    "REPORT_EXPORT", task.getId(), task.getRequesterId(), requestId(task, "FILE"));
            if (fileId == null) throw new IllegalStateException("文件附件模块未返回文件 ID");
            taskService.complete(task.getId(), fileId, LocalDateTime.now());
            notifyResult(task, "REPORT_EXPORT_DONE", "SUCCESS");
        } catch (RuntimeException exception) {
            String failureCode = exception instanceof ReportExportAuthorizationException
                    ? ReportExportPolicy.AUTHORIZATION_EXPIRED : "REPORT_EXPORT_FAILED";
            try {
                taskService.fail(task.getId(), failureCode, safeFailureMessage(exception), LocalDateTime.now());
            } catch (RuntimeException statusException) {
                exception.addSuppressed(statusException);
            }
            notifyResult(task, "REPORT_EXPORT_FAILED", failureCode);
            LOG.warn("报表导出任务执行失败，taskId={}, failureType={}",
                    task.getId(), exception.getClass().getSimpleName());
        }
    }

    private void synchronizeQualityIssues(ReportExportTask task, Map<String, Object> params,
                                          ReportExportPayload payload) {
        qualityIssueService.synchronizeSubjects(extractMonth(params), payload.qualitySubjects(),
                payload.qualityViolations(), LocalDateTime.now(), task.getRequesterId());
    }

    private Map<String, Object> deserialize(String value) {
        try {
            return objectMapper.readValue(value, new TypeReference<>() { });
        } catch (Exception exception) {
            throw new BusinessException(2_12_002, "报表导出查询参数快照损坏");
        }
    }

    private void revalidateAuthorization(ReportExportTask task, Map<String, Object> params) {
        ReportExportAuthorizationGateway gateway = authorizationGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("异步报表权限复核契约尚未装配");
        LocalDateTime effectiveTime = reportEffectiveTime(params);
        List<Long> frozenScope = employeeIds(params.get("employeeIds"));
        List<Long> currentScope = gateway.resolveEmployeeScope(task.getRequesterId(),
                permission(task.getReportType()), frozenScope, effectiveTime, requestId(task, "AUTH"));
        List<Long> frozenDepartments = departmentIds(params.get("departmentIds"));
        List<Long> currentDepartments = gateway.resolveDepartmentScope(task.getRequesterId(),
                permission(task.getReportType()), frozenDepartments, effectiveTime,
                requestId(task, "AUTH_DEPARTMENT"));
        if (!sameScope(currentScope, frozenScope) || !sameScope(currentDepartments, frozenDepartments)) {
            throw new ReportExportAuthorizationException("导出任务创建人的权限或数据范围已失效");
        }
    }

    private boolean sameScope(List<Long> current, List<Long> frozen) {
        return current != null && current.size() == frozen.size()
                && new LinkedHashSet<>(current).equals(new LinkedHashSet<>(frozen));
    }

    private List<Long> employeeIds(Object value) {
        if (!(value instanceof List<?> values) || values.isEmpty()) {
            throw new BusinessException(2_12_002, "异步报表缺少已冻结的员工数据范围");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number) || number.longValue() <= 0) {
                throw new BusinessException(2_12_002, "异步报表员工数据范围不合法");
            }
            result.add(number.longValue());
        }
        if (new LinkedHashSet<>(result).size() != result.size()) {
            throw new BusinessException(2_12_002, "异步报表员工数据范围不能重复");
        }
        return List.copyOf(result);
    }

    private List<Long> departmentIds(Object value) {
        if (!(value instanceof List<?> values)) {
            throw new BusinessException(2_12_002, "异步报表缺少已冻结的部门数据范围");
        }
        List<Long> result = new ArrayList<>();
        for (Object item : values) {
            if (!(item instanceof Number number) || number.longValue() <= 0) {
                throw new BusinessException(2_12_002, "异步报表部门数据范围不合法");
            }
            result.add(number.longValue());
        }
        if (new LinkedHashSet<>(result).size() != result.size()) {
            throw new BusinessException(2_12_002, "异步报表部门数据范围不能重复");
        }
        return List.copyOf(result);
    }

    private String permission(String reportType) {
        return switch (reportType) {
            case "SALARY_DETAIL", "SALARY_BANK_PAYMENT", "COST_ANALYSIS" -> "report:salary:export";
            case "HR_OVERVIEW" -> "report:hr:view";
            default -> "report:attendance:export";
        };
    }

    private String extractMonth(Map<String, Object> params) {
        Object value = params.containsKey("summaryMonth") ? params.get("summaryMonth")
                : params.get("salaryMonth");
        if (value == null) value = params.get("month");
        if (value == null) throw new BusinessException(2_12_002, "报表导出缺少统计月份");
        return String.valueOf(value);
    }

    private LocalDateTime reportEffectiveTime(Map<String, Object> params) {
        try {
            return YearMonth.parse(extractMonth(params)).atEndOfMonth().atTime(23, 59, 59);
        } catch (RuntimeException exception) {
            throw new BusinessException(2_12_002, "报表导出统计月份不合法");
        }
    }

    private void notifyResult(ReportExportTask task, String template, String status) {
        ReportNotificationGateway gateway = notificationGatewayProvider.getIfAvailable();
        if (gateway == null) return;
        try {
            gateway.send(template, task.getRequesterId(), Map.of("taskId", task.getId(), "status", status),
                    requestId(task, template));
        } catch (RuntimeException exception) {
            LOG.warn("报表导出结果通知失败，taskId={}, failureType={}",
                    task.getId(), exception.getClass().getSimpleName());
        }
    }

    private String requestId(ReportExportTask task, String suffix) {
        return UUID.nameUUIDFromBytes((task.getRequestId() + ':' + suffix)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String safeFailureMessage(RuntimeException exception) {
        String value;
        if (exception instanceof ReportExportAuthorizationException) {
            value = "导出任务创建人的权限或数据范围已失效";
        } else if (exception instanceof BusinessException) {
            value = exception.getMessage();
        } else if (exception instanceof IllegalStateException) {
            value = "报表导出依赖服务暂不可用";
        } else {
            value = "报表导出执行失败";
        }
        if (value == null || value.isBlank()) value = "报表导出执行失败";
        return value.length() > 500 ? value.substring(0, 500) : value;
    }

    private void notifyQualityAlerts(ReportExportTask task, Map<String, Object> params,
                                     List<DataQualityViolation> errors) {
        ReportNotificationGateway gateway = notificationGatewayProvider.getIfAvailable();
        if (gateway == null) return;
        String month = extractMonth(params);
        Map<String, Long> counts = errors.stream().collect(Collectors.groupingBy(
                DataQualityViolation::dataDomain, LinkedHashMap::new, Collectors.counting()));
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            try {
                gateway.sendDataQualityAlert("REPORT_DATA_QUALITY_ALERT", month, entry.getKey(),
                        Math.toIntExact(entry.getValue()), Map.of("summaryMonth", month,
                                "dataDomain", entry.getKey(), "issueCount", entry.getValue()),
                        requestId(task, "QUALITY_ALERT_" + entry.getKey()));
            } catch (RuntimeException exception) {
                LOG.warn("报表数据质量告警通知失败，taskId={}, domain={}, failureType={}",
                        task.getId(), entry.getKey(), exception.getClass().getSimpleName());
            }
        }
    }
}
