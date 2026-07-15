package com.flowora.hr.modules.employee.integration;
import java.util.Set;
public record EmployeeAccessContext(boolean allowed,boolean all,Long selfEmployeeId,Set<Long> departmentIds,
 Set<String> viewableFields,Set<String> editableFields,boolean sensitiveView,boolean sensitiveEdit,Long operatorId) {}
