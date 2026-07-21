package com.flowora.hr.modules.permission.model;

public final class PermissionErrorCode {
    public static final int FORBIDDEN = 202001;
    public static final int INVALID_ROLE = 202010;
    public static final int BUILT_IN_ROLE_IMMUTABLE = 202011;
    public static final int ROLE_USER_NOT_FOUND = 2_02_020;
    public static final int ROLE_USER_AMBIGUOUS = 2_02_021;
    public static final int NOT_FOUND = 202404;
    public static final int VERSION_CONFLICT = 202409;

    private PermissionErrorCode() {
    }
}
