ALTER TABLE process_history
    DROP CHECK ck_process_history_action,
    ADD CONSTRAINT ck_process_history_action CHECK
        (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'CANCEL', 'URGE', 'ESCALATE'));

CREATE INDEX idx_process_task_timeout
    ON process_task (status, due_time, id);
