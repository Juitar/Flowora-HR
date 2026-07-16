package com.flowora.hr.modules.process.mapper;

import lombok.Data;

@Data
public class ProcessStatisticsAggregateRow {
    private long total;
    private long runningCount;
    private long approvedCount;
    private long rejectedCount;
    private long cancelledCount;
    private long terminatedCount;
}
