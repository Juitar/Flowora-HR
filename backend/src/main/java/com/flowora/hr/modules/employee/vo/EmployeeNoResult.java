package com.flowora.hr.modules.employee.vo;
import java.time.LocalDateTime;
public record EmployeeNoResult(String employeeNo,String reservationId,String status,LocalDateTime expiresAt,String requestId,boolean replayed) {}
