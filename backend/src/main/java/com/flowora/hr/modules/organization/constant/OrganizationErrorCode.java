package com.flowora.hr.modules.organization.constant;

public final class OrganizationErrorCode {
    public static final int PARENT_DEPARTMENT_NOT_FOUND = 203001;
    public static final int DEPARTMENT_LEVEL_EXCEEDED = 203002;
    public static final int DEPARTMENT_CODE_EXISTS = 203003;
    public static final int DEPARTMENT_HAS_EMPLOYEES = 203004;
    public static final int DEPARTMENT_HAS_CHILDREN = 203005;
    public static final int MERGE_SAME_DEPARTMENT = 203006;
    public static final int MERGE_TO_DESCENDANT = 203007;
    public static final int POSITION_SEQUENCE_INVALID = 203010;
    public static final int POSITION_LEVEL_RANGE_INVALID = 203011;
    public static final int POSITION_REFERENCED = 203012;
    public static final int POSITION_PARENT_INVALID = 203013;
    public static final int POSITION_NAME_EXISTS = 203014;
    public static final int NODE_PARENT_INVALID = 203020;
    public static final int NODE_ALREADY_ASSIGNED = 203021;
    public static final int DEPARTMENT_MOVE_CYCLE = 203022;
    public static final int MERGE_LEVEL_EXCEEDED = 203023;
    public static final int EMPLOYEE_NODE_NOT_PARENT = 203024;
    public static final int ORGANIZATION_VERSION_CONFLICT = 203025;
    public static final int ORGANIZATION_DATA_INCONSISTENT = 203026;
    public static final int DEPARTMENT_NOT_FOUND = 203027;
    public static final int POSITION_NOT_FOUND = 203028;
    public static final int DEPARTMENT_MANAGER_INVALID = 203029;
    public static final int INTEGRATION_UNAVAILABLE = 303001;

    private OrganizationErrorCode() {
    }
}
