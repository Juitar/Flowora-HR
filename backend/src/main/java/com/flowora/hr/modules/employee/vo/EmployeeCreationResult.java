package com.flowora.hr.modules.employee.vo;
import java.util.Set;
public record EmployeeCreationResult(Long id,String employeeNo,int version,int relationVersion,String organizationVersion,
 Set<Long> affectedDepartmentIds,String requestId,boolean replayed) {}
