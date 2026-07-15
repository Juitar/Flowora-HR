ALTER TABLE sal_salary_batch
    ADD COLUMN canceled_time DATETIME NULL AFTER payment_reference,
    ADD COLUMN cancel_operator_id BIGINT NULL AFTER canceled_time,
    ADD COLUMN cancel_reason VARCHAR(500) NULL AFTER cancel_operator_id;

CREATE TABLE sal_tax_accumulation_contribution (
    id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    tax_year INT NOT NULL,
    before_accumulated_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    before_accumulated_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    before_accumulated_special_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    before_accumulated_taxable_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    before_accumulated_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    before_accumulated_paid_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_special_deduction DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_taxable_income DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    after_accumulated_paid_tax DECIMAL(14, 2) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sal_tax_contribution_batch_employee (batch_id, employee_id),
    KEY idx_sal_tax_contribution_employee_year (employee_id, tax_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资批次个税累计贡献快照';

CREATE TABLE sal_batch_cancel_operation (
    id BIGINT NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    batch_id BIGINT NOT NULL,
    expected_version INT NOT NULL,
    operator_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    processed_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sal_batch_cancel_request (request_id),
    KEY idx_sal_batch_cancel_batch (batch_id, processed_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='薪资批次撤销幂等与审计记录';

ALTER TABLE sal_payslip
    DROP INDEX uk_employee_salary_month,
    ADD COLUMN active_employee_id BIGINT GENERATED ALWAYS AS (
        CASE WHEN is_deleted = 0 THEN employee_id ELSE NULL END
    ) STORED AFTER employee_id,
    ADD UNIQUE KEY uk_active_employee_salary_month (active_employee_id, salary_month);
