package com.flowora.hr.modules.employee.integration;
public interface EmployeeExternalGateway {
 void updateAccountPhone(Long employeeId,String phone,String requestId);
 Long storeImportSource(String fileName,byte[] content);
 Long storeResult(String fileName,byte[] content);
 void audit(String operation,Long employeeId,String detail);
 void publishEvent(String eventType,String payload);
}
