package com.flowora.hr.modules.auth.security;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AccountStatus;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.model.TokenPayload;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final String BLACKLIST_PREFIX = "auth:blacklist:";

    private final JwtService jwtService;
    private final SysUserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final PermissionApplicationService permissionApplicationService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   SysUserMapper userMapper,
                                   StringRedisTemplate redisTemplate,
                                   PermissionApplicationService permissionApplicationService) {
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.redisTemplate = redisTemplate;
        this.permissionApplicationService = permissionApplicationService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = bearerToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            authenticate(token, request);
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(String token, HttpServletRequest request) {
        try {
            TokenPayload payload = jwtService.parseAccessToken(token);
            if (Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + payload.jti()))) {
                return;
            }
            SysUser user = userMapper.selectById(payload.userId());
            if (!validUser(user, payload)) {
                return;
            }
            if (AccountStatus.PASSWORD_EXPIRED.name().equals(user.getStatus())
                    && !passwordChangeAllowedPath(request)) {
                return;
            }
            PermissionContext context = permissionApplicationService.getPermissionContext(user.getId());
            AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getEmployeeId(), user.getEmployeeNo(),
                    user.getRealName(), user.getTokenVersion(), context.roleCodes(), context.permissionCodes());
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(principal, token,
                            context.permissionCodes().stream().map(SimpleGrantedAuthority::new).toList()));
        } catch (JwtException | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean passwordChangeAllowedPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals("/api/auth/current-user")
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/password");
    }

    private boolean validUser(SysUser user, TokenPayload payload) {
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())
                || !user.getEmployeeNo().equals(payload.employeeNo())
                || !user.getTokenVersion().equals(payload.tokenVersion())) {
            return false;
        }
        return AccountStatus.ACTIVE.name().equals(user.getStatus())
                || AccountStatus.PASSWORD_EXPIRED.name().equals(user.getStatus());
    }

    private String bearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
