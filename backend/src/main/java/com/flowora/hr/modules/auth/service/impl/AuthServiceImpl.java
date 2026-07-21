package com.flowora.hr.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.LoginRequest;
import com.flowora.hr.modules.auth.dto.ChangePasswordRequest;
import com.flowora.hr.modules.auth.entity.SysLoginLog;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.mapper.SysLoginLogMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.model.TokenPayload;
import com.flowora.hr.modules.auth.service.AuthService;
import com.flowora.hr.modules.auth.service.CaptchaService;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.auth.service.LoginAuditService;
import com.flowora.hr.modules.auth.vo.CurrentUserVO;
import com.flowora.hr.modules.auth.vo.LoginVO;
import com.flowora.hr.modules.auth.vo.LoginLogPageVO;
import com.flowora.hr.modules.auth.vo.LoginLogVO;
import com.flowora.hr.modules.auth.vo.UserInfoVO;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {
    private static final String BLACKLIST_PREFIX = "auth:blacklist:";

    private final SysUserMapper userMapper;
    private final CaptchaService captchaService;
    private final JwtService jwtService;
    private final LoginAuditService loginAuditService;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;
    private final int maxFailures;
    private final int lockMinutes;
    private final PermissionApplicationService permissionApplicationService;
    private final SysLoginLogMapper loginLogMapper;

    public AuthServiceImpl(SysUserMapper userMapper,
                           CaptchaService captchaService,
                           JwtService jwtService,
                           LoginAuditService loginAuditService,
                           PasswordEncoder passwordEncoder,
                           StringRedisTemplate redisTemplate,
                           SysLoginLogMapper loginLogMapper,
                           PermissionApplicationService permissionApplicationService,
                           @Value("${auth.login.max-failures}") int maxFailures,
                           @Value("${auth.login.lock-minutes}") int lockMinutes) {
        this.userMapper = userMapper;
        this.captchaService = captchaService;
        this.jwtService = jwtService;
        this.loginAuditService = loginAuditService;
        this.passwordEncoder = passwordEncoder;
        this.redisTemplate = redisTemplate;
        this.permissionApplicationService = permissionApplicationService;
        this.loginLogMapper = loginLogMapper;
        this.maxFailures = maxFailures;
        this.lockMinutes = lockMinutes;
    }

    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginVO login(LoginRequest request, String ip, String userAgent) {
        String employeeNo = request.employeeNo().trim();
        try {
            captchaService.validateAndConsume(request.captchaKey(), request.captchaCode());
        } catch (BusinessException exception) {
            loginAuditService.record(null, employeeNo, ip, userAgent, "FAIL", "CAPTCHA_INVALID");
            throw exception;
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmployeeNo, employeeNo)
                .eq(SysUser::getIsDeleted, false));
        if (user == null) {
            loginAuditService.record(null, employeeNo, ip, userAgent, "FAIL", "INVALID_CREDENTIALS");
            throw invalidCredentials();
        }

        refreshExpiredLock(user);
        AccountStatus status = parseStatus(user.getStatus());
        if (status == AccountStatus.LOCKED) {
            loginAuditService.record(user.getId(), employeeNo, ip, userAgent, "FAIL", "ACCOUNT_LOCKED");
            throw new BusinessException(AuthErrorCode.ACCOUNT_LOCKED,
                    "账号已锁定，请稍后重试", HttpStatus.LOCKED);
        }
        if (status == AccountStatus.DISABLED) {
            loginAuditService.record(user.getId(), employeeNo, ip, userAgent, "FAIL", "ACCOUNT_DISABLED");
            throw new BusinessException(AuthErrorCode.ACCOUNT_DISABLED,
                    "账号已禁用", HttpStatus.FORBIDDEN);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            userMapper.recordLoginFailure(user.getId(), maxFailures, LocalDateTime.now().plusMinutes(lockMinutes));
            SysUser updated = userMapper.selectById(user.getId());
            boolean locked = updated != null && AccountStatus.LOCKED.name().equals(updated.getStatus());
            loginAuditService.record(user.getId(), employeeNo, ip, userAgent, "FAIL",
                    locked ? "ACCOUNT_LOCKED" : "INVALID_CREDENTIALS");
            if (locked) {
                throw new BusinessException(AuthErrorCode.ACCOUNT_LOCKED,
                        "登录失败次数过多，账号已锁定", HttpStatus.LOCKED);
            }
            throw invalidCredentials();
        }

        boolean forceChangePassword = Boolean.TRUE.equals(user.getFirstLogin())
                || status == AccountStatus.PASSWORD_EXPIRED
                || passwordExpired(user.getPasswordUpdateTime());
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(ip);
        if (forceChangePassword) {
            user.setStatus(AccountStatus.PASSWORD_EXPIRED.name());
        }
        if (user.getTokenVersion() == null) {
            user.setTokenVersion(1);
        }
        userMapper.updateById(user);

        String accessToken = jwtService.createAccessToken(user);
        loginAuditService.record(user.getId(), employeeNo, ip, userAgent, "SUCCESS",
                forceChangePassword ? "FORCE_CHANGE_PASSWORD" : null);
        PermissionContext permissionContext = permissionApplicationService.getPermissionContext(user.getId());
        return new LoginVO(
                accessToken,
                jwtService.getAccessTokenSeconds(),
                forceChangePassword,
                toUserInfo(user),
                permissionContext.roleCodes(),
                List.copyOf(permissionContext.permissionCodes()),
                permissionContext.dataScope(),
                permissionContext.permissionVersion(),
                permissionContext.menus()
        );
    }

    @Override
    public CurrentUserVO currentUser(AuthPrincipal principal) {
        SysUser user = userMapper.selectById(principal.userId());
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException(AuthErrorCode.ACCESS_TOKEN_INVALID,
                    "登录状态已失效", HttpStatus.UNAUTHORIZED);
        }
        PermissionContext permissionContext = permissionApplicationService.getPermissionContext(user.getId());
        return new CurrentUserVO(
                user.getId().toString(),
                user.getEmployeeId() == null ? null : user.getEmployeeId().toString(),
                user.getEmployeeNo(),
                user.getRealName(),
                user.getTokenVersion(),
                Boolean.TRUE.equals(user.getFirstLogin())
                        || AccountStatus.PASSWORD_EXPIRED.name().equals(user.getStatus())
                        || passwordExpired(user.getPasswordUpdateTime()),
                permissionContext.roleCodes(),
                List.copyOf(permissionContext.permissionCodes()),
                permissionContext.dataScope(),
                permissionContext.permissionVersion(),
                permissionContext.menus()
        );
    }

    @Override
    public void logout(String accessToken, AuthPrincipal principal, String ip, String userAgent) {
        TokenPayload payload = jwtService.parseAccessToken(accessToken);
        long remainingSeconds = ChronoUnit.SECONDS.between(java.time.Instant.now(), payload.expiresAt());
        if (remainingSeconds > 0) {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + payload.jti(), "1",
                    Duration.ofSeconds(remainingSeconds));
        }
        loginAuditService.record(principal.userId(), principal.employeeNo(), ip, userAgent,
                "SUCCESS", "LOGOUT");
    }

    @Override
    @Transactional
    public void changePassword(AuthPrincipal principal, ChangePasswordRequest request) {
        SysUser user = userMapper.selectById(principal.userId());
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException(AuthErrorCode.ACCESS_TOKEN_INVALID,
                    "登录状态已失效", HttpStatus.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(AuthErrorCode.CURRENT_PASSWORD_INVALID,
                    "当前密码错误", HttpStatus.BAD_REQUEST);
        }
        if (!request.newPassword().equals(request.confirmPassword())
                || !validPassword(request.newPassword())
                || passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(AuthErrorCode.PASSWORD_POLICY_INVALID,
                    "新密码须为8到128位并包含大小写字母和数字，且不能与当前密码相同", HttpStatus.BAD_REQUEST);
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFirstLogin(false);
        user.setStatus(AccountStatus.ACTIVE.name());
        user.setPasswordUpdateTime(LocalDateTime.now());
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
        user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
        userMapper.updateById(user);
    }

    @Override
    public LoginLogPageVO loginLogs(AuthPrincipal principal, long page, long pageSize) {
        long safePage = Math.max(1, page);
        long safePageSize = Math.min(100, Math.max(1, pageSize));
        LambdaQueryWrapper<SysLoginLog> countQuery = new LambdaQueryWrapper<SysLoginLog>()
                .eq(SysLoginLog::getUserId, principal.userId());
        long total = loginLogMapper.selectCount(countQuery);
        long offset = (safePage - 1) * safePageSize;
        List<SysLoginLog> logs = loginLogMapper.selectList(new LambdaQueryWrapper<SysLoginLog>()
                .eq(SysLoginLog::getUserId, principal.userId())
                .orderByDesc(SysLoginLog::getLoginTime)
                .last("LIMIT " + offset + ", " + safePageSize));
        List<LoginLogVO> records = logs.stream()
                .map(log -> new LoginLogVO(log.getId().toString(), log.getLoginIp(), log.getUserAgent(),
                        log.getLoginResult(), log.getFailReason(), log.getLoginTime()))
                .toList();
        return new LoginLogPageVO(total, safePage, safePageSize, records);
    }

    private boolean validPassword(String password) {
        return password.length() >= 8 && password.length() <= 128
                && password.chars().anyMatch(Character::isUpperCase)
                && password.chars().anyMatch(Character::isLowerCase)
                && password.chars().anyMatch(Character::isDigit);
    }

    private void refreshExpiredLock(SysUser user) {
        if (AccountStatus.LOCKED.name().equals(user.getStatus())
                && user.getLockedUntil() != null
                && !user.getLockedUntil().isAfter(LocalDateTime.now())) {
            user.setStatus(AccountStatus.ACTIVE.name());
            user.setFailedLoginCount(0);
            user.setLockedUntil(null);
            userMapper.updateById(user);
        }
    }

    private boolean passwordExpired(LocalDateTime passwordUpdateTime) {
        return passwordUpdateTime == null || passwordUpdateTime.plusDays(90).isBefore(LocalDateTime.now());
    }

    private AccountStatus parseStatus(String value) {
        try {
            return AccountStatus.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_DISABLED,
                    "账号状态异常", HttpStatus.FORBIDDEN);
        }
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(AuthErrorCode.INVALID_CREDENTIALS,
                "工号或密码错误", HttpStatus.UNAUTHORIZED);
    }

    private UserInfoVO toUserInfo(SysUser user) {
        return new UserInfoVO(
                user.getId().toString(),
                user.getEmployeeNo(),
                user.getRealName(),
                user.getEmployeeId() == null ? null : user.getEmployeeId().toString(),
                user.getTokenVersion()
        );
    }
}
