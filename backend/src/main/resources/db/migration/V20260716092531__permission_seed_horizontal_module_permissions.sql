INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000400, NULL, 'profile:me:view', '查看个人中心', 'API', 'PROFILE', NULL, '/api/profile/me/**', 'GET', NULL, 10),
    (321000000000000401, NULL, 'profile:me:update', '更新本人资料', 'API', 'PROFILE', NULL, '/api/profile/me/**', 'PUT', NULL, 20),
    (321000000000000402, NULL, 'profile:attendance:view', '查看本人考勤', 'API', 'PROFILE', NULL, '/api/profile/me/attendance', 'GET', NULL, 30),
    (321000000000000403, NULL, 'profile:leave:view', '查看本人请假', 'API', 'PROFILE', NULL, '/api/profile/me/leaves', 'GET', NULL, 40),
    (321000000000000404, NULL, 'profile:payslip:view', '查看本人工资条', 'API', 'PROFILE', NULL, '/api/profile/me/payslips/**', 'GET', NULL, 50),
    (321000000000000405, NULL, 'profile:security:manage', '管理本人账号安全', 'API', 'PROFILE', NULL, '/api/profile/me/security/**', NULL, NULL, 60),
    (321000000000000406, NULL, 'notify:message:view', '查看本人消息', 'API', 'NOTIFICATION', NULL, '/api/notifications/messages/**', 'GET', NULL, 70),
    (321000000000000407, NULL, 'notify:message:read', '标记本人消息已读', 'API', 'NOTIFICATION', NULL, '/api/notifications/messages/**', 'POST', NULL, 80),
    (321000000000000408, NULL, 'notify:template:manage', '管理通知模板', 'API', 'NOTIFICATION', NULL, '/api/admin/notifications/templates/**', NULL, NULL, 90),
    (321000000000000409, NULL, 'notify:log:view', '查看通知发送日志', 'API', 'NOTIFICATION', NULL, '/api/admin/notifications/send-logs/**', NULL, NULL, 100),
    (321000000000000410, NULL, 'file:upload', '上传及绑定附件', 'API', 'FILE', NULL, '/api/files/**', 'POST', NULL, 110),
    (321000000000000411, NULL, 'file:download', '下载附件', 'API', 'FILE', NULL, '/api/files/**', 'GET', NULL, 120),
    (321000000000000412, NULL, 'file:preview', '预览附件', 'API', 'FILE', NULL, '/api/files/**/preview-url', 'GET', NULL, 130),
    (321000000000000413, NULL, 'file:delete', '删除附件', 'API', 'FILE', NULL, '/api/files/**', 'DELETE', NULL, 140),
    (321000000000000414, NULL, 'file:admin:view', '查看附件管理元数据', 'API', 'FILE', NULL, '/api/admin/files/**', 'GET', NULL, 150),
    (321000000000000415, NULL, 'ai:assistant:use', '使用智能助手', 'API', 'AI', NULL, '/api/v1/ai/**', NULL, NULL, 160),
    (321000000000000416, NULL, 'ai:assistant:todo:view', '查看智能待办', 'API', 'AI', NULL, '/api/v1/ai/todos', 'POST', NULL, 170),
    (321000000000000417, NULL, 'ai:assistant:draft:create', '创建智能操作草稿', 'API', 'AI', NULL, '/api/v1/ai/action-drafts', 'POST', NULL, 180),
    (321000000000000418, NULL, 'ai:assistant:log:view', '查看智能调用日志', 'API', 'AI', NULL, '/api/v1/ai/admin/call-logs', 'GET', NULL, 190),
    (321000000000000419, NULL, 'sys:param:manage', '管理系统参数', 'API', 'SYSTEM', NULL, '/api/admin/system/configs/**', NULL, NULL, 200),
    (321000000000000420, NULL, 'sys:dict:manage', '管理系统字典', 'API', 'SYSTEM', NULL, '/api/admin/system/dicts/**', NULL, NULL, 210),
    (321000000000000421, NULL, 'sys:audit:view', '查看系统审计日志', 'API', 'SYSTEM', NULL, '/api/admin/system/audit-logs', 'GET', NULL, 220),
    (321000000000000422, NULL, 'sys:login-log:view', '查看系统登录日志', 'API', 'SYSTEM', NULL, '/api/admin/system/login-logs', 'GET', NULL, 230),
    (321000000000000423, NULL, 'sys:job:manage', '管理系统任务', 'API', 'SYSTEM', NULL, '/api/admin/system/jobs/**', NULL, NULL, 240)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    module_code = VALUES(module_code),
    api_url = VALUES(api_url),
    http_method = VALUES(http_method),
    sort_order = VALUES(sort_order),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 358000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission
  ON permission.permission_code IN (
      'profile:me:view', 'profile:me:update', 'profile:attendance:view',
      'profile:leave:view', 'profile:payslip:view', 'profile:security:manage',
      'notify:message:view', 'notify:message:read',
      'file:upload', 'file:download', 'file:preview', 'file:delete',
      'ai:assistant:use', 'ai:assistant:todo:view', 'ai:assistant:draft:create'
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

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 359000000000000000 + ROW_NUMBER() OVER (ORDER BY permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission
  ON permission.permission_code IN (
      'notify:template:manage', 'notify:log:view', 'file:admin:view',
      'ai:assistant:log:view', 'sys:param:manage', 'sys:dict:manage',
      'sys:audit:view', 'sys:login-log:view', 'sys:job:manage'
  )
WHERE role.role_code = 'SYSTEM_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
