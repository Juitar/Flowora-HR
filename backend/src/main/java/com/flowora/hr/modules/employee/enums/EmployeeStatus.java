package com.flowora.hr.modules.employee.enums;
public enum EmployeeStatus {
    PROBATION(1), REGULAR(2), PENDING_LEAVE(3), RESIGNED(4);
    private final int code;
    EmployeeStatus(int code) { this.code = code; }
    public int code() { return code; }
    public static EmployeeStatus of(int code) {
        for (EmployeeStatus value : values()) if (value.code == code) return value;
        throw new IllegalArgumentException("Unsupported employee status");
    }
}
