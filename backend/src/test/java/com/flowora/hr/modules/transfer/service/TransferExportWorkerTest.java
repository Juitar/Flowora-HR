package com.flowora.hr.modules.transfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.transfer.dto.TransferListQuery;
import com.flowora.hr.modules.transfer.entity.TransferExportTask;
import com.flowora.hr.modules.transfer.integration.TransferAttachmentGateway;
import com.flowora.hr.modules.transfer.mapper.TransferExportTaskMapper;
import com.flowora.hr.modules.transfer.service.impl.TransferExportWorker;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransferExportWorkerTest {
    @Test
    void exportsUsingTheCurrentPageResultBeanAccessors() {
        TransferExportTaskMapper taskMapper = mock(TransferExportTaskMapper.class);
        TransferApplicationService applicationService = mock(TransferApplicationService.class);
        @SuppressWarnings("unchecked") ObjectProvider<TransferApplicationService> provider = mock(ObjectProvider.class);
        TransferExportWriter writer = mock(TransferExportWriter.class);
        TransferAttachmentGateway attachments = mock(TransferAttachmentGateway.class);
        TransferExportTask task = new TransferExportTask();
        task.setStatus("PENDING");
        task.setId(1L);
        task.setOperatorId(7L);
        task.setFileName("transfer.xlsx");
        task.setRequestId("export-1");

        when(taskMapper.selectById(1L)).thenReturn(task);
        when(provider.getObject()).thenReturn(applicationService);
        when(applicationService.page(any())).thenReturn(new PageResult<>(0, 1, 200, List.of()));
        when(writer.write(List.of())).thenReturn(new byte[] {1});
        when(attachments.storeExport("transfer.xlsx", new byte[] {1}, 1L, 7L, "export-1")).thenReturn(99L);

        new TransferExportWorker(taskMapper, mock(ObjectProvider.class), provider, writer, attachments, new ObjectMapper())
                .export(1L, new TransferListQuery(null, null, 1, 20, "updateTime", "DESC"));

        assertEquals("SUCCESS", task.getStatus());
        assertEquals(0, task.getTotalCount());
        assertEquals(99L, task.getAttachmentId());
        verify(taskMapper, times(2)).updateById(task);
    }

    @Test
    void requeuesStaleProcessingTaskAfterWorkerCrash() {
        TransferExportTaskMapper taskMapper = mock(TransferExportTaskMapper.class);
        TransferExportTask task = new TransferExportTask();
        task.setId(2L);
        task.setStatus("PROCESSING");
        task.setUpdateTime(java.time.LocalDateTime.now().minusHours(1));
        task.setQueryJson("{\"query\":{\"type\":null,\"status\":null,\"page\":1,\"pageSize\":20,\"sortField\":\"updateTime\",\"sortOrder\":\"DESC\"},\"records\":[],\"frozen\":true}");
        when(taskMapper.selectList(any())).thenReturn(List.of(task));

        @SuppressWarnings("unchecked") ObjectProvider<TransferExportWorker> self = mock(ObjectProvider.class);
        TransferExportWorker worker = new TransferExportWorker(taskMapper, self, mock(ObjectProvider.class),
                mock(TransferExportWriter.class), mock(TransferAttachmentGateway.class), new ObjectMapper());
        when(self.getObject()).thenReturn(worker);
        worker.recoverStaleProcessingTasks();

        assertEquals("PENDING", task.getStatus());
        verify(taskMapper).updateById(task);
    }
}
