package com.flowora.hr.modules.organization.vo;

import java.util.ArrayList;
import java.util.List;

public record OrganizationNodeVO(
        Long nodeId,
        String nodeType,
        Long businessId,
        Long parentNodeId,
        String name,
        String departmentCode,
        Long managerEmployeeId,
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
