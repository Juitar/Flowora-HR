package com.flowora.hr.modules.auth.security;

import com.flowora.hr.modules.auth.mapper.SysUserMapper;
import com.flowora.hr.modules.auth.service.JwtService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration(proxyBeanMethods = false)
public class AuthSecurityConfiguration {
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService,
                                                      SysUserMapper userMapper,
                                                      StringRedisTemplate redisTemplate,
                                                      PermissionApplicationService permissionApplicationService) {
        return new JwtAuthenticationFilter(jwtService, userMapper, redisTemplate, permissionApplicationService);
    }
}
