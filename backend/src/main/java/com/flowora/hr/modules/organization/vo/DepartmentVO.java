package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record DepartmentVO(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String name,
        String code,
        @JsonSerialize(using = ToStringSerializer.class) Long parentId,
        String parentName,
        String deptPath,
        Integer level,
        @JsonSerialize(using = ToStringSerializer.class) Long managerId,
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
