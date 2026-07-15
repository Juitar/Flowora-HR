package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.dto.CreateReportExportCommand;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.ReportExportPolicy;
import com.flowora.hr.modules.report.service.ReportExportTaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

@Service
public class ReportExportTaskServiceImpl implements ReportExportTaskService {
    private final ReportExportTaskMapper taskMapper;
    private final ReportExportPolicy exportPolicy;
    private final ObjectMapper objectMapper;

    public ReportExportTaskServiceImpl(ReportExportTaskMapper taskMapper,
                                       ReportExportPolicy exportPolicy,
                                       ObjectMapper objectMapper) {
        this.taskMapper = taskMapper;
        this.exportPolicy = exportPolicy;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public ReportExportTask create(CreateReportExportCommand command) {
        validateCreateCommand(command);
        exportPolicy.validateReportType(command.reportType());
        exportPolicy.validateQueryParams(command.reportType(), command.queryParams());
        String queryParams = serialize(command.queryParams());
        ReportExportTask existing = findByRequestId(command.requestId());
        if (existing != null) {
            validateIdempotentPayload(existing, command, queryParams);
            return existing;
        }

        ReportExportTask task = new ReportExportTask();
        task.setId(IdWorker.getId());
        task.setReportType(command.reportType());
        task.setRequesterId(command.requesterId());
        task.setRequestId(command.requestId());
        task.setQueryParams(queryParams);
        task.setStatus("PENDING");
        task.setCreatorId(command.requesterId());
        task.setUpdaterId(command.requesterId());
        taskMapper.insertIdempotent(task);

        ReportExportTask stored = findByRequestId(command.requestId());
        if (stored == null) {
            throw new BusinessException(2_12_001, "报表导出任务创建失败");
        }
        validateIdempotentPayload(stored, command, queryParams);
        return stored;
    }

    @Override
    @Transactional
    public void begin(Long taskId, LocalDateTime startTime) {
        requireTime(startTime);
        if (taskMapper.begin(taskId, "PENDING", startTime) != 1) {
            throw new BusinessException(2_12_001, "报表导出任务不能开始执行");
        }
    }

    @Override
    @Transactional
    public void complete(Long taskId, Long fileId, LocalDateTime finishTime) {
        requireTime(finishTime);
        if (fileId == null) {
            throw new BusinessException(2_12_001, "报表导出文件不能为空");
        }
        if (taskMapper.complete(taskId, fileId, finishTime, exportPolicy.expireAt(finishTime)) != 1) {
            throw new BusinessException(2_12_001, "报表导出任务不能完成");
        }
    }

    @Override
    @Transactional
    public void fail(Long taskId, String errorCode, String errorMessage, LocalDateTime finishTime) {
        requireTime(finishTime);
        if (errorCode == null || errorCode.isBlank() || errorMessage == null || errorMessage.isBlank()) {
            throw new BusinessException(2_12_001, "报表导出失败信息不完整");
        }
        String sanitized = errorMessage.length() > 1000 ? errorMessage.substring(0, 1000) : errorMessage;
        if (taskMapper.fail(taskId, errorCode, sanitized, finishTime) != 1) {
            throw new BusinessException(2_12_001, "报表导出任务不能标记失败");
        }
    }

    @Override
    @Transactional
    public void retry(Long taskId, LocalDateTime startTime) {
        requireTime(startTime);
        if (taskMapper.retryPending(taskId) != 1) {
            throw new BusinessException(2_12_001, "只有失败的报表导出任务可以重试");
        }
    }

    @Override
    @Transactional
    public void expire(Long taskId, LocalDateTime now) {
        requireTime(now);
        if (taskMapper.expire(taskId, now) != 1) {
            throw new BusinessException(2_12_001, "报表导出任务尚未到期或状态不允许过期");
        }
    }

    private ReportExportTask findByRequestId(String requestId) {
        return taskMapper.selectOne(new LambdaQueryWrapper<ReportExportTask>()
                .eq(ReportExportTask::getRequestId, requestId));
    }

    private void validateCreateCommand(CreateReportExportCommand command) {
        if (command == null || command.requesterId() == null || command.reportType() == null
                || command.requestId() == null || command.requestId().isBlank()
                || command.requestId().length() > 64) {
            throw new BusinessException(2_12_002, "报表导出请求不完整");
        }
    }

    private String serialize(Map<String, Object> queryParams) {
        try {
            return objectMapper.writeValueAsString(queryParams == null ? Map.of() : queryParams);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(2_12_002, "报表查询参数无法序列化");
        }
    }

    private void validateIdempotentPayload(ReportExportTask existing, CreateReportExportCommand command,
                                           String queryParams) {
        if (!Objects.equals(existing.getRequesterId(), command.requesterId())
                || !Objects.equals(existing.getReportType(), command.reportType())
                || !jsonEquals(existing.getQueryParams(), queryParams)) {
            throw new BusinessException(2_12_002, "导出请求幂等键已被其他请求使用");
        }
    }

    private boolean jsonEquals(String first, String second) {
        try {
            return objectMapper.readTree(first).equals(objectMapper.readTree(second));
        } catch (JsonProcessingException exception) {
            return false;
        }
    }

    private void requireTime(LocalDateTime value) {
        if (value == null) {
            throw new BusinessException(2_12_001, "报表导出任务时间不能为空");
        }
    }
}
