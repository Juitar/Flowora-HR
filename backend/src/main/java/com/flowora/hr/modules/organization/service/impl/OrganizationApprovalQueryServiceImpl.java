package com.flowora.hr.modules.organization.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OrganizationApprovalQueryServiceImpl implements OrganizationApprovalQueryService {
    private static final String HUMAN_RESOURCES_DEPARTMENT_CODE = "05";
    private final DepartmentMapper departments;

    public OrganizationApprovalQueryServiceImpl(DepartmentMapper departments) {
        this.departments = departments;
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentManagerRef departmentManager(Long departmentId) {
        Department department = departmentId == null ? null : departments.selectById(departmentId);
        return managerRef(department);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentManagerRef departmentManagerByCode(String departmentCode) {
        Department department = departmentCode == null || departmentCode.isBlank() ? null
                : departments.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Department>()
                .eq(Department::getCode, departmentCode.trim().toUpperCase()));
        return managerRef(department);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentManagerRef> departmentManagerHierarchy(Long departmentId) {
        Department current = departmentId == null ? null : departments.selectById(departmentId);
        if (current == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "审批部门不存在");
        }
        List<DepartmentManagerRef> hierarchy = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current.getId())) {
            hierarchy.add(managerRef(current));
            current = current.getParentId() == null ? null : departments.selectById(current.getParentId());
        }
        return List.copyOf(hierarchy);
    }

    public DepartmentManagerRef humanResourcesManager() {
        return departmentManagerByCode(HUMAN_RESOURCES_DEPARTMENT_CODE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentManagerRef> departmentManagerHierarchy(Long departmentId) {
        Department current = departmentId == null ? null : departments.selectById(departmentId);
        if (current == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "审批部门不存在");
        }
        List<DepartmentManagerRef> hierarchy = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        while (current != null && visited.add(current.getId())) {
            hierarchy.add(managerRef(current));
            current = current.getParentId() == null ? null : departments.selectById(current.getParentId());
        }
        return List.copyOf(hierarchy);
    }

    private DepartmentManagerRef managerRef(Department department) {
        if (department == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "审批部门不存在");
        }
        return new DepartmentManagerRef(department.getId(), department.getManagerId());
    }
}
