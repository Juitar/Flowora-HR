package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.vo.CaptchaVO;

public interface CaptchaService {
    CaptchaVO generate();

    void validateAndConsume(String captchaKey, String captchaCode);
}
