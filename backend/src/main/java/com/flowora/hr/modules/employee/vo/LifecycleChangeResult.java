package com.flowora.hr.modules.employee.vo;
import java.util.Set;
public record LifecycleChangeResult(Long employeeId,String employmentStatus,int relationVersion,int workInfoVersion,
 String organizationVersion,Set<Long> affectedDepartmentIds,String processId,String requestId) {}
