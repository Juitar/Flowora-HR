package com.flowora.hr.modules.organization.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.ArrayList;
import java.util.List;

public record OrganizationNodeVO(
        @JsonSerialize(using = ToStringSerializer.class) Long nodeId,
        String nodeType,
        @JsonSerialize(using = ToStringSerializer.class) Long businessId,
        @JsonSerialize(using = ToStringSerializer.class) Long parentNodeId,
        String name,
        String departmentCode,
        @JsonSerialize(using = ToStringSerializer.class) Long managerEmployeeId,
        String managerName,
        String employeeNo,
        String positionName,
        String jobLevel,
        String employeeStatus,
        boolean departmentManager,
        Integer sortOrder,
        Integer nodeLevel,
        Integer departmentLevel,
        boolean hasChildren,
        int childDepartmentCount,
        int directEmployeeCount,
        int totalEmployeeCount,
        List<OrganizationNodeVO> children
) {
    public OrganizationNodeVO withChildren(List<OrganizationNodeVO> value) {
        return new OrganizationNodeVO(nodeId, nodeType, businessId, parentNodeId, name, departmentCode,
                managerEmployeeId, managerName, employeeNo, positionName, jobLevel, employeeStatus,
                departmentManager, sortOrder, nodeLevel, departmentLevel, hasChildren || !value.isEmpty(),
                childDepartmentCount, directEmployeeCount, totalEmployeeCount, value);
    }

    public static List<OrganizationNodeVO> emptyChildren() {
        return new ArrayList<>();
    }
}
