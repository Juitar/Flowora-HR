ALTER TABLE process_task
    ADD COLUMN timeout_strategy VARCHAR(16) NOT NULL DEFAULT 'URGE' AFTER due_time,
    ADD COLUMN timeout_handled_at DATETIME NULL AFTER timeout_strategy;

ALTER TABLE process_history
    DROP CHECK ck_process_history_action,
    ADD CONSTRAINT ck_process_history_action CHECK
        (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'CANCEL', 'URGE', 'ESCALATE', 'TIMEOUT_ESCALATE'));

UPDATE notification_template legacy
SET legacy.template_code = 'PROCESS_URGE',
    legacy.template_name = '审批催办提醒',
    legacy.update_time = CURRENT_TIMESTAMP
WHERE legacy.template_code = 'PROCESS_TASK_URGED'
  AND NOT EXISTS (
      SELECT 1 FROM notification_template canonical
      WHERE canonical.template_code = 'PROCESS_URGE'
  );

UPDATE notification_template legacy
SET legacy.template_code = 'PROCESS_ESCALATED',
    legacy.template_name = '审批超时升级提醒',
    legacy.update_time = CURRENT_TIMESTAMP
WHERE legacy.template_code = 'PROCESS_TASK_ESCALATED'
  AND NOT EXISTS (
      SELECT 1 FROM notification_template canonical
      WHERE canonical.template_code = 'PROCESS_ESCALATED'
  );
