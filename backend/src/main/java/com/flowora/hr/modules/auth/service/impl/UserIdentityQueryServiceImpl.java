package com.flowora.hr.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserIdentityQueryServiceImpl implements UserIdentityQueryService {
    private static final String ACTIVE = "ACTIVE";

    private final SysUserMapper userMapper;

    public UserIdentityQueryServiceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public Optional<UserIdentity> findByUserId(Long userId) {
        if (userId == null) return Optional.empty();
        SysUser user = userMapper.selectById(userId);
        return available(user) ? Optional.of(identity(user)) : Optional.empty();
    }

    @Override
    public Optional<UserIdentity> findActiveByUserId(Long userId) {
        if (userId == null) return Optional.empty();
        SysUser user = userMapper.selectById(userId);
        return available(user) && ACTIVE.equals(user.getStatus())
                ? Optional.of(identity(user)) : Optional.empty();
    }

    @Override
    public Optional<UserIdentity> findActiveByEmployeeId(Long employeeId) {
        if (employeeId == null) return Optional.empty();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmployeeId, employeeId)
                .eq(SysUser::getStatus, ACTIVE)
                .eq(SysUser::getIsDeleted, false));
        return available(user) && ACTIVE.equals(user.getStatus())
                ? Optional.of(identity(user)) : Optional.empty();
    }

    private boolean available(SysUser user) {
        return user != null && !Boolean.TRUE.equals(user.getIsDeleted());
    }

    private UserIdentity identity(SysUser user) {
        return new UserIdentity(user.getId(), user.getEmployeeId(), user.getRealName());
    }
}
