package com.flowora.hr.modules.employee.vo;
import java.util.List;
public record EmployeePageVO(long total,long page,long pageSize,List<EmployeeListItemVO> records,FieldPermissionsVO fieldPermissions) {}
