package com.flowora.hr.modules.process.vo;

import java.time.LocalDate;

public record ProcessTrendPointVO(
        LocalDate date,
        long submittedInstances,
        long handledTasks,
        long approvedTasks,
        long rejectedTasks,
        long cancelledTasks
) {
}
