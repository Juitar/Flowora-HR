package com.flowora.hr.modules.permission.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.permission.entity.SysPermission;
import com.flowora.hr.modules.permission.entity.SysRole;
import com.flowora.hr.modules.permission.mapper.SysPermissionMapper;
import com.flowora.hr.modules.permission.mapper.SysRoleMapper;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.vo.MenuVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PermissionApplicationServiceImpl implements PermissionApplicationService {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    public PermissionApplicationServiceImpl(SysUserMapper userMapper,
                                            SysRoleMapper roleMapper,
                                            SysPermissionMapper permissionMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public PermissionContext getPermissionContext(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN, "用户权限上下文不存在", HttpStatus.FORBIDDEN);
        }
        List<SysRole> roles = roleMapper.selectEnabledByUserId(userId);
        if (roles.isEmpty()) {
            return new PermissionContext(userId, user.getEmployeeId(), List.of(), Set.of(),
                    "NONE", 0, List.of());
        }
        List<SysPermission> permissions = permissionMapper.selectEnabledByUserId(userId);
        List<String> roleCodes = roles.stream().map(SysRole::getRoleCode).toList();
        Set<String> permissionCodes = permissions.stream().map(SysPermission::getPermissionCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        int version = roles.stream().map(SysRole::getPermissionVersion).filter(Objects::nonNull)
                .max(Integer::compareTo).orElse(1);
        return new PermissionContext(userId, user.getEmployeeId(), roleCodes, permissionCodes,
                mostRestrictiveSafeScope(roles), version, buildMenus(permissions));
    }

    @Override
    public List<Long> findUserIdsByRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        return List.copyOf(roleMapper.selectUserIdsByEnabledRoleCode(roleCode));
    }

    @Override
    public void evictUser(Long userId) {
        // P0 reads from the database on every request. This hook is the stable
        // boundary for adding Redis permission-context caching in a later stage.
    }

    private String mostRestrictiveSafeScope(List<SysRole> roles) {
        List<String> precedence = List.of("ALL_PLATFORM", "ALL_EMPLOYEE", "SALARY_RELATED",
                "DEPT_AND_CHILD", "DEPT_ONLY", "SELF");
        return roles.stream().map(SysRole::getDataScope)
                .min(Comparator.comparingInt(scope -> {
                    int index = precedence.indexOf(scope);
                    return index < 0 ? Integer.MAX_VALUE : index;
                })).orElse("SELF");
    }

    private List<MenuVO> buildMenus(List<SysPermission> permissions) {
        List<SysPermission> menus = permissions.stream()
                .filter(item -> "MENU".equals(item.getPermissionType()))
                .filter(item -> !Boolean.TRUE.equals(item.getHidden()))
                .toList();
        Map<Long, SysPermission> byId = menus.stream()
                .collect(Collectors.toMap(SysPermission::getId, Function.identity()));
        Map<Long, List<SysPermission>> children = menus.stream()
                .filter(item -> item.getParentId() != null && byId.containsKey(item.getParentId()))
                .collect(Collectors.groupingBy(SysPermission::getParentId));
        return menus.stream()
                .filter(item -> item.getParentId() == null || !byId.containsKey(item.getParentId()))
                .sorted(menuComparator())
                .map(item -> toMenu(item, children))
                .toList();
    }

    private MenuVO toMenu(SysPermission permission, Map<Long, List<SysPermission>> children) {
        List<MenuVO> childMenus = new ArrayList<>(children.getOrDefault(permission.getId(), List.of()))
                .stream().sorted(menuComparator()).map(item -> toMenu(item, children)).toList();
        return new MenuVO(permission.getId().toString(), permission.getPermissionCode(),
                permission.getPermissionName(), permission.getRoutePath(), permission.getComponent(),
                permission.getIcon(), Objects.requireNonNullElse(permission.getSortOrder(), 0), childMenus);
    }

    private Comparator<SysPermission> menuComparator() {
        return Comparator.comparing((SysPermission item) -> Objects.requireNonNullElse(item.getSortOrder(), 0))
                .thenComparing(SysPermission::getId);
    }
}
