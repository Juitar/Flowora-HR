package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.modules.transfer.entity.TransferExportTask;
import com.flowora.hr.modules.transfer.mapper.TransferExportTaskMapper;
import com.flowora.hr.modules.transfer.service.TransferExportAccessQueryService;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class TransferExportAccessQueryServiceImpl implements TransferExportAccessQueryService {
    private final TransferExportTaskMapper tasks;

    public TransferExportAccessQueryServiceImpl(TransferExportTaskMapper tasks) {
        this.tasks = tasks;
    }

    @Override
    public boolean isOwnedBy(Long taskPk, Long operatorUserId) {
        if (taskPk == null || operatorUserId == null) return false;
        TransferExportTask task = tasks.selectById(taskPk);
        return task != null && Objects.equals(task.getOperatorId(), operatorUserId);
    }
}
