-- Department managers approve assigned personnel requests through the approval center.
-- The HR flows workspace is reserved for HR personnel who initiate and manage those requests.
UPDATE sys_role_permission role_permission
JOIN sys_role role
  ON role.id = role_permission.role_id
 AND role.role_code = 'DEPARTMENT_MANAGER'
 AND role.is_deleted = 0
JOIN sys_permission permission
  ON permission.id = role_permission.permission_id
 AND permission.permission_code = 'menu:hr-flows'
 AND permission.is_deleted = 0
SET role_permission.is_deleted = 1,
    role_permission.updater_id = 0,
    role_permission.update_time = CURRENT_TIMESTAMP
WHERE role_permission.is_deleted = 0;
