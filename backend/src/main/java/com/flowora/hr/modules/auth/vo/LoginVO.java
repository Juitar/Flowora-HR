package com.flowora.hr.modules.auth.vo;

import com.flowora.hr.modules.permission.vo.MenuVO;

import java.util.List;

public record LoginVO(
        String accessToken,
        long expiresIn,
        boolean forceChangePassword,
        UserInfoVO userInfo,
        List<String> roles,
        List<String> permissions,
        String dataScope,
        int permissionVersion,
        List<MenuVO> menus
) {
}
