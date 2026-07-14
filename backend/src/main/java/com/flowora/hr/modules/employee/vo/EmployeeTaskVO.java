package com.flowora.hr.modules.employee.vo;
public record EmployeeTaskVO(String taskId,String status,int total,int successCount,int failureCount,Long attachmentId,String fileName,String message) {}
