package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;

public interface SalaryApprovalEventConsumer {
    void consume(SalaryApprovalCompletedEvent event);
}
