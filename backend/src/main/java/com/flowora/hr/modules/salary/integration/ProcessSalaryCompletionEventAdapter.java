package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.event.ProcessCallbackCompletedEvent;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;
import com.flowora.hr.modules.salary.service.SalaryApprovalEventConsumer;
import org.springframework.stereotype.Component;

/** Converts the process module's standard completion envelope at the salary boundary. */
@Component
public class ProcessSalaryCompletionEventAdapter {
    private final SalaryApprovalEventConsumer consumer;

    public ProcessSalaryCompletionEventAdapter(SalaryApprovalEventConsumer consumer) {
        this.consumer = consumer;
    }

    public void consume(ProcessCallbackCompletedEvent event) {
        validate(event);
        consumer.consume(SalaryApprovalCompletedEvent.builder()
                .eventId(event.eventId()).processInstanceId(event.processInstanceId())
                .processType(event.processType()).businessModule(event.businessModule())
                .batchId(event.businessId()).businessCode(event.businessCode()).result(event.result())
                .reason(event.reason()).callbackKey(event.callbackKey()).occurredAt(event.occurredAt()).build());
    }

    private void validate(ProcessCallbackCompletedEvent event) {
        if (event == null || !"SALARY_BATCH_APPROVAL".equals(event.processType())
                || !"SALARY".equals(event.businessModule())
                || !"salaryBatchCallback".equals(event.callbackKey())) {
            throw new BusinessException(2_08_001, "薪资审批完成事件不合法");
        }
    }
}
