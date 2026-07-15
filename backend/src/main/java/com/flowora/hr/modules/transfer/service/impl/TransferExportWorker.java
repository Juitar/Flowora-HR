package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.modules.transfer.entity.TransferExportTask;
import com.flowora.hr.modules.transfer.mapper.TransferExportTaskMapper;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.service.TransferExportWriter;
import com.flowora.hr.modules.transfer.dto.TransferListQuery;
import com.flowora.hr.modules.transfer.integration.TransferAttachmentGateway;
import com.flowora.hr.modules.transfer.vo.TransferListItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TransferExportWorker {
    private static final int PAGE_SIZE = 200;

    private final TransferExportTaskMapper taskMapper;
    /**
     * Resolve the application service only when the asynchronous export starts.
     * This prevents the worker and the application service from forming a
     * constructor-time circular dependency during Spring startup.
     */
    private final ObjectProvider<TransferApplicationService> applicationService;
    private final TransferExportWriter exportWriter;
    private final TransferAttachmentGateway attachments;

    @Async
    public void export(Long taskPk, TransferListQuery original) {
        TransferExportTask task = taskMapper.selectById(taskPk);
        if (task == null || !"PENDING".equals(task.getStatus())) return;
        task.setStatus("PROCESSING");
        taskMapper.updateById(task);
        List<TransferListItemVO> records = new ArrayList<>();
        try {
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

            byte[] content = exportWriter.write(records);
Long attachmentId = attachments.storeExport(task.getFileName(), content, task.getId(), task.getOperatorId(), task.getRequestId());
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
}
