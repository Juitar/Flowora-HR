-- Grant HR the salary workspace and the salary/report capabilities required by V2.
-- Existing permission resources are reused; this migration only repairs role bindings.

UPDATE sys_role_permission role_permission
JOIN sys_role role ON role.id = role_permission.role_id
JOIN sys_permission permission ON permission.id = role_permission.permission_id
SET role_permission.is_deleted = 0,
    role_permission.updater_id = 0,
    role_permission.update_time = CURRENT_TIMESTAMP
WHERE role.role_code = 'HR_SPECIALIST'
  AND role.is_deleted = 0
  AND permission.is_deleted = 0
  AND role_permission.is_deleted <> 0
  AND permission.permission_code IN (
      'menu:salary',
      'salary:account:manage',
      'salary:item:manage',
      'salary:batch:create',
      'salary:batch:calculate',
      'salary:batch:submit',
      'salary:batch:audit',
      'salary:payslip:publish',
      'report:dept:view',
      'report:salary:export',
      'report:decision:view'
  );

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 365000000000000000 + ROW_NUMBER() OVER (ORDER BY permission.id),
       role.id,
       permission.id,
       0,
       0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'menu:salary',
    'salary:account:manage',
    'salary:item:manage',
    'salary:batch:create',
    'salary:batch:calculate',
    'salary:batch:submit',
    'salary:batch:audit',
    'salary:payslip:publish',
    'report:dept:view',
    'report:salary:export',
    'report:decision:view'
)
WHERE role.role_code = 'HR_SPECIALIST'
  AND role.status = 1
  AND role.is_deleted = 0
  AND permission.status = 1
  AND permission.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

UPDATE sys_role
SET permission_version = permission_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code = 'HR_SPECIALIST'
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
        AND role.role_code = 'HR_SPECIALIST'
        AND role.status = 1
        AND role.is_deleted = 0
  );
