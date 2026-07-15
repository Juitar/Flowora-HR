package com.flowora.hr.modules.process.dto;

import java.util.Map;

/** Trusted module-to-module command for creating a process instance. */
public record StartProcessCommand(
        String processType,
        String businessModule,
        Long businessId,
        String businessCode,
        String title,
        String callbackKey,
        Map<String, Object> variables,
        String requestId,
        Integer submitRound,
        ProcessRoutingContext routingContext
) {
}
