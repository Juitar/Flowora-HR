CREATE TABLE process_instance (
    id BIGINT NOT NULL,
    process_type VARCHAR(32) NOT NULL,
    business_key VARCHAR(128) NOT NULL,
    title VARCHAR(128) NOT NULL,
    business_summary TEXT NULL,
    applicant_user_id BIGINT NOT NULL,
    applicant_employee_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'RUNNING',
    version INT NOT NULL DEFAULT 0,
    submitted_at DATETIME NOT NULL,
    completed_at DATETIME NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_process_business (process_type, business_key),
    KEY idx_process_applicant (applicant_user_id, submitted_at),
    KEY idx_process_status (status, submitted_at),
    CONSTRAINT ck_process_instance_status CHECK
        (status IN ('RUNNING', 'APPROVED', 'REJECTED', 'CANCELLED', 'TERMINATED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval process instances';

CREATE TABLE process_task (
    id BIGINT NOT NULL,
    instance_id BIGINT NOT NULL,
    node_key VARCHAR(32) NOT NULL,
    node_name VARCHAR(64) NOT NULL,
    assignee_user_id BIGINT NOT NULL,
    assignee_employee_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    version INT NOT NULL DEFAULT 0,
    due_time DATETIME NULL,
    handled_at DATETIME NULL,
    comment VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_process_task_instance_node (instance_id, node_key),
    KEY idx_process_task_assignee (assignee_user_id, status, create_time),
    CONSTRAINT fk_process_task_instance FOREIGN KEY (instance_id) REFERENCES process_instance (id),
    CONSTRAINT ck_process_task_status CHECK
        (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'ESCALATED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval tasks';

CREATE TABLE process_history (
    id BIGINT NOT NULL,
    instance_id BIGINT NOT NULL,
    task_id BIGINT NULL,
    action VARCHAR(16) NOT NULL,
    operator_user_id BIGINT NOT NULL,
    operator_employee_id BIGINT NULL,
    operator_name VARCHAR(64) NOT NULL,
    comment VARCHAR(500) NULL,
    request_id VARCHAR(64) NOT NULL,
    from_status VARCHAR(16) NULL,
    to_status VARCHAR(16) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_process_history_request (request_id),
    KEY idx_process_history_instance (instance_id, create_time),
    CONSTRAINT fk_process_history_instance FOREIGN KEY (instance_id) REFERENCES process_instance (id),
    CONSTRAINT fk_process_history_task FOREIGN KEY (task_id) REFERENCES process_task (id),
    CONSTRAINT ck_process_history_action CHECK
        (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'CANCEL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval operation history and idempotency records';

-- Align the previously seeded permission URL with the frozen public API contract.
UPDATE sys_permission
SET api_url = '/api/process/**', update_time = CURRENT_TIMESTAMP
WHERE permission_code = 'process:task:list';
