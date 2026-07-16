-- Restrict the management attendance workspace to HR specialists and department managers.
-- Employee self-service attendance actions remain unchanged and continue through the profile workspace.

UPDATE sys_role_permission role_permission
JOIN sys_role role ON role.id = role_permission.role_id
JOIN sys_permission permission ON permission.id = role_permission.permission_id
SET role_permission.is_deleted = 1,
    role_permission.updater_id = 0,
    role_permission.update_time = CURRENT_TIMESTAMP
WHERE role.role_code IN (
        'EMPLOYEE', 'FINANCE_SPECIALIST', 'SYSTEM_ADMIN', 'CEO'
    )
  AND role.status = 1
  AND role.is_deleted = 0
  AND permission.permission_code IN (
        'menu:attendance', 'att:record:view'
    )
  AND permission.status = 1
  AND permission.is_deleted = 0
  AND role_permission.is_deleted = 0;

UPDATE sys_role
SET permission_version = permission_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code IN (
        'EMPLOYEE', 'FINANCE_SPECIALIST', 'SYSTEM_ADMIN', 'CEO'
    )
  AND status = 1
  AND is_deleted = 0;

UPDATE sys_user user_account
SET token_version = token_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE user_account.is_deleted = 0
  AND EXISTS (
      SELECT 1
      FROM sys_user_role user_role
      JOIN sys_role role ON role.id = user_role.role_id
      WHERE user_role.user_id = user_account.id
        AND user_role.is_deleted = 0
        AND role.role_code IN (
            'EMPLOYEE', 'FINANCE_SPECIALIST', 'SYSTEM_ADMIN', 'CEO'
        )
        AND role.status = 1
        AND role.is_deleted = 0
  );
