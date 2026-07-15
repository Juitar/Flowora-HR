package com.flowora.hr.modules.salary.service;

import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;

public interface SalaryApprovalEventHandler {
    SalaryBatch handle(SalaryApprovalCompletedEvent event);
}
