UPDATE sys_role_field_permission field_permission
JOIN sys_role role ON role.id = field_permission.role_id
SET field_permission.permission_action = 'EDITABLE',
    field_permission.mask_type = NULL,
    field_permission.update_time = CURRENT_TIMESTAMP
WHERE role.role_code = 'EMPLOYEE'
  AND role.is_deleted = 0
  AND field_permission.module_code = 'employee.detail.self'
  AND field_permission.field_code IN (
      'email', 'currentAddress', 'birthday', 'emergencyContact', 'emergencyPhone'
  )
  AND field_permission.is_deleted = 0;
