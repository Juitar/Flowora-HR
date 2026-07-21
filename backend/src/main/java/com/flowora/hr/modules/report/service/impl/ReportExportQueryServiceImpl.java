package com.flowora.hr.modules.report.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.vo.ReportExportTaskView;
import com.flowora.hr.modules.report.entity.ReportExportTask;
import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import com.flowora.hr.modules.report.service.ReportExportQueryService;
import org.springframework.stereotype.Service;

@Service
public class ReportExportQueryServiceImpl implements ReportExportQueryService {
    private final ReportExportTaskMapper mapper;

    public ReportExportQueryServiceImpl(ReportExportTaskMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public ReportExportTaskView get(Long taskId) {
        ReportExportTask task = mapper.selectById(taskId);
        if (task == null) throw new BusinessException(2_12_001, "报表导出任务不存在");
        return new ReportExportTaskView(task.getId(), task.getReportType(), task.getStatus(), task.getFileId(),
                task.getErrorCode(), task.getErrorMessage(), task.getStartTime(), task.getFinishTime(),
                task.getExpireTime(), task.getCreateTime());
    }

    @Override
    public boolean isOwnedBy(Long taskId, Long requesterId) {
        if (taskId == null || requesterId == null) return false;
        ReportExportTask task = mapper.selectById(taskId);
        return task != null && requesterId.equals(task.getRequesterId());
    }
}
