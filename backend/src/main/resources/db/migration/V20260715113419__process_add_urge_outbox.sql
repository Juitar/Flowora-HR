ALTER TABLE process_history
    DROP CHECK ck_process_history_action,
    ADD CONSTRAINT ck_process_history_action CHECK
        (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'CANCEL', 'URGE'));

CREATE INDEX idx_process_history_task_action_time
    ON process_history (task_id, action, create_time);

CREATE TABLE process_outbox_event (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(32) NOT NULL,
    aggregate_id BIGINT NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload_json JSON NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_time DATETIME NULL,
    published_at DATETIME NULL,
    error_message VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_process_outbox_event_id (event_id),
    KEY idx_process_outbox_status_retry (status, next_retry_time, create_time),
    KEY idx_process_outbox_aggregate (aggregate_type, aggregate_id),
    CONSTRAINT ck_process_outbox_status CHECK
        (status IN ('PENDING', 'PUBLISHED', 'FAILED', 'DEAD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval domain events awaiting reliable delivery';

-- Urging is a self-service action of the applicant. Every account already owns
-- the EMPLOYEE baseline role, so granting the button permission to that role
-- keeps authorization explicit without hard-coding business roles in Java.
INSERT INTO sys_role_permission
    (id, role_id, permission_id, creator_id, updater_id)
SELECT 340000000000000001, role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code = 'process:task:urge'
WHERE role.role_code = 'EMPLOYEE'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
