package com.flowora.hr.modules.process.model;

public final class ProcessErrorCode {
    public static final int INSTANCE_NOT_FOUND = 2_06_001;
    public static final int TASK_NOT_FOUND = 2_06_002;
    public static final int PROCESS_TYPE_UNSUPPORTED = 2_06_003;
    public static final int PROCESS_TYPE_UNAVAILABLE = 2_06_011;
    public static final int APPROVER_NOT_FOUND = 2_06_010;
    public static final int DUPLICATE_BUSINESS = 2_06_020;
    public static final int OPERATION_FORBIDDEN = 2_06_030;
    public static final int URGE_TOO_FREQUENT = 2_06_031;
    public static final int URGE_LIMIT_REACHED = 2_06_032;
    public static final int VERSION_CONFLICT = 2_06_041;
    public static final int IDEMPOTENCY_CONFLICT = 2_06_042;
    public static final int OUTBOX_EVENT_NOT_FOUND = 2_06_050;
    public static final int OUTBOX_RETRY_CONFLICT = 2_06_051;
    public static final int OUTBOX_FILTER_INVALID = 2_06_052;
    public static final int STATISTICS_RANGE_INVALID = 2_06_060;
    public static final int QUERY_DATE_RANGE_INVALID = 2_06_061;
    public static final int PENDING_STATISTICS_QUERY_INVALID = 2_06_062;

    private ProcessErrorCode() {
    }
}
