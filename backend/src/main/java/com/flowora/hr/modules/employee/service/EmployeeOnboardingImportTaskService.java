package com.flowora.hr.modules.employee.service;

import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import org.springframework.web.multipart.MultipartFile;

public interface EmployeeOnboardingImportTaskService {
    record Handle(Long id, String taskId, String requestId, Long operatorId) {}
    Handle create(MultipartFile file, Long operatorId);
    EmployeeTaskVO task(String taskId, Long operatorId, boolean all);
    boolean isOwnedBy(Long taskId, Long operatorId);
    void complete(Handle handle, int total, int success, int failure, byte[] result, String failureSummary);
    void fail(Handle handle, String message);
}
