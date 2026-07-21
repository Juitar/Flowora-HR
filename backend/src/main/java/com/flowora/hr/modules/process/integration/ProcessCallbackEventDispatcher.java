package com.flowora.hr.modules.process.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.attendance.integration.ProcessAttendanceCompletionEventAdapter;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.salary.integration.ProcessSalaryCompletionEventAdapter;
import org.springframework.stereotype.Component;

@Component
public class ProcessCallbackEventDispatcher {
    private final ObjectMapper objectMapper;
    private final ProcessAttendanceCompletionEventAdapter attendanceAdapter;
    private final ProcessSalaryCompletionEventAdapter salaryAdapter;
    private final ProcessTransferCompletionEventAdapter transferAdapter;

    public ProcessCallbackEventDispatcher(ObjectMapper objectMapper,
                                          ProcessAttendanceCompletionEventAdapter attendanceAdapter,
                                          ProcessSalaryCompletionEventAdapter salaryAdapter,
                                          ProcessTransferCompletionEventAdapter transferAdapter) {
        this.objectMapper = objectMapper;
        this.attendanceAdapter = attendanceAdapter;
        this.salaryAdapter = salaryAdapter;
        this.transferAdapter = transferAdapter;
    }

    public void dispatch(String payloadJson) {
        ProcessCallbackCompletedEvent event = deserialize(payloadJson);
        switch (event.businessModule()) {
            case "ATTENDANCE" -> attendanceAdapter.consume(event);
            case "SALARY" -> salaryAdapter.consume(event);
            case "EMP_FLOW" -> transferAdapter.consume(event);
            default -> throw new IllegalArgumentException("审批完成事件业务模块不支持: " + event.businessModule());
        }
    }

    private ProcessCallbackCompletedEvent deserialize(String payloadJson) {
        try {
            return objectMapper.readValue(payloadJson, ProcessCallbackCompletedEvent.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("审批完成事件载荷无法解析", exception);
        }
    }
}
