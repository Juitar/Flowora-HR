package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.dto.AssignRolePermissionsRequest;
import com.flowora.hr.modules.permission.dto.AssignUserRolesRequest;
import com.flowora.hr.modules.permission.vo.PermissionNodeVO;
import com.flowora.hr.modules.permission.vo.RoleDetailVO;
import com.flowora.hr.modules.permission.vo.RoleVO;

import java.util.List;

public interface PermissionManagementService {
    List<RoleVO> listRoles();

    RoleDetailVO roleDetail(Long roleId);

    List<PermissionNodeVO> permissionTree();

    void assignRolePermissions(Long roleId, AssignRolePermissionsRequest request, Long operatorId);

    void assignUserRoles(Long userId, AssignUserRolesRequest request, Long operatorId);
}
