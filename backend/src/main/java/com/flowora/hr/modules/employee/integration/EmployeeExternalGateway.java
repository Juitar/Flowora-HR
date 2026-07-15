package com.flowora.hr.modules.employee.integration;
public interface EmployeeExternalGateway {
 void updateAccountPhone(Long employeeId,String phone,String requestId);
 Long storeImportSource(String fileName,byte[] content,Long taskId,Long operatorId,String requestId);
 Long storeResult(String fileName,byte[] content,Long taskId,Long operatorId,String requestId,String businessType);
 void audit(String operation,Long employeeId,String detail);
 void publishEvent(String eventId,String eventType,String payload);
}
