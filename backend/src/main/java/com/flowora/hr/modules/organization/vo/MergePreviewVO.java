package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;

public record MergePreviewVO(
        DepartmentSummary sourceDept,
        DepartmentSummary targetDept,
        int affectedEmployeeCount,
        int childDeptCount,
        List<String> warnings,
        List<AffectedEmployee> affectedEmployees
) {
    public record DepartmentSummary(@JsonSerialize(using = ToStringSerializer.class) Long id, String name) {
    }

    public record AffectedEmployee(
            @JsonSerialize(using = ToStringSerializer.class) Long employeeId,
            String employeeNo,
            String name,
            @JsonSerialize(using = ToStringSerializer.class) Long sourcePositionId,
            String sourcePositionName,
            String jobLevel
    ) {
    }
}
