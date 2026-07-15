UPDATE sys_permission
SET permission_name = '维护用户账号',
    permission_type = 'API',
    module_code = 'SYSTEM',
    route_path = NULL,
    api_url = '/api/sys/users/**',
    http_method = NULL,
    component = NULL,
    sort_order = 35,
    update_time = CURRENT_TIMESTAMP
WHERE id = 321000000000000016
  AND permission_code = 'sys:user:account';

UPDATE sys_permission
SET permission_name = '管理审批可靠投递',
    permission_type = 'API',
    module_code = 'PROCESS',
    route_path = NULL,
    api_url = '/api/process/outbox-events/**',
    http_method = NULL,
    component = NULL,
    sort_order = 50,
    update_time = CURRENT_TIMESTAMP
WHERE id = 321000000000000017
  AND permission_code = 'process:outbox:manage';

INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000215, NULL, 'process:instance:start', '内部发起审批流程', 'API',
     'PROCESS', NULL, NULL, NULL, NULL, 11),
    (321000000000000216, NULL, 'process:instance:view', '查看审批实例', 'API',
     'PROCESS', NULL, '/api/process/instances/**', 'GET', NULL, 12);

DELETE role_permission
FROM sys_role_permission role_permission
JOIN sys_permission permission ON permission.id = role_permission.permission_id
WHERE permission.permission_code = 'process:instance:start';

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 357000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code = 'process:instance:view'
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
