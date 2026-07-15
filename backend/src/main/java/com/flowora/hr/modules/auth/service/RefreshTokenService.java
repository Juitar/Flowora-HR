package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.vo.TokenRefreshVO;

public interface RefreshTokenService {
    String issue(Long userId, Integer tokenVersion);

    RotationResult rotate(String refreshToken);

    void revoke(String refreshToken);

    void revokeAll(Long userId);

    record RotationResult(String refreshToken, TokenRefreshVO token) {
    }
}
