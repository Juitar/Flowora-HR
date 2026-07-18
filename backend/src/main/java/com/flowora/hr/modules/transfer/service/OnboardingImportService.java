package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import org.springframework.web.multipart.MultipartFile;

public interface OnboardingImportService {
    EmployeeTaskVO create(MultipartFile file);
    EmployeeTaskVO task(String taskId);
}
