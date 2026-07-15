package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.dto.AccountAuthorization;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.service.AccountAuthorizationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;

@Service
public class AccountAuthorizationServiceImpl implements AccountAuthorizationService {
    private final SysUserMapper userMapper;

    public AccountAuthorizationServiceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public Optional<AccountAuthorization> findByUserId(Long userId) {
        if (userId == null) return Optional.empty();
        SysUser user = userMapper.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) return Optional.empty();
        return Optional.of(new AccountAuthorization(user.getId(), user.getEmployeeId(), user.getStatus(),
                user.getTokenVersion() == null ? 0 : user.getTokenVersion()));
    }

    @Override
    @Transactional
    public void invalidateUserSession(Long userId) {
        if (userId != null) userMapper.incrementTokenVersion(userId);
    }

    @Override
    @Transactional
    public void invalidateUserSessions(Collection<Long> userIds) {
        if (userIds == null) return;
        new LinkedHashSet<>(userIds).stream().filter(java.util.Objects::nonNull)
                .forEach(userMapper::incrementTokenVersion);
    }
}
