package com.flowora.hr.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.auth.dto.BootstrapAccount;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.service.BootstrapAccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class BootstrapAccountServiceImpl implements BootstrapAccountService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAccountServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public BootstrapAccount ensureAccount(String employeeNo, String realName, String rawPassword) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmployeeNo, employeeNo)
                .eq(SysUser::getIsDeleted, false));
        if (user == null) {
            user = new SysUser();
            user.setEmployeeNo(employeeNo);
            user.setRealName(realName);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setStatus(AccountStatus.ACTIVE.name());
            user.setFirstLogin(false);
            user.setFailedLoginCount(0);
            user.setTokenVersion(1);
            user.setPasswordUpdateTime(LocalDateTime.now());
            user.setIsDeleted(false);
            userMapper.insert(user);
        }
        return new BootstrapAccount(user.getId(), user.getTokenVersion() == null ? 0 : user.getTokenVersion());
    }
}
