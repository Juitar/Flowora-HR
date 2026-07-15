package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.dto.SecondFactorRequest;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecondFactorServiceImplTests {
    @Mock private SysUserMapper users;
    @Mock private PasswordEncoder passwords;
    @Mock private StringRedisTemplate redis;
    @Mock private ValueOperations<String, String> values;
    private SecondFactorServiceImpl service;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        service = new SecondFactorServiceImpl(users, passwords, redis);
    }

    @Test
    void issuesFiveMinuteTicketForVerifiedCurrentUser() {
        SysUser user = new SysUser();
        user.setId(9L);
        user.setPasswordHash("hash");
        user.setIsDeleted(false);
        when(users.selectById(9L)).thenReturn(user);
        when(passwords.matches("Password1", "hash")).thenReturn(true);

        var result = service.issue(9L, new SecondFactorRequest("PAYSLIP_VIEW", 88L, "Password1", "request-1"));

        assertThat(result.ticket()).isNotBlank();
        assertThat(result.expiresIn()).isEqualTo(300);
        verify(values).set(startsWith("auth:second-factor:"), eq("9|PAYSLIP_VIEW|88"), eq(Duration.ofSeconds(300)));
    }

    @Test
    void consumesTicketOnlyForMatchingUserPurposeAndPayslip() {
        when(values.getAndDelete("auth:second-factor:ticket-1")).thenReturn("9|PAYSLIP_VIEW|88");

        service.consume("ticket-1", 9L, "PAYSLIP_VIEW", 88L);

        verify(values).getAndDelete("auth:second-factor:ticket-1");
    }

    @Test
    void rejectsExpiredAndMismatchedTickets() {
        when(values.getAndDelete("auth:second-factor:missing")).thenReturn(null);
        assertThatThrownBy(() -> service.consume("missing", 9L, "PAYSLIP_VIEW", 88L))
                .isInstanceOfSatisfying(BusinessException.class,
                        error -> assertThat(error.getCode()).isEqualTo(AuthErrorCode.SECOND_FACTOR_TICKET_INVALID));

        when(values.getAndDelete("auth:second-factor:other")).thenReturn("10|PAYSLIP_VIEW|88");
        assertThatThrownBy(() -> service.consume("other", 9L, "PAYSLIP_VIEW", 88L))
                .isInstanceOfSatisfying(BusinessException.class,
                        error -> assertThat(error.getCode()).isEqualTo(AuthErrorCode.SECOND_FACTOR_TICKET_MISMATCH));
    }
}
