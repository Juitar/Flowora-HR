package com.flowora.hr.modules.process.mapper;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ProcessStatisticsTrendRow {
    private LocalDate statisticDate;
    private long submittedInstances;
    private long handledTasks;
    private long approvedTasks;
    private long rejectedTasks;
    private long cancelledTasks;
}
