package com.flowora.hr.modules.transfer.dto;import java.util.Set;
public record AuthorizedScope(String scopeType,Set<Long> departmentIds,Set<Long> employeeIds,Long dataVersion){}
