package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.AccountLifecycleResult;
import com.flowora.hr.modules.auth.dto.CreateAccountCommand;
import com.flowora.hr.modules.auth.dto.DisableAccountCommand;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.AccountLifecycleService;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionAccountProvisioningService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Service
public class AccountLifecycleServiceImpl implements AccountLifecycleService {
    private static final Logger log = LoggerFactory.getLogger(AccountLifecycleServiceImpl.class);
    private static final String DEFAULT_ROLE = "EMPLOYEE";

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokens;
    private final PermissionApplicationService permissions;
    private final PermissionAccountProvisioningService permissionProvisioning;
    private final String initialPassword;

    public AccountLifecycleServiceImpl(SysUserMapper userMapper,
                                       PasswordEncoder passwordEncoder,
                                       RefreshTokenService refreshTokens,
                                       PermissionApplicationService permissions,
                                       PermissionAccountProvisioningService permissionProvisioning,
                                       @Value("${AUTH_INITIAL_PASSWORD:}") String initialPassword) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.permissions = permissions;
        this.permissionProvisioning = permissionProvisioning;
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public AccountLifecycleResult createAccount(CreateAccountCommand command) {
        validateCreate(command);
        String employeeNo = command.employeeNo().trim();
        SysUser byEmployee = userMapper.selectByEmployeeIdForUpdate(command.employeeId());
        SysUser byNumber = userMapper.selectByEmployeeNoForUpdate(employeeNo);
        SysUser existing = sameBinding(byEmployee, byNumber, command.employeeId(), employeeNo);
        if (existing != null) return result(existing, true, existing.getCreateTime());

        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setEmployeeId(command.employeeId());
        user.setEmployeeNo(employeeNo);
        user.setRealName(employeeNo);
        user.setMobile(normalize(command.mobile()));
        user.setEmail(normalize(command.email()));
        user.setPasswordHash(passwordEncoder.encode(initialCredential()));
        user.setStatus(AccountStatus.PASSWORD_EXPIRED.name());
        user.setFirstLogin(true);
        user.setFailedLoginCount(0);
        user.setTokenVersion(1);
        user.setIsDeleted(false);
        user.setCreateTime(now);
        user.setUpdateTime(now);
        if (userMapper.insert(user) != 1 || user.getId() == null) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                    "账号创建失败", HttpStatus.CONFLICT);
        }

        try {
            permissionProvisioning.assignInitialRole(user.getId(), DEFAULT_ROLE);
        } catch (BusinessException exception) {
            throw new BusinessException(AuthErrorCode.DEFAULT_ROLE_UNAVAILABLE,
                    "默认员工角色不可用", HttpStatus.SERVICE_UNAVAILABLE);
        }
        return result(user, false, now);
    }

    @Override
    @Transactional
    public AccountLifecycleResult disableAccount(DisableAccountCommand command) {
        validateDisable(command);
        String employeeNo = command.employeeNo().trim();
        SysUser byEmployee = userMapper.selectByEmployeeIdForUpdate(command.employeeId());
        SysUser byNumber = userMapper.selectByEmployeeNoForUpdate(employeeNo);
        if (archivedBinding(byEmployee, employeeNo)) {
            return result(byEmployee, command.employeeId(), employeeNo, true, byEmployee.getUpdateTime());
        }
        SysUser user = sameBinding(byEmployee, byNumber, command.employeeId(), employeeNo);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException(AuthErrorCode.USER_NOT_FOUND,
                    "账号不存在", HttpStatus.NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now();
        user.setStatus(AccountStatus.DISABLED.name());
        user.setEmployeeNo(archivedEmployeeNo(user.getId(), employeeNo));
        user.setTokenVersion(value(user.getTokenVersion()) + 1);
        user.setUpdaterId(0L);
        user.setUpdateTime(now);
        if (userMapper.updateById(user) != 1) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                    "账号禁用失败", HttpStatus.CONFLICT);
        }
        revokeSessionsAfterCommit(user.getId());
        return result(user, command.employeeId(), employeeNo, false, now);
    }

    private boolean archivedBinding(SysUser user, String employeeNo) {
        return user != null
                && !Boolean.TRUE.equals(user.getIsDeleted())
                && AccountStatus.DISABLED.name().equals(user.getStatus())
                && Objects.equals(user.getEmployeeNo(), archivedEmployeeNo(user.getId(), employeeNo));
    }

    private String archivedEmployeeNo(Long userId, String employeeNo) {
        String bindingHash = UUID.nameUUIDFromBytes(
                employeeNo.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .toString().substring(0, 8);
        return "R" + bindingHash + "_" + userId;
    }

    private SysUser sameBinding(SysUser byEmployee, SysUser byNumber, Long employeeId, String employeeNo) {
        if (byEmployee == null && byNumber == null) return null;
        if (byEmployee == null || byNumber == null || !Objects.equals(byEmployee.getId(), byNumber.getId())
                || !Objects.equals(byEmployee.getEmployeeId(), employeeId)
                || !Objects.equals(byEmployee.getEmployeeNo(), employeeNo)
                || Boolean.TRUE.equals(byEmployee.getIsDeleted())) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_BINDING_CONFLICT,
                    "员工与工号已绑定其他账号", HttpStatus.CONFLICT);
        }
        return byEmployee;
    }

    private void revokeSessionsAfterCommit(Long userId) {
        Runnable revoke = () -> {
            try {
                refreshTokens.revokeAll(userId);
                permissions.evictUser(userId);
            } catch (RuntimeException exception) {
                log.error("账号已禁用但会话缓存清理失败，userId={}，errorType={}",
                        userId, exception.getClass().getSimpleName());
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            revoke.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                revoke.run();
            }
        });
    }

    private void validateCreate(CreateAccountCommand command) {
        if (command == null || command.employeeId() == null || blank(command.employeeNo())
                || command.employeeNo().trim().length() > 32 || command.effectiveTime() == null
                || blank(command.requestId()) || command.requestId().length() > 64
                || tooLong(command.mobile(), 32) || tooLong(command.email(), 128)) {
            throw invalid("账号创建命令不合法");
        }
        ensureEffective(command.effectiveTime());
    }

    private void validateDisable(DisableAccountCommand command) {
        if (command == null || command.employeeId() == null || blank(command.employeeNo())
                || command.employeeNo().trim().length() > 32 || blank(command.reason())
                || command.reason().length() > 128 || command.effectiveTime() == null
                || blank(command.requestId()) || command.requestId().length() > 64) {
            throw invalid("账号禁用命令不合法");
        }
        ensureEffective(command.effectiveTime());
    }

    private void ensureEffective(LocalDateTime effectiveTime) {
        if (effectiveTime.isAfter(LocalDateTime.now())) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_EFFECTIVE_TIME_INVALID,
                    "账号生命周期命令尚未到生效时间", HttpStatus.CONFLICT);
        }
    }

    private BusinessException invalid(String message) {
        return new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                message, HttpStatus.BAD_REQUEST);
    }

    private AccountLifecycleResult result(SysUser user, boolean replay, LocalDateTime processedAt) {
        return new AccountLifecycleResult(user.getId(), user.getEmployeeId(), user.getEmployeeNo(),
                user.getStatus(), value(user.getTokenVersion()), true, replay, processedAt, null);
    }

    private AccountLifecycleResult result(SysUser user, Long employeeId, String employeeNo,
                                          boolean replay, LocalDateTime processedAt) {
        return new AccountLifecycleResult(user.getId(), employeeId, employeeNo,
                user.getStatus(), value(user.getTokenVersion()), true, replay, processedAt, null);
    }

    private String initialCredential() {
        if (!validInitialPassword(initialPassword)) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_OPERATION_FORBIDDEN,
                    "账号初始密码未正确配置", HttpStatus.SERVICE_UNAVAILABLE);
        }
        return initialPassword;
    }

    private boolean validInitialPassword(String password) {
        if (password == null || password.length() < 8 || password.length() > 128) return false;
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        for (char value : password.toCharArray()) {
            upper |= Character.isUpperCase(value);
            lower |= Character.isLowerCase(value);
            digit |= Character.isDigit(value);
        }
        return upper && lower && digit;
    }

    private String normalize(String value) {
        return blank(value) ? null : value.trim();
    }

    private boolean tooLong(String value, int max) {
        return value != null && value.trim().length() > max;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }
}
