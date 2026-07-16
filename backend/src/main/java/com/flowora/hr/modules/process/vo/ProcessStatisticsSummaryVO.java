package com.flowora.hr.modules.process.vo;

import java.time.LocalDate;
import java.util.List;

public record ProcessStatisticsSummaryVO(
        int periodDays,
        LocalDate fromDate,
        LocalDate toDate,
        long pendingTaskCount,
        long handledTaskCount,
        long submittedInstanceCount,
        long completedInstanceCount,
        List<ProcessStatusCountVO> handledTaskStatusCounts,
        List<ProcessStatusCountVO> submittedInstanceStatusCounts,
        List<ProcessCategoryCountVO> pendingByProcessType,
        List<ProcessCategoryCountVO> submittedByProcessType
) {
}
