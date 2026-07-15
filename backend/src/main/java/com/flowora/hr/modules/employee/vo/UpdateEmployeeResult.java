package com.flowora.hr.modules.employee.vo;
import java.util.Set;
public record UpdateEmployeeResult(Set<String> updatedFields,Set<String> flowRequiredFields,int version) {}
