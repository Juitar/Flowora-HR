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

ALTER TABLE process_history
    DROP CHECK ck_process_history_action,
    ADD CONSTRAINT ck_process_history_action CHECK
        (action IN ('SUBMIT', 'APPROVE', 'REJECT', 'CANCEL', 'URGE', 'ESCALATE'));

CREATE INDEX idx_process_task_timeout
    ON process_task (status, due_time, id);
