CREATE TABLE sal_salary_account (
    id BIGINT NOT NULL,
    account_name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    scope_type VARCHAR(30) NOT NULL COMMENT 'DEPT/POSITION/LEVEL/EMPLOYEE',
    scope_values JSON NOT NULL,
    effective_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_sal_account_status_effective (status, effective_date, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资账套';

CREATE TABLE sal_salary_item (
    id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    item_type VARCHAR(30) NOT NULL COMMENT 'EARNING/DEDUCTION/TAX/NET',
    formula_expression VARCHAR(1000) NULL,
    default_amount DECIMAL(12, 2) NULL,
    is_editable TINYINT NOT NULL DEFAULT 0,
    sort_order INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    is_deleted TINYINT NOT NULL DEFAULT 0,
    system_item_type VARCHAR(30) GENERATED ALWAYS AS (
        CASE WHEN item_type IN ('TAX', 'NET') AND is_deleted = 0 THEN item_type ELSE NULL END
    ) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_account_item_code (account_id, item_code),
    UNIQUE KEY uk_account_system_item_type (account_id, system_item_type),
    KEY idx_sal_item_account_order (account_id, sort_order, status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资项';

CREATE TABLE sal_salary_batch (
    id BIGINT NOT NULL,
    salary_month CHAR(7) NOT NULL,
    batch_name VARCHAR(100) NOT NULL,
    business_code VARCHAR(64) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    employee_scope VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_gross_salary DECIMAL(14, 2) NOT NULL DEFAULT 0,
    total_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    total_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    total_net_salary DECIMAL(14, 2) NOT NULL DEFAULT 0,
    process_instance_id BIGINT NULL,
    submit_round INT NOT NULL DEFAULT 0,
    last_approval_result VARCHAR(20) NULL,
    last_approval_reason VARCHAR(500) NULL,
    last_approval_time DATETIME NULL,
    creator_id BIGINT NOT NULL,
    submitter_id BIGINT NULL,
    calculate_time DATETIME NULL,
    retry_count INT NOT NULL DEFAULT 0,
    last_failure_type VARCHAR(30) NULL,
    last_failure_message VARCHAR(500) NULL,
    next_retry_time DATETIME NULL,
    blocked_time DATETIME NULL,
    submit_time DATETIME NULL,
    approve_time DATETIME NULL,
    publish_time DATETIME NULL,
    paid_time DATETIME NULL,
    paid_operator_id BIGINT NULL,
    payment_reference VARCHAR(128) NULL,
    version INT NOT NULL DEFAULT 0,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_salary_month_batch (salary_month, batch_name),
    UNIQUE KEY uk_sal_batch_business_code (business_code),
    UNIQUE KEY uk_sal_batch_request_id (request_id),
    KEY idx_sal_batch_month_status (salary_month, status, is_deleted),
    KEY idx_sal_batch_retry (status, next_retry_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资批次';

CREATE TABLE sal_salary_batch_member (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sal_batch_member (batch_id, employee_id),
    KEY idx_sal_batch_member_employee (employee_id, batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资批次员工范围快照';

CREATE TABLE sal_salary_calculation_attempt (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    attempt_no INT NOT NULL,
    trigger_type VARCHAR(20) NOT NULL COMMENT 'MANUAL/AUTO',
    status VARCHAR(20) NOT NULL COMMENT 'RUNNING/SUCCEEDED/FAILED',
    failure_type VARCHAR(30) NULL COMMENT 'TECHNICAL/BUSINESS',
    error_code VARCHAR(64) NULL,
    error_message VARCHAR(500) NULL,
    handling_remark VARCHAR(500) NULL,
    started_time DATETIME NOT NULL,
    finished_time DATETIME NULL,
    operator_id BIGINT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_attempt_no (batch_id, attempt_no),
    KEY idx_sal_attempt_status (batch_id, status, started_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='算薪尝试记录';

CREATE TABLE sal_salary_profile_snapshot (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    base_salary DECIMAL(12, 2) NOT NULL,
    position_allowance DECIMAL(12, 2) NOT NULL DEFAULT 0,
    performance_base DECIMAL(12, 2) NOT NULL DEFAULT 0,
    probation_ratio DECIMAL(5, 4) NOT NULL DEFAULT 1.0000,
    social_security_base DECIMAL(12, 2) NOT NULL DEFAULT 0,
    social_security_rate DECIMAL(7, 6) NOT NULL DEFAULT 0,
    housing_fund_base DECIMAL(12, 2) NOT NULL DEFAULT 0,
    housing_fund_rate DECIMAL(7, 6) NOT NULL DEFAULT 0,
    effective_start_date DATE NOT NULL,
    effective_end_date DATE NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sal_profile_snapshot_batch_employee (batch_id, employee_id),
    KEY idx_sal_profile_snapshot_account (account_id, batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='算薪使用的员工薪资档案取值快照';

CREATE TABLE sal_salary_detail (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    source_type VARCHAR(30) NOT NULL COMMENT 'FIXED/FORMULA/MANUAL/ATTENDANCE/TAX',
    formula_snapshot VARCHAR(1000) NULL,
    remark VARCHAR(500) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_employee_item (batch_id, employee_id, item_code),
    KEY idx_sal_detail_employee (employee_id, batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资明细';

CREATE TABLE sal_payslip (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    salary_month CHAR(7) NOT NULL,
    gross_salary DECIMAL(12, 2) NOT NULL,
    deduction_amount DECIMAL(12, 2) NOT NULL,
    tax_amount DECIMAL(12, 2) NOT NULL,
    net_salary DECIMAL(12, 2) NOT NULL,
    calculation_status VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/WARN/ANOMALY',
    anomaly_message VARCHAR(500) NULL,
    publish_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/READ',
    first_read_time DATETIME NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_salary_month (employee_id, salary_month),
    KEY idx_sal_payslip_batch (batch_id, publish_status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工资条';

CREATE TABLE sal_tax_accumulation (
    id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    tax_year INT NOT NULL,
    accumulated_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    accumulated_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    accumulated_special_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    accumulated_taxable_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    accumulated_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    accumulated_paid_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_tax_year (employee_id, tax_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个税累计';

CREATE TABLE sal_adjustment (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    item_code VARCHAR(50) NOT NULL,
    before_amount DECIMAL(12, 2) NOT NULL,
    after_amount DECIMAL(12, 2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    operator_id BIGINT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_sal_adjustment_batch_employee (batch_id, employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资调整记录';

CREATE TABLE sal_callback_event_consumption (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    process_instance_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    processed_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sal_callback_event_id (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资审批回调消费幂等记录';
