package com.flowora.hr.modules.organization.vo;

import java.util.List;

public record MergePreviewVO(
        DepartmentSummary sourceDept,
        DepartmentSummary targetDept,
        int affectedEmployeeCount,
        int childDeptCount,
        List<String> warnings
) {
    public record DepartmentSummary(Long id, String name) {
    }
}
