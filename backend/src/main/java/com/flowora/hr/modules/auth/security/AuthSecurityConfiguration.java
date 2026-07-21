package com.flowora.hr.modules.auth.security;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

@Configuration(proxyBeanMethods = false)
public class AuthSecurityConfiguration {
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService,
                                                      SysUserMapper userMapper,
                                                      StringRedisTemplate redisTemplate,
                                                      PermissionApplicationService permissionApplicationService) {
        return new JwtAuthenticationFilter(jwtService, userMapper, redisTemplate, permissionApplicationService);
    }

    @Bean
    CurrentUserProvider currentUserProvider() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()
                    || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
                throw new BusinessException(ErrorCodes.FORBIDDEN, "未获取到当前登录用户");
            }
            Set<String> authorities = principal.permissionCodes() == null
                    ? Set.of() : Set.copyOf(principal.permissionCodes());
            return new CurrentUser(principal.userId(), principal.employeeId(), principal.employeeNo(), authorities);
        };
    }
}
