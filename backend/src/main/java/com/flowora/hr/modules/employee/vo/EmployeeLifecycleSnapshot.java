package com.flowora.hr.modules.employee.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeLifecycleSnapshot(Long employeeId, String employeeNo, Integer status, Integer employeeVersion,
                                        Long departmentId, Long positionId, String jobLevel, Long directReportId,
                                        String workLocation, Integer workInfoVersion, Integer relationVersion,
                                        LocalDate hireDate, BigDecimal baseSalary, String phone, String email) {}
