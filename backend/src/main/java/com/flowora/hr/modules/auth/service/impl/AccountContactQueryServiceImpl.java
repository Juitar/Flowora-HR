package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.dto.AccountContact;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.service.AccountContactQueryService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AccountContactQueryServiceImpl implements AccountContactQueryService {
    private final SysUserMapper users;

    public AccountContactQueryServiceImpl(SysUserMapper users) {
        this.users = users;
    }

    @Override
    public Optional<AccountContact> findByUserId(Long userId) {
        if (userId == null || userId <= 0) return Optional.empty();
        SysUser user = users.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) return Optional.empty();
        return Optional.of(new AccountContact(
                user.getId(), user.getEmail(), user.getMobile(), user.getStatus()));
    }

    @Override
    public Optional<AccountContact> findByEmployeeId(Long employeeId) {
        if (employeeId == null || employeeId <= 0) return Optional.empty();
        return toContact(users.selectByEmployeeId(employeeId));
    }

    private Optional<AccountContact> toContact(SysUser user) {
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) return Optional.empty();
        return Optional.of(new AccountContact(
                user.getId(), user.getEmail(), user.getMobile(), user.getStatus()));
    }
}
