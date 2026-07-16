package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;

public record MergePreviewVO(
        DepartmentSummary sourceDept,
        DepartmentSummary targetDept,
        int affectedEmployeeCount,
        int childDeptCount,
        List<String> warnings
) {
    public record DepartmentSummary(@JsonSerialize(using = ToStringSerializer.class) Long id, String name) {
    }
}
