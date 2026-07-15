package com.flowora.hr.modules.organization.vo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record DepartmentVO(
        Long id,
        String name,
        String code,
        Long parentId,
        String parentName,
        String deptPath,
        Integer level,
        Long managerId,
        String managerName,
        Integer sortOrder,
        String description,
        long employeeCount,
        LocalDateTime createTime,
        LocalDateTime updateTime,
        List<DepartmentVO> children
) {
    public DepartmentVO withChildren(List<DepartmentVO> value) {
        return new DepartmentVO(id, name, code, parentId, parentName, deptPath, level, managerId,
                managerName, sortOrder, description, employeeCount, createTime, updateTime, value);
    }

    public static List<DepartmentVO> emptyChildren() {
        return new ArrayList<>();
    }
}
