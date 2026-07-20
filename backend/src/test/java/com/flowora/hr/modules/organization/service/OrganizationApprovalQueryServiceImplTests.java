package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationApprovalQueryServiceImpl;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrganizationApprovalQueryServiceImplTests {
    @Test
    void returnsDepartmentManagerReference() {
        DepartmentMapper departments = mock(DepartmentMapper.class);
        Department department = new Department();
        department.setId(20L);
        department.setManagerId(3001L);
        when(departments.selectById(20L)).thenReturn(department);

        assertThat(new OrganizationApprovalQueryServiceImpl(departments).departmentManager(20L))
                .isEqualTo(new OrganizationApprovalQueryService.DepartmentManagerRef(20L, 3001L));
    }

    @Test
    void rejectsMissingDepartment() {
        DepartmentMapper departments = mock(DepartmentMapper.class);

        assertThatThrownBy(() -> new OrganizationApprovalQueryServiceImpl(departments).departmentManager(20L))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void returnsManagerHierarchyFromDepartmentToRoot() {
        DepartmentMapper departments = mock(DepartmentMapper.class);
        Department child = department(20L, 10L, null);
        Department parent = department(10L, null, 3001L);
        when(departments.selectById(20L)).thenReturn(child);
        when(departments.selectById(10L)).thenReturn(parent);

        assertThat(new OrganizationApprovalQueryServiceImpl(departments).departmentManagerHierarchy(20L))
                .containsExactly(new OrganizationApprovalQueryService.DepartmentManagerRef(20L, null),
                        new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 3001L));
    }

    @Test
    void resolvesTheHumanResourcesManagerUsingTheCurrentTwoDigitDepartmentCode() {
        DepartmentMapper departments = mock(DepartmentMapper.class);
        Department humanResources = new Department();
        humanResources.setId(5L);
        humanResources.setManagerId(501L);
        when(departments.selectOne(any())).thenReturn(humanResources);

        assertThat(new OrganizationApprovalQueryServiceImpl(departments).humanResourcesManager())
                .isEqualTo(new OrganizationApprovalQueryService.DepartmentManagerRef(5L, 501L));
    }

    private Department department(Long id, Long parentId, Long managerId) {
        Department department = new Department();
        department.setId(id);
        department.setParentId(parentId);
        department.setManagerId(managerId);
        return department;
    }
}
