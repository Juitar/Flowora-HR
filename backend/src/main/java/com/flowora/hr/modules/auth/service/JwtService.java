package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.entity.SysUser;
import com.flowora.hr.modules.auth.model.TokenPayload;

public interface JwtService {
    String createAccessToken(SysUser user);

    TokenPayload parseAccessToken(String token);

    long getAccessTokenSeconds();
}
