package com.flowora.hr.modules.organization.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationApprovalQueryServiceImpl implements OrganizationApprovalQueryService {
    private final DepartmentMapper departments;

    public OrganizationApprovalQueryServiceImpl(DepartmentMapper departments) {
        this.departments = departments;
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentManagerRef departmentManager(Long departmentId) {
        Department department = departmentId == null ? null : departments.selectById(departmentId);
        if (department == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "审批部门不存在");
        }
        return new DepartmentManagerRef(department.getId(), department.getManagerId());
    }
}
