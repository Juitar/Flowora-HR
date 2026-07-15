INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000016, NULL, 'process:instance:start', '发起审批流程', 'API', 'PROCESS', NULL, '/api/process/instances', 'POST', NULL, 11),
    (321000000000000017, NULL, 'process:instance:view', '查看审批实例', 'API', 'PROCESS', NULL, '/api/process/instances/**', 'GET', NULL, 12),
    (321000000000000018, NULL, 'process:instance:cancel', '撤回审批流程', 'API', 'PROCESS', NULL, '/api/process/instances/*/cancel', 'POST', NULL, 13)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    module_code = VALUES(module_code),
    api_url = VALUES(api_url),
    http_method = VALUES(http_method),
    sort_order = VALUES(sort_order),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 352000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'process:instance:start', 'process:instance:view', 'process:instance:cancel'
)
WHERE role.role_code IN (
    'SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST',
    'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE'
)
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
