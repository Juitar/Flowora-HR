package com.flowora.hr.modules.auth.service;

import com.flowora.hr.modules.auth.dto.LoginRequest;
import com.flowora.hr.modules.auth.dto.ChangePasswordRequest;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.vo.CurrentUserVO;
import com.flowora.hr.modules.auth.vo.LoginVO;
import com.flowora.hr.modules.auth.vo.LoginLogPageVO;

public interface AuthService {
    LoginVO login(LoginRequest request, String ip, String userAgent);

    CurrentUserVO currentUser(AuthPrincipal principal);

    void logout(String accessToken, AuthPrincipal principal, String ip, String userAgent);

    void changePassword(AuthPrincipal principal, ChangePasswordRequest request);

    LoginLogPageVO loginLogs(AuthPrincipal principal, long page, long pageSize);
}
