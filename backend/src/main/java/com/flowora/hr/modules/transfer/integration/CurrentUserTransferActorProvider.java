package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserTransferActorProvider implements TransferActorProvider {
    private final CurrentUserProvider users;

    public CurrentUserTransferActorProvider(CurrentUserProvider users) {
        this.users = users;
    }

    @Override
    public Long userId() {
        Long userId = current().userId();
        if (userId == null) throw callerInvalid("当前登录用户缺少账号身份");
        return userId;
    }

    @Override
    public Long employeeId() {
        Long employeeId = current().employeeId();
        if (employeeId == null) throw callerInvalid("当前登录用户未绑定员工档案");
        return employeeId;
    }

    @Override
    public boolean hasAuthority(String permission) {
        CurrentUser user = current();
        return permission != null && user.authorities() != null && user.hasAuthority(permission);
    }

    private CurrentUser current() {
        CurrentUser user = users.currentUser();
        if (user == null) throw callerInvalid("未获取到当前登录用户");
        return user;
    }

    private BusinessException callerInvalid(String message) {
        return new BusinessException(TransferErrorCode.CALLER_INVALID, message);
    }
}
