package com.flowora.hr.modules.auth.vo;

public record CaptchaVO(String captchaKey, String imageBase64, long expiresIn) {
}
