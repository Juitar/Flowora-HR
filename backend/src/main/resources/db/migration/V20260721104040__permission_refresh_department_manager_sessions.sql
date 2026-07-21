-- Keep role and account authorization versions consistent with the menu revocation.
UPDATE sys_role
SET permission_version = permission_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code = 'DEPARTMENT_MANAGER'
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
        AND role.role_code = 'DEPARTMENT_MANAGER'
        AND role.status = 1
        AND role.is_deleted = 0
  );
