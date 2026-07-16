package com.flowora.hr.modules.employee.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.util.Set;

public record ManagedDepartmentScopeVO(boolean all,
                                      @JsonSerialize(contentUsing = ToStringSerializer.class) Set<Long> departmentIds) {
}
