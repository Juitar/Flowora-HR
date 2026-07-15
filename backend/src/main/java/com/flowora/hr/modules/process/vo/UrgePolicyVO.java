package com.flowora.hr.modules.process.vo;

import java.time.LocalDateTime;

public record UrgePolicyVO(
        long usedTimes,
        int maxTimes,
        LocalDateTime lastUrgedAt,
        LocalDateTime nextUrgeAt
) {
}
