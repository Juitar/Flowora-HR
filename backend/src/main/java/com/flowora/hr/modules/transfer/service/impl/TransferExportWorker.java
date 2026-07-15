package com.flowora.hr.modules.transfer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.transfer.dto.TransferExportSnapshot;
import com.flowora.hr.modules.transfer.dto.TransferListQuery;
import com.flowora.hr.modules.transfer.entity.TransferExportTask;
import com.flowora.hr.modules.transfer.integration.TransferAttachmentGateway;
import com.flowora.hr.modules.transfer.mapper.TransferExportTaskMapper;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.service.TransferExportWriter;
import com.flowora.hr.modules.transfer.vo.TransferListItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TransferExportWorker {
    private static final int PAGE_SIZE = 200;

    private final TransferExportTaskMapper taskMapper;
    private final ObjectProvider<TransferExportWorker> self;
    private final ObjectProvider<TransferApplicationService> applicationService;
    private final TransferExportWriter exportWriter;
    private final TransferAttachmentGateway attachments;
    private final ObjectMapper objectMapper;

    @Async
    public void export(Long taskPk, TransferExportSnapshot snapshot) {
        TransferExportTask task = taskMapper.selectById(taskPk);
        if (task == null || !"PENDING".equals(task.getStatus())) return;
        task.setStatus("PROCESSING");
        taskMapper.updateById(task);
        try {
            List<TransferListItemVO> records = snapshot.frozen()
                    ? snapshot.records()
                    : loadCurrentRecords(snapshot.query());
            byte[] content = exportWriter.write(records);
            Long attachmentId = attachments.storeExport(task.getFileName(), content, task.getId(),
                    task.getOperatorId(), task.getRequestId());
            task.setTotalCount(records.size());
            task.setAttachmentId(attachmentId);
            task.setStatus("SUCCESS");
            taskMapper.updateById(task);
        } catch (RuntimeException ex) {
            task.setStatus("FAILED");
            task.setErrorCode("EXPORT_FAILED");
            task.setErrorMessage("导出失败，请稍后重试");
            taskMapper.updateById(task);
        }
    }

    public void export(Long taskPk, TransferListQuery query) {
        export(taskPk, new TransferExportSnapshot(query, List.of(), false));
    }

    @Scheduled(fixedDelayString = "${transfer.jobs.export-retry-delay-ms:60000}")
    public void recoverStaleProcessingTasks() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(30);
        var stale = taskMapper.selectList(new LambdaQueryWrapper<TransferExportTask>()
                .eq(TransferExportTask::getStatus, "PROCESSING")
                .lt(TransferExportTask::getUpdateTime, cutoff));
        for (TransferExportTask task : stale) {
            try {
                TransferExportSnapshot snapshot = readSnapshot(task.getQueryJson());
                task.setStatus("PENDING");
                task.setErrorCode(null);
                task.setErrorMessage(null);
                taskMapper.updateById(task);
                self.getObject().export(task.getId(), snapshot);
            } catch (Exception ex) {
                task.setStatus("FAILED");
                task.setErrorCode("EXPORT_RETRY_FAILED");
                task.setErrorMessage("导出任务缺少安全快照，请重新提交");
                taskMapper.updateById(task);
            }
        }
    }

    private TransferExportSnapshot readSnapshot(String json) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        if (!root.isObject() || !root.path("frozen").asBoolean(false)) {
            throw new IllegalArgumentException("export snapshot is not frozen");
        }
        return objectMapper.treeToValue(root, TransferExportSnapshot.class);
    }

    private List<TransferListItemVO> loadCurrentRecords(TransferListQuery original) {
        List<TransferListItemVO> records = new ArrayList<>();
        long page = 1;
        long total;
        do {
            var result = applicationService.getObject().page(new TransferListQuery(
                    original.type(), original.status(), page, PAGE_SIZE,
                    original.sortField(), original.sortOrder()));
            records.addAll(result.getRecords());
            total = result.getTotal();
            page++;
        } while (records.size() < total && !records.isEmpty());
        return records;
    }
}
