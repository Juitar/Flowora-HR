package com.flowora.hr.modules.auth.vo;

import com.flowora.hr.modules.permission.vo.MenuVO;

import java.util.List;

public record CurrentUserVO(
        String userId,
        String employeeId,
        String employeeNo,
        String realName,
        int tokenVersion,
        boolean forceChangePassword,
        List<String> roles,
        List<String> permissions,
        String dataScope,
        int permissionVersion,
        List<MenuVO> menus
) {
}
