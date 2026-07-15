ALTER TABLE process_outbox_event
    DROP CHECK ck_process_outbox_status,
    ADD COLUMN lock_token VARCHAR(64) NULL AFTER error_message,
    ADD COLUMN locked_until DATETIME NULL AFTER lock_token,
    ADD COLUMN manual_retry_count INT NOT NULL DEFAULT 0 AFTER locked_until,
    ADD COLUMN last_manual_retry_by BIGINT NULL AFTER manual_retry_count,
    ADD COLUMN last_manual_retry_at DATETIME NULL AFTER last_manual_retry_by,
    ADD CONSTRAINT ck_process_outbox_status CHECK
        (status IN ('PENDING', 'PROCESSING', 'PUBLISHED', 'FAILED', 'DEAD'));

CREATE INDEX idx_process_outbox_status_lock
    ON process_outbox_event (status, locked_until, create_time);

INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
SELECT 321000000000000017, NULL, 'process:outbox:manage', '管理审批可靠投递', 'API', 'PROCESS',
       NULL, '/api/process/outbox-events/**', NULL, NULL, 50
WHERE NOT EXISTS (
    SELECT 1 FROM sys_permission WHERE permission_code = 'process:outbox:manage'
);

INSERT INTO sys_role_permission
    (id, role_id, permission_id, creator_id, updater_id)
SELECT 340000000000000002, role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code = 'process:outbox:manage'
WHERE role.role_code = 'SYSTEM_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
