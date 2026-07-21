package com.flowora.hr.modules.auth.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.dto.LoginRequest;
import com.flowora.hr.modules.auth.dto.ChangePasswordRequest;
import com.flowora.hr.modules.auth.dto.SecondFactorRequest;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.AuthService;
import com.flowora.hr.modules.auth.service.CaptchaService;
import com.flowora.hr.modules.auth.service.RefreshTokenService;
import com.flowora.hr.modules.auth.service.SecondFactorService;
import com.flowora.hr.modules.auth.vo.CaptchaVO;
import com.flowora.hr.modules.auth.vo.CurrentUserVO;
import com.flowora.hr.modules.auth.vo.LoginVO;
import com.flowora.hr.modules.auth.vo.TokenRefreshVO;
import com.flowora.hr.modules.auth.vo.LoginLogPageVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String REFRESH_COOKIE = "flowora_refresh_token";
    private final CaptchaService captchaService;
    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final SecondFactorService secondFactorService;
    private final boolean cookieSecure;
    private final long refreshTokenSeconds;

    public AuthController(CaptchaService captchaService,
                          AuthService authService,
                          RefreshTokenService refreshTokenService,
                          SecondFactorService secondFactorService,
                          @Value("${auth.refresh-token.cookie-secure}") boolean cookieSecure,
                          @Value("${auth.refresh-token.seconds}") long refreshTokenSeconds) {
        this.captchaService = captchaService;
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.secondFactorService = secondFactorService;
        this.cookieSecure = cookieSecure;
        this.refreshTokenSeconds = refreshTokenSeconds;
    }

    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.success(captchaService.generate());
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request,
                                 HttpServletRequest servletRequest,
                                 HttpServletResponse response) {
        LoginVO result = authService.login(request, clientIp(servletRequest), servletRequest.getHeader("User-Agent"));
        String refreshToken = refreshTokenService.issue(Long.valueOf(result.userInfo().userId()),
                result.userInfo().tokenVersion());
        setRefreshCookie(response, refreshToken, refreshTokenSeconds);
        return Result.success(result);
    }

    @PostMapping("/token/refresh")
    public Result<TokenRefreshVO> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        RefreshTokenService.RotationResult rotation = refreshTokenService.rotate(refreshToken);
        setRefreshCookie(response, rotation.refreshToken(), refreshTokenSeconds);
        return Result.success(rotation.token());
    }

    @GetMapping("/current-user")
    public Result<CurrentUserVO> currentUser(@AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(authService.currentUser(principal));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal AuthPrincipal principal,
                               @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                               HttpServletRequest request,
                               HttpServletResponse response) {
        authService.logout(accessToken(request), principal, clientIp(request), request.getHeader("User-Agent"));
        refreshTokenService.revoke(refreshToken);
        setRefreshCookie(response, "", 0);
        return Result.success(null);
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@AuthenticationPrincipal AuthPrincipal principal,
                                       @Valid @RequestBody ChangePasswordRequest request,
                                       @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                                       HttpServletResponse response) {
        authService.changePassword(principal, request);
        refreshTokenService.revoke(refreshToken);
        setRefreshCookie(response, "", 0);
        return Result.success(null);
    }

    @PostMapping("/second-factor")
    public Result<SecondFactorService.SecondFactorTicket> secondFactor(
            @AuthenticationPrincipal AuthPrincipal principal, @Valid @RequestBody SecondFactorRequest request) {
        return Result.success(secondFactorService.issue(principal.userId(), request));
    }

    @GetMapping("/login-logs/my")
    public Result<LoginLogPageVO> loginLogs(@AuthenticationPrincipal AuthPrincipal principal,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "20") long pageSize) {
        return Result.success(authService.loginLogs(principal, page, pageSize));
    }

    private void setRefreshCookie(HttpServletResponse response, String value, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String accessToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return authorization.substring(7).trim();
    }

    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
