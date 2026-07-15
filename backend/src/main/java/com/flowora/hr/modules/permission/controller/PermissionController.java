package com.flowora.hr.modules.permission.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.permission.dto.AssignRolePermissionsRequest;
import com.flowora.hr.modules.permission.dto.AssignUserRolesRequest;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionManagementService;
import com.flowora.hr.modules.permission.vo.MenuVO;
import com.flowora.hr.modules.permission.vo.PermissionContextVO;
import com.flowora.hr.modules.permission.vo.PermissionNodeVO;
import com.flowora.hr.modules.permission.vo.RoleDetailVO;
import com.flowora.hr.modules.permission.vo.RoleVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sys")
public class PermissionController {
    private final PermissionApplicationService permissionApplicationService;
    private final PermissionManagementService managementService;

    public PermissionController(PermissionApplicationService permissionApplicationService,
                                PermissionManagementService managementService) {
        this.permissionApplicationService = permissionApplicationService;
        this.managementService = managementService;
    }

    @GetMapping("/permissions/current")
    public Result<PermissionContextVO> current(@AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(PermissionContextVO.from(
                permissionApplicationService.getPermissionContext(principal.userId())));
    }

    @GetMapping("/permissions/current-menu")
    public Result<List<MenuVO>> currentMenu(@AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(permissionApplicationService.getPermissionContext(principal.userId()).menus());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('sys:role:list')")
    public Result<List<RoleVO>> roles() {
        return Result.success(managementService.listRoles());
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('sys:role:list')")
    public Result<RoleDetailVO> role(@PathVariable Long id) {
        return Result.success(managementService.roleDetail(id));
    }

    @GetMapping("/permissions/tree")
    @PreAuthorize("hasAuthority('sys:permission:list')")
    public Result<List<PermissionNodeVO>> permissionTree() {
        return Result.success(managementService.permissionTree());
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('sys:role:permission')")
    public Result<Void> assignRolePermissions(@PathVariable Long id,
                                               @Valid @RequestBody AssignRolePermissionsRequest request,
                                               @AuthenticationPrincipal AuthPrincipal principal) {
        managementService.assignRolePermissions(id, request, principal.userId());
        return Result.success(null);
    }

    @PutMapping("/users/{id}/roles")
    @PreAuthorize("hasAuthority('sys:user:role')")
    public Result<Void> assignUserRoles(@PathVariable Long id,
                                        @Valid @RequestBody AssignUserRolesRequest request,
                                        @AuthenticationPrincipal AuthPrincipal principal) {
        managementService.assignUserRoles(id, request, principal.userId());
        return Result.success(null);
    }
}
