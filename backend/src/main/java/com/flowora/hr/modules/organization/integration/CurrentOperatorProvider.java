package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUserProvider;
import org.springframework.stereotype.Component;

@Component
public class CurrentOperatorProvider {
    private final CurrentUserProvider users;

    public CurrentOperatorProvider(CurrentUserProvider users) {
        this.users = users;
    }

    public long operatorId() {
        Long userId = users.currentUser().userId();
        if (userId == null) {
            throw new BusinessException(201001, "未获取到当前操作人身份");
        }
        return userId;
    }
}
