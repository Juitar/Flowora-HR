package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.dto.LoginRequest;
import com.flowora.hr.modules.auth.dto.ChangePasswordRequest;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.mapper.SysLoginLogMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.CaptchaService;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.auth.service.LoginAuditService;
import com.flowora.hr.modules.auth.vo.LoginVO;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTests {
    @Mock private SysUserMapper userMapper;
    @Mock private CaptchaService captchaService;
    @Mock private JwtService jwtService;
    @Mock private LoginAuditService loginAuditService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private PermissionApplicationService permissionApplicationService;
    @Mock private SysLoginLogMapper loginLogMapper;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(userMapper, captchaService, jwtService, loginAuditService,
                passwordEncoder, redisTemplate, loginLogMapper, permissionApplicationService, 5, 30);
    }

    @Test
    void logsInWithEmployeeNumberAndReturnsStringIds() {
        SysUser user = activeUser();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("Password1", user.getPasswordHash())).thenReturn(true);
        when(jwtService.createAccessToken(user)).thenReturn("access-token");
        when(jwtService.getAccessTokenSeconds()).thenReturn(7200L);
        when(permissionApplicationService.getPermissionContext(user.getId())).thenReturn(
                new PermissionContext(user.getId(), user.getEmployeeId(), List.of("EMPLOYEE"),
                        Set.of("auth:user:current"), "SELF", 1, List.of()));

        LoginVO result = service.login(
                new LoginRequest(" 202601005 ", "Password1", "captcha-key", "ABCD"),
                "127.0.0.1", "JUnit");

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.forceChangePassword()).isFalse();
        assertThat(result.userInfo().userId()).isEqualTo("9007199254740993");
        assertThat(result.userInfo().employeeId()).isEqualTo("9007199254740995");
        assertThat(result.roles()).containsExactly("EMPLOYEE");
        assertThat(result.permissions()).containsExactly("auth:user:current");
        assertThat(result.dataScope()).isEqualTo("SELF");
        verify(captchaService).validateAndConsume("captcha-key", "ABCD");
        verify(userMapper).updateById(user);
        verify(loginAuditService).record(user.getId(), "202601005", "127.0.0.1", "JUnit", "SUCCESS", null);
    }

    @Test
    void changingPasswordInvalidatesExistingTokenVersion() {
        SysUser user = activeUser();
        user.setFirstLogin(true);
        user.setStatus(AccountStatus.PASSWORD_EXPIRED.name());
        when(userMapper.selectById(user.getId())).thenReturn(user);
        when(passwordEncoder.matches("Password1", user.getPasswordHash())).thenReturn(true);
        when(passwordEncoder.matches("NewPassword2", user.getPasswordHash())).thenReturn(false);
        when(passwordEncoder.encode("NewPassword2")).thenReturn("new-bcrypt-hash");
        AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getEmployeeId(), user.getEmployeeNo(),
                user.getRealName(), 1, List.of("EMPLOYEE"), Set.of());

        service.changePassword(principal,
                new ChangePasswordRequest("Password1", "NewPassword2", "NewPassword2"));

        assertThat(user.getPasswordHash()).isEqualTo("new-bcrypt-hash");
        assertThat(user.getFirstLogin()).isFalse();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.ACTIVE.name());
        assertThat(user.getTokenVersion()).isEqualTo(2);
        verify(userMapper).updateById(user);
    }

    private SysUser activeUser() {
        SysUser user = new SysUser();
        user.setId(9007199254740993L);
        user.setEmployeeId(9007199254740995L);
        user.setEmployeeNo("202601005");
        user.setRealName("测试员工");
        user.setPasswordHash("bcrypt-hash");
        user.setStatus(AccountStatus.ACTIVE.name());
        user.setFirstLogin(false);
        user.setFailedLoginCount(0);
        user.setTokenVersion(1);
        user.setPasswordUpdateTime(LocalDateTime.now().minusDays(10));
        user.setIsDeleted(false);
        return user;
    }
}
