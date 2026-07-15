package com.flowora.hr.modules.auth.model;

public final class AuthErrorCode {
    public static final int CAPTCHA_INVALID = 2_01_001;
    public static final int INVALID_CREDENTIALS = 2_01_002;
    public static final int ACCOUNT_LOCKED = 2_01_003;
    public static final int ACCOUNT_DISABLED = 2_01_004;
    public static final int ACCESS_TOKEN_INVALID = 2_01_005;
    public static final int REFRESH_TOKEN_INVALID = 2_01_006;
    public static final int CURRENT_PASSWORD_INVALID = 2_01_007;
    public static final int PASSWORD_POLICY_INVALID = 2_01_008;
    public static final int ACCOUNT_BINDING_CONFLICT = 2_01_011;
    public static final int USER_NOT_FOUND = 2_01_012;
    public static final int ACCOUNT_EFFECTIVE_TIME_INVALID = 2_01_013;
    public static final int DEFAULT_ROLE_UNAVAILABLE = 2_01_014;
    public static final int ACCOUNT_OPERATION_FORBIDDEN = 2_01_015;
    public static final int SECOND_FACTOR_TICKET_INVALID = 2_01_020;
    public static final int SECOND_FACTOR_TICKET_MISMATCH = 2_01_021;
    public static final int SECOND_FACTOR_TICKET_CONSUMED = 2_01_022;

    private AuthErrorCode() {
    }
}
