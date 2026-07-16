package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.modules.transfer.entity.TransferExportTask;
import com.flowora.hr.modules.transfer.mapper.TransferExportTaskMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransferExportAccessQueryServiceImplTests {
    @Test
    void checksThePersistedExportTaskOperator() {
        TransferExportTaskMapper tasks = mock(TransferExportTaskMapper.class);
        TransferExportTask task = new TransferExportTask();
        task.setId(1L);
        task.setOperatorId(10L);
        when(tasks.selectById(1L)).thenReturn(task);
        TransferExportAccessQueryServiceImpl service = new TransferExportAccessQueryServiceImpl(tasks);

        assertThat(service.isOwnedBy(1L, 10L)).isTrue();
        assertThat(service.isOwnedBy(1L, 11L)).isFalse();
        assertThat(service.isOwnedBy(null, 10L)).isFalse();
    }
}
