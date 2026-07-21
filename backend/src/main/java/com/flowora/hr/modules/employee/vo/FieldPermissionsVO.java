package com.flowora.hr.modules.employee.vo;
import java.util.Set;
public record FieldPermissionsVO(Set<String> viewableFields,Set<String> editableFields,Set<String> readonlyFields,Set<String> flowRequiredFields) {}
