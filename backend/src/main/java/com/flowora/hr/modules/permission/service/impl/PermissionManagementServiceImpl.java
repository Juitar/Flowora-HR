package com.flowora.hr.modules.permission.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.AccountAuthorization;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import com.flowora.hr.modules.permission.dto.AssignRolePermissionsRequest;
import com.flowora.hr.modules.permission.dto.AssignUserRolesRequest;
import com.flowora.hr.modules.permission.entity.SysPermission;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.entity.SysRolePermission;
import com.flowora.hr.modules.permission.entity.SysUserRole;
import com.flowora.hr.modules.permission.mapper.SysPermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.mapper.SysRolePermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysUserRoleMapper;
import com.flowora.hr.modules.permission.model.BuiltInRole;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionManagementService;
import com.flowora.hr.modules.permission.vo.PermissionNodeVO;
import com.flowora.hr.modules.permission.vo.RoleDetailVO;
import com.flowora.hr.modules.permission.vo.RoleVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class PermissionManagementServiceImpl implements PermissionManagementService {
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final AccountAuthorizationService accountAuthorizations;
    private final PermissionApplicationService permissionApplicationService;

    public PermissionManagementServiceImpl(SysRoleMapper roleMapper,
                                           SysPermissionMapper permissionMapper,
                                           SysUserRoleMapper userRoleMapper,
                                           SysRolePermissionMapper rolePermissionMapper,
                                           AccountAuthorizationService accountAuthorizations,
                                           PermissionApplicationService permissionApplicationService) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.accountAuthorizations = accountAuthorizations;
        this.permissionApplicationService = permissionApplicationService;
    }

    @Override
    public List<RoleVO> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getIsDeleted, false)
                        .orderByAsc(SysRole::getSortOrder))
                .stream().map(this::toRoleVO).toList();
    }

    @Override
    public RoleDetailVO roleDetail(Long roleId) {
        SysRole role = requiredRole(roleId);
        List<String> permissionIds = rolePermissionMapper.selectList(
                        new LambdaQueryWrapper<SysRolePermission>()
                                .eq(SysRolePermission::getRoleId, roleId)
                                .eq(SysRolePermission::getIsDeleted, false))
                .stream().map(item -> item.getPermissionId().toString()).toList();
        return new RoleDetailVO(toRoleVO(role), permissionIds);
    }

    @Override
    public List<PermissionNodeVO> permissionTree() {
        List<SysPermission> all = permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getIsDeleted, false)
                .eq(SysPermission::getStatus, true)
                .orderByAsc(SysPermission::getSortOrder));
        Set<Long> ids = all.stream().map(SysPermission::getId).collect(HashSet::new, Set::add, Set::addAll);
        Map<Long, List<SysPermission>> children = new HashMap<>();
        for (SysPermission item : all) {
            if (item.getParentId() != null && ids.contains(item.getParentId())) {
                children.computeIfAbsent(item.getParentId(), ignored -> new ArrayList<>()).add(item);
            }
        }
        return all.stream()
                .filter(item -> item.getParentId() == null || !ids.contains(item.getParentId()))
                .sorted(permissionComparator())
                .map(item -> toNode(item, children))
                .toList();
    }

    @Override
    @Transactional
    public void assignRolePermissions(Long roleId, AssignRolePermissionsRequest request, Long operatorId) {
        SysRole role = requiredRole(roleId);
        if (!Objects.equals(role.getPermissionVersion(), request.version())) {
            throw new BusinessException(PermissionErrorCode.VERSION_CONFLICT,
                    "角色权限已变化，请刷新后重试", HttpStatus.CONFLICT);
        }
        Set<Long> requested = new HashSet<>(request.permissionIds());
        if (requested.size() != request.permissionIds().size()) {
            throw new BusinessException(PermissionErrorCode.NOT_FOUND, "权限资源不能重复", HttpStatus.BAD_REQUEST);
        }
        long existing = requested.isEmpty() ? 0 : permissionMapper.selectCount(
                new LambdaQueryWrapper<SysPermission>().in(SysPermission::getId, requested)
                        .eq(SysPermission::getStatus, true).eq(SysPermission::getIsDeleted, false));
        if (existing != requested.size()) {
            throw new BusinessException(PermissionErrorCode.NOT_FOUND, "包含不存在或已停用的权限资源",
                    HttpStatus.BAD_REQUEST);
        }
        if (roleMapper.advancePermissionVersion(roleId, request.version(), operatorId) != 1) {
            throw new BusinessException(PermissionErrorCode.VERSION_CONFLICT,
                    "角色权限已变化，请刷新后重试", HttpStatus.CONFLICT);
        }
        rolePermissionMapper.deleteAllByRoleId(roleId);
        for (Long permissionId : requested) {
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionId);
            relation.setIsDeleted(false);
            rolePermissionMapper.insert(relation);
        }
        accountAuthorizations.invalidateUserSessions(roleMapper.selectUserIdsByRoleId(roleId));
    }

    @Override
    @Transactional
    public void assignUserRoles(Long userId, AssignUserRolesRequest request, Long operatorId) {
        AccountAuthorization account = accountAuthorizations.findByUserId(userId).orElse(null);
        if (account == null) {
            throw new BusinessException(PermissionErrorCode.NOT_FOUND, "用户不存在", HttpStatus.NOT_FOUND);
        }
        if (!Objects.equals(account.tokenVersion(), request.version())) {
            throw new BusinessException(PermissionErrorCode.VERSION_CONFLICT,
                    "用户角色已变化，请刷新后重试", HttpStatus.CONFLICT);
        }
        Set<Long> roleIds = new HashSet<>(request.roleIds());
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        if (roles.size() != roleIds.size() || roles.stream().anyMatch(role ->
                !BuiltInRole.isValid(role.getRoleCode()) || !Boolean.TRUE.equals(role.getStatus())
                        || Boolean.TRUE.equals(role.getIsDeleted()))) {
            throw new BusinessException(PermissionErrorCode.INVALID_ROLE, "角色只能选择六种内置角色",
                    HttpStatus.BAD_REQUEST);
        }
        userRoleMapper.deleteAllByUserId(userId);
        for (Long roleId : roleIds) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            relation.setIsDeleted(false);
            userRoleMapper.insert(relation);
        }
        accountAuthorizations.invalidateUserSession(userId);
        permissionApplicationService.evictUser(userId);
    }

    private SysRole requiredRole(Long roleId) {
        SysRole role = roleMapper.selectById(roleId);
        if (role == null || Boolean.TRUE.equals(role.getIsDeleted()) || !BuiltInRole.isValid(role.getRoleCode())) {
            throw new BusinessException(PermissionErrorCode.NOT_FOUND, "内置角色不存在", HttpStatus.NOT_FOUND);
        }
        return role;
    }

    private RoleVO toRoleVO(SysRole role) {
        return new RoleVO(role.getId().toString(), role.getRoleCode(), role.getRoleName(),
                role.getDataScope(), role.getDescription(), role.getPermissionVersion());
    }

    private PermissionNodeVO toNode(SysPermission permission, Map<Long, List<SysPermission>> children) {
        List<PermissionNodeVO> nodes = children.getOrDefault(permission.getId(), List.of()).stream()
                .sorted(permissionComparator()).map(item -> toNode(item, children)).toList();
        return new PermissionNodeVO(permission.getId().toString(),
                permission.getParentId() == null ? null : permission.getParentId().toString(),
                permission.getPermissionCode(), permission.getPermissionName(), permission.getPermissionType(),
                permission.getModuleCode(), permission.getRoutePath(), permission.getHttpMethod(),
                Objects.requireNonNullElse(permission.getSortOrder(), 0), nodes);
    }

    private Comparator<SysPermission> permissionComparator() {
        return Comparator.comparing((SysPermission item) -> Objects.requireNonNullElse(item.getSortOrder(), 0))
                .thenComparing(SysPermission::getId);
    }
}
