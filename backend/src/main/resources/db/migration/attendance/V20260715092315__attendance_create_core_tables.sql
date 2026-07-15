CREATE TABLE att_attendance_group (
    id BIGINT NOT NULL,
    group_name VARCHAR(100) NOT NULL,
    work_type VARCHAR(30) NOT NULL COMMENT 'FIXED/FLEXIBLE/FIELD',
    work_start_time TIME NULL,
    work_end_time TIME NULL,
    checkin_start_time TIME NULL,
    checkout_end_time TIME NULL,
    flexible_minutes INT NULL,
    late_threshold_minutes INT NOT NULL DEFAULT 15,
    early_leave_threshold_minutes INT NOT NULL DEFAULT 15,
    need_gps TINYINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_att_group_status (status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤组';

CREATE TABLE att_group_scope (
    id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    scope_type VARCHAR(20) NOT NULL COMMENT 'DEPARTMENT/POSITION/EMPLOYEE',
    scope_id BIGINT NOT NULL,
    effective_start_date DATE NOT NULL,
    effective_end_date DATE NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    active_scope_identity VARCHAR(200) GENERATED ALWAYS AS (
        CASE WHEN is_deleted = 0 THEN CONCAT(group_id, ':', scope_type, ':', scope_id, ':', effective_start_date)
             ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_group_scope_effective (active_scope_identity),
    KEY idx_att_scope_target (scope_type, scope_id, effective_start_date, effective_end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤组适用范围规则';

CREATE TABLE att_work_calendar (
    id BIGINT NOT NULL,
    calendar_date DATE NOT NULL,
    day_type VARCHAR(20) NOT NULL COMMENT 'WORKDAY/REST_DAY/HOLIDAY',
    holiday_name VARCHAR(100) NULL,
    remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_calendar_date (calendar_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公司工作日历';

CREATE TABLE att_employee_shift_calendar (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    shift_date DATE NOT NULL,
    attendance_group_id BIGINT NOT NULL,
    shift_type VARCHAR(20) NOT NULL COMMENT 'FIXED/FLEXIBLE',
    on_duty_time TIME NULL,
    off_duty_time TIME NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' COMMENT 'SCHEDULED/CANCELED',
    remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_shift_date (employee_id, shift_date),
    KEY idx_att_shift_group_date (attendance_group_id, shift_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工排班日历';

CREATE TABLE att_group_member (
    id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    effective_start_date DATE NOT NULL,
    effective_end_date DATE NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    active_member_identity VARCHAR(160) GENERATED ALWAYS AS (
        CASE WHEN is_deleted = 0 THEN CONCAT(employee_id, ':', effective_start_date) ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_effective (active_member_identity),
    KEY idx_att_member_group_effective (group_id, effective_start_date, effective_end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤组成员快照';

CREATE TABLE att_group_point (
    id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    point_name VARCHAR(100) NOT NULL,
    longitude DECIMAL(10, 6) NOT NULL,
    latitude DECIMAL(10, 6) NOT NULL,
    radius_meters INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_att_point_group (group_id, status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤组打卡点';

CREATE TABLE att_record (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    check_type VARCHAR(20) NOT NULL COMMENT 'ON_DUTY/OFF_DUTY',
    check_time DATETIME NOT NULL,
    longitude DECIMAL(10, 6) NULL,
    latitude DECIMAL(10, 6) NULL,
    device_id VARCHAR(100) NULL,
    status VARCHAR(20) NOT NULL COMMENT 'NORMAL/ABNORMAL/REPAIRED/CONFIRMED',
    abnormal_reason VARCHAR(255) NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_date_type (employee_id, work_date, check_type, is_deleted),
    KEY idx_employee_date (employee_id, work_date),
    KEY idx_work_date (work_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打卡记录';

CREATE TABLE att_leave_request (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    leave_type VARCHAR(30) NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    duration_hours DECIMAL(8, 2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    attachment_id BIGINT NULL,
    request_id VARCHAR(64) NOT NULL,
    business_code VARCHAR(64) NOT NULL,
    process_instance_id BIGINT NULL,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    submit_time DATETIME NULL,
    approve_time DATETIME NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_leave_request_id (request_id),
    UNIQUE KEY uk_att_leave_business_code (business_code),
    KEY idx_att_leave_employee_status (employee_id, approval_status, start_time),
    KEY idx_att_leave_process (process_instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假申请';

CREATE TABLE att_overtime_request (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    duration_hours DECIMAL(8, 2) NOT NULL,
    convert_type VARCHAR(20) NOT NULL COMMENT 'PAY/COMP_TIME',
    reason VARCHAR(500) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    business_code VARCHAR(64) NOT NULL,
    process_instance_id BIGINT NULL,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    submit_time DATETIME NULL,
    approve_time DATETIME NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_overtime_request_id (request_id),
    UNIQUE KEY uk_att_overtime_business_code (business_code),
    KEY idx_att_overtime_employee_status (employee_id, approval_status, start_time),
    KEY idx_att_overtime_process (process_instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='加班申请';

CREATE TABLE att_repair_request (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    check_type VARCHAR(20) NOT NULL COMMENT 'ON_DUTY/OFF_DUTY',
    repair_time DATETIME NOT NULL,
    repair_month CHAR(7) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    business_code VARCHAR(64) NOT NULL,
    process_instance_id BIGINT NULL,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    submit_time DATETIME NULL,
    approve_time DATETIME NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_repair_request_id (request_id),
    UNIQUE KEY uk_att_repair_business_code (business_code),
    KEY idx_repair_employee_month (employee_id, repair_month, is_deleted),
    KEY idx_att_repair_process (process_instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='补卡申请';

CREATE TABLE att_leave_balance (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    leave_type VARCHAR(30) NOT NULL,
    year INT NOT NULL,
    total_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    used_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    frozen_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    remaining_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_leave_year (employee_id, leave_type, year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='假期余额';

CREATE TABLE att_leave_balance_detail (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    leave_type VARCHAR(30) NOT NULL,
    balance_year INT NOT NULL,
    source_type VARCHAR(30) NOT NULL COMMENT 'OVERTIME/ANNUAL_INIT/MANUAL_ADJUST',
    source_id BIGINT NOT NULL,
    grant_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    used_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    frozen_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    remaining_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    expire_time DATETIME NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'VALID' COMMENT 'VALID/EXPIRED/USED_UP',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_balance_detail_source
        (employee_id, leave_type, balance_year, source_type, source_id),
    KEY idx_att_balance_detail_expire (leave_type, status, expire_time),
    KEY idx_att_balance_detail_employee (employee_id, leave_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='假期余额明细';

CREATE TABLE att_annual_leave_lifecycle_consumption (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(30) NOT NULL COMMENT 'ONBOARDING_EFFECTIVE/YEAR_FIRST_EFFECTIVE/DEPARTURE_EFFECTIVE',
    employee_id BIGINT NOT NULL,
    hire_date DATE NOT NULL,
    effective_date DATE NOT NULL,
    balance_year INT NOT NULL,
    entitlement_hours DECIMAL(8, 2) NOT NULL,
    remaining_hours DECIMAL(8, 2) NOT NULL,
    overdraw_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    manual_salary_adjustment_required TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '离职重算存在超用年假时需由HR人工录入薪资调整',
    processed_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_annual_lifecycle_event (event_id),
    KEY idx_att_annual_lifecycle_employee (employee_id, balance_year, processed_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工生命周期年假生效事件幂等记录';

CREATE TABLE att_daily_summary (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    on_duty_time DATETIME NULL,
    off_duty_time DATETIME NULL,
    late_minutes INT NOT NULL DEFAULT 0,
    early_leave_minutes INT NOT NULL DEFAULT 0,
    absence_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    leave_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    overtime_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    attendance_result VARCHAR(30) NOT NULL,
    calc_time DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_work_date (employee_id, work_date),
    KEY idx_att_daily_date_result (work_date, attendance_result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤日报';

CREATE TABLE att_monthly_summary (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    summary_month CHAR(7) NOT NULL,
    work_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    actual_work_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    late_count INT NOT NULL DEFAULT 0,
    late_minutes INT NOT NULL DEFAULT 0,
    early_leave_count INT NOT NULL DEFAULT 0,
    early_leave_minutes INT NOT NULL DEFAULT 0,
    absence_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    leave_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    paid_leave_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    unpaid_leave_days DECIMAL(6, 2) NOT NULL DEFAULT 0,
    overtime_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    comp_time_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    payable_overtime_hours DECIMAL(8, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED' COMMENT 'GENERATED/REVIEWING/CONFIRMED/LOCKED',
    locked_by_salary_batch_id BIGINT NULL COMMENT '持有月报锁的薪资批次 ID',
    lock_time DATETIME NULL,
    reviewer_id BIGINT NULL,
    review_time DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_month (employee_id, summary_month),
    KEY idx_att_month_status (summary_month, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤月报';

CREATE TABLE att_monthly_lock_operation (
    id BIGINT NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    employee_id BIGINT NOT NULL,
    summary_month CHAR(7) NOT NULL,
    salary_batch_id BIGINT NOT NULL,
    operation_type VARCHAR(20) NOT NULL COMMENT 'LOCK/UNLOCK',
    processed_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_monthly_lock_request (request_id),
    KEY idx_att_monthly_lock_target (employee_id, summary_month, salary_batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤月报锁定操作幂等记录';

CREATE TABLE att_callback_event_consumption (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    process_instance_id BIGINT NOT NULL,
    business_type VARCHAR(30) NOT NULL COMMENT 'LEAVE/OVERTIME/REPAIR',
    business_id BIGINT NOT NULL,
    processed_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_callback_event_id (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤审批回调消费幂等记录';

CREATE TABLE att_summary_recalc_pending (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    business_type VARCHAR(30) NOT NULL COMMENT 'LEAVE/OVERTIME/REPAIR',
    business_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    summary_month CHAR(7) NOT NULL,
    affected_start_date DATE NOT NULL,
    affected_end_date DATE NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RESOLVED',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_time DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_att_recalc_pending_event_month (event_id, summary_month),
    KEY idx_att_recalc_pending_month_status (employee_id, summary_month, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='锁定月报的待重算事项';
