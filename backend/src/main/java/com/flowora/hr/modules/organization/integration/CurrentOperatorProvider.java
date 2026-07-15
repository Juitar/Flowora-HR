package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentOperatorProvider {
    public long operatorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(201001, "未获取到当前操作人身份");
        }
        try {
            return Long.parseLong(authentication.getName());
        } catch (NumberFormatException ignored) {
            throw new BusinessException(201001, "当前认证主体未提供数字用户ID");
        }
    }
}
