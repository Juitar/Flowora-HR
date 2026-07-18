ALTER TABLE process_task
    MODIFY COLUMN assignee_user_id BIGINT NULL,
    MODIFY COLUMN assignee_employee_id BIGINT NULL,
    ADD CONSTRAINT ck_process_task_assignee_pair CHECK (
        (assignee_user_id IS NULL AND assignee_employee_id IS NULL)
        OR (assignee_user_id IS NOT NULL AND assignee_employee_id IS NOT NULL)
    );

CREATE TABLE process_task_candidate (
    id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    candidate_user_id BIGINT NOT NULL,
    candidate_employee_id BIGINT NOT NULL,
    role_code VARCHAR(32) NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_data_version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_process_task_candidate_user (task_id, candidate_user_id),
    KEY idx_process_task_candidate_user (candidate_user_id, task_id),
    CONSTRAINT fk_process_task_candidate_task
        FOREIGN KEY (task_id) REFERENCES process_task (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Role-based approval task candidates';
