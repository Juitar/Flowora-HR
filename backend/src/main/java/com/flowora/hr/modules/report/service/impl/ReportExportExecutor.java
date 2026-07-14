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
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import com.flowora.hr.modules.report.service.ReportExportDataProvider;
import com.flowora.hr.modules.report.service.ReportExportPolicy;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import com.flowora.hr.modules.report.service.XlsxReportWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ReportExportExecutor {
    private static final Logger LOG = LoggerFactory.getLogger(ReportExportExecutor.class);
    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportExportTaskMapper taskMapper;
    private final ReportExportTaskService taskService;
    private final List<ReportExportDataProvider> dataProviders;
    private final ObjectProvider<ReportFileGateway> fileGatewayProvider;
    private final ObjectProvider<ReportNotificationGateway> notificationGatewayProvider;
    private final ReportDataQualityIssueService qualityIssueService;
    private final XlsxReportWriter xlsxWriter;
    private final ObjectMapper objectMapper;

    public ReportExportExecutor(ReportExportTaskMapper taskMapper, ReportExportTaskService taskService,
                                List<ReportExportDataProvider> dataProviders,
                                ObjectProvider<ReportFileGateway> fileGatewayProvider,
                                ObjectProvider<ReportNotificationGateway> notificationGatewayProvider,
                                ReportDataQualityIssueService qualityIssueService,
                                XlsxReportWriter xlsxWriter, ObjectMapper objectMapper) {
        this.taskMapper = taskMapper;
        this.taskService = taskService;
        this.dataProviders = dataProviders;
        this.fileGatewayProvider = fileGatewayProvider;
        this.notificationGatewayProvider = notificationGatewayProvider;
        this.qualityIssueService = qualityIssueService;
        this.xlsxWriter = xlsxWriter;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${flowora.report.export-poll-ms:5000}")
    public void executePending() {
        List<ReportExportTask> pending = taskMapper.selectList(new LambdaQueryWrapper<ReportExportTask>()
                .eq(ReportExportTask::getStatus, "PENDING")
                .orderByAsc(ReportExportTask::getCreateTime)
                .last("LIMIT 10"));
        for (ReportExportTask task : pending) {
            LocalDateTime now = LocalDateTime.now();
            if (taskMapper.begin(task.getId(), "PENDING", now) != 1) continue;
            task.setStatus("RUNNING");
            task.setStartTime(now);
            executeClaimed(task);
        }
    }

    public void executeClaimed(ReportExportTask task) {
        try {
            ReportExportDataProvider provider = dataProviders.stream()
                    .filter(candidate -> candidate.supports(task.getReportType())).findFirst()
                    .orElseThrow(() -> new BusinessException(2_12_002, "报表类型尚未装配数据提供器"));
            Map<String, Object> params = deserialize(task.getQueryParams());
            ReportExportPayload payload = provider.load(task, params);
            List<DataQualityViolation> errors = payload.qualityViolations().stream()
                    .filter(item -> "ERROR".equals(item.severity())).toList();
            synchronizeQualityIssues(task, params, errors);
            if (!errors.isEmpty()) {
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
            try {
                taskService.fail(task.getId(), "REPORT_EXPORT_FAILED", sanitized(exception), LocalDateTime.now());
            } catch (RuntimeException statusException) {
                exception.addSuppressed(statusException);
            }
            notifyResult(task, "REPORT_EXPORT_FAILED", "REPORT_EXPORT_FAILED");
            LOG.warn("报表导出任务执行失败，taskId={}", task.getId(), exception);
        }
    }

    private void synchronizeQualityIssues(ReportExportTask task, Map<String, Object> params,
                                          List<DataQualityViolation> errors) {
        Map<String, List<DataQualityViolation>> grouped = errors.stream().collect(Collectors.groupingBy(
                item -> item.dataDomain() + '|' + item.sourceType() + '|' + item.sourceId(),
                LinkedHashMap::new, Collectors.toList()));
        String summaryMonth = extractMonth(params);
        for (List<DataQualityViolation> violations : grouped.values()) {
            DataQualityViolation first = violations.getFirst();
            qualityIssueService.synchronizeSource(summaryMonth, first.dataDomain(), first.sourceType(),
                    first.sourceId(), violations, LocalDateTime.now(), task.getRequesterId());
        }
    }

    private Map<String, Object> deserialize(String value) {
        try {
            return objectMapper.readValue(value, new TypeReference<>() { });
        } catch (Exception exception) {
            throw new BusinessException(2_12_002, "报表导出查询参数快照损坏");
        }
    }

    private String extractMonth(Map<String, Object> params) {
        Object value = params.containsKey("summaryMonth") ? params.get("summaryMonth")
                : params.get("salaryMonth");
        if (value == null) value = params.get("month");
        if (value == null) throw new BusinessException(2_12_002, "报表导出缺少统计月份");
        return String.valueOf(value);
    }

    private void notifyResult(ReportExportTask task, String template, String status) {
        ReportNotificationGateway gateway = notificationGatewayProvider.getIfAvailable();
        if (gateway == null) return;
        try {
            gateway.send(template, task.getRequesterId(), Map.of("taskId", task.getId(), "status", status),
                    requestId(task, template));
        } catch (RuntimeException exception) {
            LOG.warn("报表导出结果通知失败，taskId={}", task.getId(), exception);
        }
    }

    private String requestId(ReportExportTask task, String suffix) {
        return UUID.nameUUIDFromBytes((task.getRequestId() + ':' + suffix)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String sanitized(RuntimeException exception) {
        String value = exception.getMessage();
        if (value == null || value.isBlank()) value = "报表导出执行失败";
        return value.length() > 500 ? value.substring(0, 500) : value;
    }
}
