package com.flowora.hr.modules.auth.vo;

public record TokenRefreshVO(String accessToken, long expiresIn) {
}
