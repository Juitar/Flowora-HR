package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.model.TokenPayload;
import com.flowora.hr.modules.auth.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtServiceImpl implements JwtService {
    private final SecretKey signingKey;
    private final long accessTokenSeconds;

    public JwtServiceImpl(@Value("${auth.jwt.secret}") String secret,
                          @Value("${auth.jwt.access-token-seconds}") long accessTokenSeconds) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("AUTH_JWT_SECRET 必须至少为 32 字节");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenSeconds = accessTokenSeconds;
    }

    @Override
    public String createAccessToken(SysUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTokenSeconds);
        var builder = Jwts.builder()
                .subject(user.getId().toString())
                .claim("employeeNo", user.getEmployeeNo())
                .claim("tokenVersion", user.getTokenVersion())
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt));
        if (user.getEmployeeId() != null) {
            builder.claim("employeeId", user.getEmployeeId().toString());
        }
        return builder.signWith(signingKey).compact();
    }

    @Override
    public TokenPayload parseAccessToken(String token) {
        Claims claims = Jwts.parser().verifyWith(signingKey).build()
                .parseSignedClaims(token).getPayload();
        String employeeId = claims.get("employeeId", String.class);
        Number tokenVersion = claims.get("tokenVersion", Number.class);
        return new TokenPayload(
                Long.valueOf(claims.getSubject()),
                employeeId == null ? null : Long.valueOf(employeeId),
                claims.get("employeeNo", String.class),
                tokenVersion.intValue(),
                claims.getId(),
                claims.getExpiration().toInstant()
        );
    }

    @Override
    public long getAccessTokenSeconds() {
        return accessTokenSeconds;
    }
}
