package com.flowora.hr.modules.employee.vo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
public record EmployeeTaskVO(String taskId,String status,int total,int successCount,int failureCount,@JsonSerialize(using = ToStringSerializer.class) Long attachmentId,String fileName,String message) {}
