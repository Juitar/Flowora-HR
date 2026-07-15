package com.flowora.hr.common.security;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PermissionGuard {
    private final CurrentUserProvider users;
    public void require(String authority) {
        if (!users.currentUser().hasAuthority(authority)) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "缺少权限: " + authority);
        }
    }
}
