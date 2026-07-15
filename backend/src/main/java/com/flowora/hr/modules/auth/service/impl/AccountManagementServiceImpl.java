package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.ResetPasswordRequest;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.AccountManagementService;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.auth.vo.AccountStatusVO;
import com.flowora.hr.modules.auth.vo.AccountPageVO;
import com.flowora.hr.modules.auth.vo.AccountVO;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AccountManagementServiceImpl implements AccountManagementService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final PermissionApplicationService permissionService;

    public AccountManagementServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder,
                                        RefreshTokenService refreshTokenService,
                                        PermissionApplicationService permissionService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.permissionService = permissionService;
    }

    @Override
    public AccountPageVO list(long page, long pageSize, String status, String keyword) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, pageSize));
        status = normalizeStatus(status);
        keyword = normalize(keyword);
        List<AccountVO> records = userMapper.selectAccountPage(status, keyword,
                        (safePage - 1) * safeSize, safeSize)
                .stream().map(this::accountView).toList();
        return new AccountPageVO(userMapper.countAccounts(status, keyword), safePage, safeSize, records);
    }

    @Override @Transactional
    public AccountStatusVO resetPassword(Long userId, ResetPasswordRequest request) {
        if (!validPassword(request.newPassword())) throw new BusinessException(AuthErrorCode.PASSWORD_POLICY_INVALID,
                "新密码须为8到128位并包含大小写字母和数字", HttpStatus.BAD_REQUEST);
        SysUser user = requireUser(userId);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFirstLogin(true);
        user.setStatus(AccountStatus.PASSWORD_EXPIRED.name());
        user.setPasswordUpdateTime(LocalDateTime.now());
        invalidate(user);
        return view(user);
    }

    @Override @Transactional
    public AccountStatusVO disable(Long userId, Long operatorId) {
        if (userId.equals(operatorId)) throw new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                "不能禁用当前登录账号", HttpStatus.CONFLICT);
        SysUser user = requireUser(userId);
        if (!AccountStatus.DISABLED.name().equals(user.getStatus())) {
            user.setStatus(AccountStatus.DISABLED.name());
            invalidate(user);
        }
        return view(user);
    }

    @Override @Transactional
    public AccountStatusVO enable(Long userId) {
        SysUser user = requireUser(userId);
        if (AccountStatus.DISABLED.name().equals(user.getStatus())) {
            user.setStatus(Boolean.TRUE.equals(user.getFirstLogin()) ? AccountStatus.PASSWORD_EXPIRED.name() : AccountStatus.ACTIVE.name());
            invalidate(user);
        }
        return view(user);
    }

    @Override @Transactional
    public AccountStatusVO unlock(Long userId) {
        SysUser user = requireUser(userId);
        if (AccountStatus.LOCKED.name().equals(user.getStatus())) {
            user.setStatus(AccountStatus.ACTIVE.name());
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
            invalidate(user);
        }
        return view(user);
    }

    private void invalidate(SysUser user) {
        user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
        userMapper.updateById(user);
        refreshTokenService.revokeAll(user.getId());
        permissionService.evictUser(user.getId());
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) throw new BusinessException(AuthErrorCode.USER_NOT_FOUND,
                "账号不存在", HttpStatus.NOT_FOUND);
        return user;
    }

    private AccountStatusVO view(SysUser user) {
        return new AccountStatusVO(user.getId().toString(), user.getStatus(), user.getTokenVersion());
    }

    private AccountVO accountView(SysUser user) {
        return new AccountVO(user.getId().toString(),
                user.getEmployeeId() == null ? null : user.getEmployeeId().toString(),
                user.getEmployeeNo(), user.getRealName(), user.getEmail(), user.getMobile(), user.getStatus(),
                Boolean.TRUE.equals(user.getFirstLogin()), value(user.getFailedLoginCount()), user.getLockedUntil(),
                user.getLastLoginTime(), user.getLastLoginIp(), value(user.getTokenVersion()));
    }

    private String normalizeStatus(String status) {
        status = normalize(status);
        if (status == null) return null;
        try {
            return AccountStatus.valueOf(status).name();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                    "账号状态筛选值不合法", HttpStatus.BAD_REQUEST);
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    private boolean validPassword(String password) {
        return password.length() >= 8 && password.length() <= 128
                && password.chars().anyMatch(Character::isUpperCase)
                && password.chars().anyMatch(Character::isLowerCase)
                && password.chars().anyMatch(Character::isDigit);
    }
}
