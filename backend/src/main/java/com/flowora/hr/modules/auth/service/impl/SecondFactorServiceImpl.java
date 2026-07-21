package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.modules.auth.dto.SecondFactorRequest;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.SecondFactorService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class SecondFactorServiceImpl implements SecondFactorService {
    private static final String PAYSLIP_VIEW = "PAYSLIP_VIEW";
    private static final String KEY_PREFIX = "auth:second-factor:";
    private static final Duration TICKET_TTL = Duration.ofSeconds(300);

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;

    public SecondFactorServiceImpl(SysUserMapper userMapper, PasswordEncoder passwordEncoder,
                                   StringRedisTemplate redisTemplate) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public SecondFactorTicket issue(Long userId, SecondFactorRequest request) {
        requirePayslipPurpose(request.purpose(), request.businessId());
        SysUser user = userMapper.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) {
            throw new BusinessException(AuthErrorCode.ACCESS_TOKEN_INVALID, "登录状态已失效");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(AuthErrorCode.CURRENT_PASSWORD_INVALID, "验证密码错误");
        }
        String ticket = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(KEY_PREFIX + ticket,
                userId + "|" + request.purpose() + "|" + request.businessId(), TICKET_TTL);
        return new SecondFactorTicket(ticket, TICKET_TTL.toSeconds());
    }

    @Override
    public void consume(String ticket, Long userId, String purpose, Long businessId) {
        requirePayslipPurpose(purpose, businessId);
        if (ticket == null || ticket.isBlank()) {
            throw invalidTicket();
        }
        String value = redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + ticket);
        if (value == null) {
            throw invalidTicket();
        }
        String[] parts = value.split("\\|", -1);
        if (parts.length != 3) {
            throw invalidTicket();
        }
        if (!String.valueOf(userId).equals(parts[0]) || !purpose.equals(parts[1])
                || !String.valueOf(businessId).equals(parts[2])) {
            throw new BusinessException(AuthErrorCode.SECOND_FACTOR_TICKET_MISMATCH,
                    "二次验证凭证与当前用户或业务对象不匹配");
        }
    }

    private void requirePayslipPurpose(String purpose, Long businessId) {
        if (!PAYSLIP_VIEW.equals(purpose) || businessId == null || businessId <= 0) {
            throw new BusinessException(ErrorCodes.INVALID_REQUEST, "二次验证用途或业务对象无效");
        }
    }

    private BusinessException invalidTicket() {
        return new BusinessException(AuthErrorCode.SECOND_FACTOR_TICKET_INVALID, "二次验证凭证过期或无效");
    }
}
