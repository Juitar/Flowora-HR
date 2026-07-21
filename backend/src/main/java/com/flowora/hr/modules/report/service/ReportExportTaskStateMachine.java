package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ReportExportTaskStateMachine {
    private static final Map<String, Map<String, String>> TRANSITIONS = Map.of(
            "PENDING", Map.of("START", "RUNNING"),
            "RUNNING", Map.of("SUCCEED", "SUCCESS", "FAIL", "FAILED"),
            "FAILED", Map.of("RETRY", "RUNNING"),
            "SUCCESS", Map.of("EXPIRE", "EXPIRED"),
            "EXPIRED", Map.of()
    );

    public String transition(String currentStatus, String event) {
        String target = TRANSITIONS.getOrDefault(currentStatus, Map.of()).get(event);
        if (target == null) {
            throw new BusinessException(2_12_001, "报表导出任务状态不允许当前操作");
        }
        return target;
    }
}
