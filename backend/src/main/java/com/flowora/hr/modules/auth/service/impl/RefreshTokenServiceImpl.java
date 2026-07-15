package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthErrorCode;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.auth.vo.TokenRefreshVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {
    private static final String KEY_PREFIX = "auth:refresh:";
    private static final String USER_INDEX_PREFIX = "auth:refresh:user:";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final SysUserMapper userMapper;
    private final JwtService jwtService;
    private final Duration ttl;

    public RefreshTokenServiceImpl(StringRedisTemplate redisTemplate,
                                   SysUserMapper userMapper,
                                   JwtService jwtService,
                                   @Value("${auth.refresh-token.seconds}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.userMapper = userMapper;
        this.jwtService = jwtService;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    @Override
    public String issue(Long userId, Integer tokenVersion) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenKey = key(rawToken);
        redisTemplate.opsForValue().set(tokenKey, userId + ":" + tokenVersion, ttl);
        String userIndexKey = USER_INDEX_PREFIX + userId;
        redisTemplate.opsForSet().add(userIndexKey, tokenKey);
        redisTemplate.expire(userIndexKey, ttl);
        return rawToken;
    }

    @Override
    public RotationResult rotate(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw invalidRefreshToken();
        }
        String session = redisTemplate.opsForValue().getAndDelete(key(refreshToken));
        if (session == null) {
            throw invalidRefreshToken();
        }

        String[] parts = session.split(":", 2);
        if (parts.length != 2) {
            throw invalidRefreshToken();
        }
        Long userId;
        Integer tokenVersion;
        try {
            userId = Long.valueOf(parts[0]);
            tokenVersion = Integer.valueOf(parts[1]);
        } catch (NumberFormatException exception) {
            throw invalidRefreshToken();
        }
        redisTemplate.opsForSet().remove(USER_INDEX_PREFIX + userId, key(refreshToken));

        SysUser user = userMapper.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())
                || AccountStatus.DISABLED.name().equals(user.getStatus())
                || AccountStatus.LOCKED.name().equals(user.getStatus())
                || !tokenVersion.equals(user.getTokenVersion())) {
            throw invalidRefreshToken();
        }

        String nextRefreshToken = issue(userId, tokenVersion);
        return new RotationResult(nextRefreshToken,
                new TokenRefreshVO(jwtService.createAccessToken(user), jwtService.getAccessTokenSeconds()));
    }

    @Override
    public void revoke(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            String tokenKey = key(refreshToken);
            String session = redisTemplate.opsForValue().get(tokenKey);
            redisTemplate.delete(tokenKey);
            if (session != null) {
                String[] parts = session.split(":", 2);
                if (parts.length == 2) redisTemplate.opsForSet().remove(USER_INDEX_PREFIX + parts[0], tokenKey);
            }
        }
    }

    @Override
    public void revokeAll(Long userId) {
        String indexKey = USER_INDEX_PREFIX + userId;
        java.util.Set<String> keys = redisTemplate.opsForSet().members(indexKey);
        if (keys != null && !keys.isEmpty()) redisTemplate.delete(keys);
        redisTemplate.delete(indexKey);
    }

    private String key(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return KEY_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private BusinessException invalidRefreshToken() {
        return new BusinessException(AuthErrorCode.REFRESH_TOKEN_INVALID,
                "登录状态已失效，请重新登录", HttpStatus.UNAUTHORIZED);
    }
}
