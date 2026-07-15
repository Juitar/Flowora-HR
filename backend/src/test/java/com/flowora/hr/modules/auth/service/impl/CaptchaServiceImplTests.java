package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.vo.CaptchaVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaptchaServiceImplTests {
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private CaptchaServiceImpl service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new CaptchaServiceImpl(redisTemplate, 300);
    }

    @Test
    void generatesDirectlyRenderablePngDataUrl() {
        CaptchaVO result = service.generate();

        assertThat(result.captchaKey()).isNotBlank();
        assertThat(result.imageBase64()).startsWith("data:image/png;base64,");
        assertThat(result.expiresIn()).isEqualTo(300);
        verify(valueOperations).set(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(Duration.ofSeconds(300)));
    }

    @Test
    void consumesCaptchaIgnoringLetterCase() {
        when(valueOperations.getAndDelete("auth:captcha:key-1")).thenReturn("A2BC");

        service.validateAndConsume("key-1", "a2bc");

        verify(valueOperations).getAndDelete("auth:captcha:key-1");
    }

    @Test
    void rejectsMissingCaptcha() {
        when(valueOperations.getAndDelete("auth:captcha:missing")).thenReturn(null);

        assertThatThrownBy(() -> service.validateAndConsume("missing", "AAAA"))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo(AuthErrorCode.CAPTCHA_INVALID));
    }
}
