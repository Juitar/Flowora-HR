package com.flowora.hr.modules.employee.integration;
public interface EmployeeAccessGateway { EmployeeAccessContext resolve(String permissionCode,Long targetEmployeeId); }
