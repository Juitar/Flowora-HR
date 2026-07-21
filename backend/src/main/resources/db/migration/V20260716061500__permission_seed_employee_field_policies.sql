INSERT INTO sys_role_field_permission
    (id, role_id, module_code, field_code, field_name, permission_action, mask_type)
SELECT 353000000000000000 + ROW_NUMBER() OVER (ORDER BY fields.field_code),
       role.id, 'employee.detail', fields.field_code, fields.field_code, 'READABLE', NULL
FROM sys_role role
CROSS JOIN JSON_TABLE(
    '["employeeNo","name","gender","phone","email","idCard","birthday","registeredAddress","currentAddress","emergencyContact","emergencyPhone","departmentId","positionId","jobLevel","directReportId","workLocation","contractType","contractExpireDate","probationRatio","salaryAccountId","baseSalary","positionAllowance","performanceBase","bankAccount","bankName"]',
    '$[*]' COLUMNS (field_code VARCHAR(128) PATH '$')
) fields
WHERE role.role_code = 'HR_SPECIALIST'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_field_permission existing
      WHERE existing.role_id = role.id
        AND existing.module_code = 'employee.detail'
        AND existing.field_code = fields.field_code
  );

INSERT INTO sys_role_field_permission
    (id, role_id, module_code, field_code, field_name, permission_action, mask_type)
SELECT 354000000000000000 + ROW_NUMBER() OVER (ORDER BY fields.field_code),
       role.id, 'employee.detail.self', fields.field_code, fields.field_code, 'READABLE', NULL
FROM sys_role role
CROSS JOIN JSON_TABLE(
    '["employeeNo","name","gender","phone","email","idCard","birthday","registeredAddress","currentAddress","emergencyContact","emergencyPhone","departmentId","positionId","jobLevel","directReportId","workLocation","contractType","contractExpireDate","probationRatio","salaryAccountId","baseSalary","positionAllowance","performanceBase","bankAccount","bankName"]',
    '$[*]' COLUMNS (field_code VARCHAR(128) PATH '$')
) fields
WHERE role.role_code = 'EMPLOYEE'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_field_permission existing
      WHERE existing.role_id = role.id
        AND existing.module_code = 'employee.detail.self'
        AND existing.field_code = fields.field_code
  );

INSERT INTO sys_role_field_permission
    (id, role_id, module_code, field_code, field_name, permission_action, mask_type)
SELECT 355000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, fields.field_code),
       role.id, 'employee.detail', fields.field_code, fields.field_code, 'READABLE', NULL
FROM sys_role role
CROSS JOIN JSON_TABLE(
    '["employeeNo","name","gender","phone","email","departmentId","positionId","jobLevel","directReportId","workLocation"]',
    '$[*]' COLUMNS (field_code VARCHAR(128) PATH '$')
) fields
WHERE role.role_code IN ('DEPARTMENT_MANAGER', 'CEO')
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_field_permission existing
      WHERE existing.role_id = role.id
        AND existing.module_code = 'employee.detail'
        AND existing.field_code = fields.field_code
  );

INSERT INTO sys_role_field_permission
    (id, role_id, module_code, field_code, field_name, permission_action, mask_type)
SELECT 356000000000000000 + ROW_NUMBER() OVER (ORDER BY fields.field_code),
       role.id, 'employee.detail', fields.field_code, fields.field_code, 'READABLE', NULL
FROM sys_role role
CROSS JOIN JSON_TABLE(
    '["employeeNo","name","gender","phone","email","idCard","birthday","registeredAddress","currentAddress","emergencyContact","emergencyPhone","departmentId","positionId","jobLevel","directReportId","workLocation","contractType","contractExpireDate","probationRatio"]',
    '$[*]' COLUMNS (field_code VARCHAR(128) PATH '$')
) fields
WHERE role.role_code = 'SYSTEM_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_field_permission existing
      WHERE existing.role_id = role.id
        AND existing.module_code = 'employee.detail'
        AND existing.field_code = fields.field_code
  );
