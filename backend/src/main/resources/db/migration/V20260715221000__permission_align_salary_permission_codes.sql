UPDATE sys_permission legacy
LEFT JOIN sys_permission canonical
    ON canonical.permission_code = CONCAT('salary:', SUBSTRING(legacy.permission_code, 5))
SET legacy.permission_code = CONCAT('salary:', SUBSTRING(legacy.permission_code, 5)),
    legacy.update_time = CURRENT_TIMESTAMP
WHERE legacy.permission_code LIKE 'sal:%'
  AND canonical.id IS NULL;

INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000201, NULL, 'salary:account:manage', '管理薪资账套', 'API', 'SALARY', NULL, '/api/salary/accounts/**', NULL, NULL, 10),
    (321000000000000202, NULL, 'salary:item:manage', '管理薪资项', 'API', 'SALARY', NULL, '/api/salary/items/**', NULL, NULL, 20),
    (321000000000000203, NULL, 'salary:batch:create', '创建薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches', 'POST', NULL, 30),
    (321000000000000204, NULL, 'salary:batch:calculate', '计算薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches/*/calculate', 'POST', NULL, 40),
    (321000000000000205, NULL, 'salary:batch:submit', '提交薪资审批', 'API', 'SALARY', NULL, '/api/salary/batches/*/submit', 'POST', NULL, 50),
    (321000000000000206, NULL, 'salary:batch:audit', '审核薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches/*', 'GET', NULL, 60),
    (321000000000000207, NULL, 'salary:payslip:view', '查看本人工资条', 'API', 'SALARY', NULL, '/api/salary/payslips/**', 'GET', NULL, 70),
    (321000000000000208, NULL, 'salary:payslip:publish', '发放工资条', 'API', 'SALARY', NULL, '/api/salary/batches/*/publish', 'POST', NULL, 80)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    module_code = VALUES(module_code),
    api_url = VALUES(api_url),
    http_method = VALUES(http_method),
    sort_order = VALUES(sort_order),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 350000000000000000 + ROW_NUMBER() OVER (ORDER BY permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'salary:account:manage', 'salary:item:manage', 'salary:batch:create',
    'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit',
    'salary:payslip:publish'
)
WHERE role.role_code = 'FINANCE_SPECIALIST'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 351000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code = 'salary:payslip:view'
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_role_permission existing
    WHERE existing.role_id = role.id
      AND existing.permission_id = permission.id
);
