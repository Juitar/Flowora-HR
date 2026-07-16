-- Align every registered frontend route with a server-owned MENU permission.
-- Roles receive a shared employee self-service baseline plus explicit duty menus;
-- parallel specialist roles do not implicitly inherit each other's sensitive APIs.

-- A previous salary alignment reused EMP_FLOW primary keys and only replaced the
-- metadata columns through ON DUPLICATE KEY UPDATE. Restore those resources first.
UPDATE sys_permission SET permission_name = '发起转正流程', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/transfers/regularization', http_method = 'POST', sort_order = 20
WHERE permission_code = 'emp-flow:regularization:create';
UPDATE sys_permission SET permission_name = '发起调岗流程', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/transfers/transfer', http_method = 'POST', sort_order = 30
WHERE permission_code = 'emp-flow:job-transfer:create';
UPDATE sys_permission SET permission_name = '发起正式离职', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/transfers/resignation', http_method = 'POST', sort_order = 40
WHERE permission_code = 'emp-flow:resignation:create';
UPDATE sys_permission SET permission_name = '提交离职意向', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/resignation-intents', http_method = 'POST', sort_order = 50
WHERE permission_code = 'emp-flow:resignation-intent:create';
UPDATE sys_permission SET permission_name = '查看本人离职意向', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/resignation-intents/my', http_method = 'GET', sort_order = 60
WHERE permission_code = 'emp-flow:resignation-intent:view-self';
UPDATE sys_permission SET permission_name = '撤销本人离职意向', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/resignation-intents/*/cancel', http_method = 'POST', sort_order = 70
WHERE permission_code = 'emp-flow:resignation-intent:cancel';
UPDATE sys_permission SET permission_name = '查看离职意向列表', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/resignation-intents/pending', http_method = 'GET', sort_order = 80
WHERE permission_code = 'emp-flow:resignation-intent:view';
UPDATE sys_permission SET permission_name = '处理离职意向', permission_type = 'API',
    module_code = 'EMP_FLOW', api_url = '/api/v1/resignation-intents/*/reject', http_method = 'POST', sort_order = 90
WHERE permission_code = 'emp-flow:resignation-intent:handle';

INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, icon, sort_order)
VALUES
    (321000000000000500, NULL, 'org:tree:view', '查看组织架构', 'API', 'ORGANIZATION', NULL, '/api/v1/organization/**', 'GET', NULL, NULL, 10),
    (321000000000000501, NULL, 'org:dept:view', '查看部门', 'API', 'ORGANIZATION', NULL, '/api/v1/departments/**', 'GET', NULL, NULL, 20),
    (321000000000000502, NULL, 'org:dept:manage', '管理部门', 'API', 'ORGANIZATION', NULL, '/api/v1/departments/**', NULL, NULL, NULL, 30),
    (321000000000000503, NULL, 'org:department:move', '移动部门', 'API', 'ORGANIZATION', NULL, '/api/v1/departments/*/move', 'POST', NULL, NULL, 40),
    (321000000000000504, NULL, 'org:dept:merge', '合并部门', 'API', 'ORGANIZATION', NULL, '/api/v1/departments/*/merge', 'POST', NULL, NULL, 50),
    (321000000000000505, NULL, 'org:node:sort', '调整组织排序', 'API', 'ORGANIZATION', NULL, '/api/v1/organization/nodes/sort', 'PUT', NULL, NULL, 60),
    (321000000000000506, NULL, 'org:position:view', '查看职位', 'API', 'ORGANIZATION', NULL, '/api/v1/positions/**', 'GET', NULL, NULL, 70),
    (321000000000000507, NULL, 'org:position:manage', '管理职位', 'API', 'ORGANIZATION', NULL, '/api/v1/positions/**', NULL, NULL, NULL, 80),
    (321000000000000508, NULL, 'org:employee:transfer', '查看组织员工异动', 'API', 'ORGANIZATION', NULL, '/api/v1/organization/employees/*/transfer', 'GET', NULL, NULL, 90),

    (321000000000000520, NULL, 'salary:account:manage', '管理薪资账套', 'API', 'SALARY', NULL, '/api/salary/accounts/**', NULL, NULL, NULL, 10),
    (321000000000000521, NULL, 'salary:item:manage', '管理薪资项', 'API', 'SALARY', NULL, '/api/salary/items/**', NULL, NULL, NULL, 20),
    (321000000000000522, NULL, 'salary:batch:create', '创建薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches', 'POST', NULL, NULL, 30),
    (321000000000000523, NULL, 'salary:batch:calculate', '计算薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches/*/calculate', 'POST', NULL, NULL, 40),
    (321000000000000524, NULL, 'salary:batch:submit', '提交薪资审批', 'API', 'SALARY', NULL, '/api/salary/batches/*/submit', 'POST', NULL, NULL, 50),
    (321000000000000525, NULL, 'salary:batch:audit', '审核薪资批次', 'API', 'SALARY', NULL, '/api/salary/batches/*', 'GET', NULL, NULL, 60),
    (321000000000000526, NULL, 'salary:payslip:view', '查看本人工资条', 'API', 'SALARY', NULL, '/api/salary/payslips/**', 'GET', NULL, NULL, 70),
    (321000000000000527, NULL, 'salary:payslip:publish', '发放工资条', 'API', 'SALARY', NULL, '/api/salary/batches/*/publish', 'POST', NULL, NULL, 80),

    (321000000000000600, NULL, 'menu:organization', '组织与成员', 'MENU', 'ORGANIZATION', '/organization', NULL, NULL, 'organization/OrganizationPage', 'TeamOutlined', 20),
    (321000000000000601, NULL, 'menu:hr-flows', '人事流程', 'MENU', 'EMP_FLOW', '/hr/flows', NULL, NULL, 'transfer/FlowListPage', 'FileTextOutlined', 30),
    (321000000000000602, NULL, 'menu:hr-resignation-intents', '待处理离职意向', 'MENU', 'EMP_FLOW', '/hr/resignation-intents', NULL, NULL, 'transfer/ResignationIntentPage', NULL, 31),
    (321000000000000603, NULL, 'menu:my-resignation-intents', '我的离职意向', 'MENU', 'EMP_FLOW', '/me/resignation-intents', NULL, NULL, 'transfer/MyResignationIntentPage', NULL, 32),
    (321000000000000604, NULL, 'menu:attendance', '时间与考勤', 'MENU', 'ATTENDANCE', '/attendance', NULL, NULL, 'attendance/AttendancePage', 'CalendarOutlined', 40),
    (321000000000000605, NULL, 'menu:salary', '薪酬管理', 'MENU', 'SALARY', '/salary', NULL, NULL, 'salary/SalaryPage', 'DollarOutlined', 50),
    (321000000000000606, NULL, 'menu:reports', '数据洞察', 'MENU', 'REPORT', '/reports', NULL, NULL, 'report/ReportPage', 'BarChartOutlined', 60),
    (321000000000000607, NULL, 'menu:profile', '个人中心', 'MENU', 'PROFILE', '/profile', NULL, NULL, 'profile/ProfilePage', 'UserOutlined', 70)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name), permission_type = VALUES(permission_type),
    module_code = VALUES(module_code), route_path = VALUES(route_path), api_url = VALUES(api_url),
    http_method = VALUES(http_method), component = VALUES(component), icon = VALUES(icon),
    sort_order = VALUES(sort_order), status = 1, hidden = 0, is_deleted = 0,
    update_time = CURRENT_TIMESTAMP;

-- Employee self-service baseline inherited by all six account types.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 360000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'menu:dashboard', 'menu:approval', 'menu:my-resignation-intents',
    'menu:attendance', 'menu:profile',
    'auth:user:current', 'auth:logout',
    'process:task:list', 'process:task:urge', 'process:instance:view', 'process:instance:cancel',
    'att:record:checkin', 'att:record:view', 'att:leave:apply', 'att:overtime:apply', 'att:repair:apply',
    'report:personal:view', 'salary:payslip:view',
    'emp-flow:resignation-intent:create', 'emp-flow:resignation-intent:view-self',
    'emp-flow:resignation-intent:cancel',
    'profile:me:view', 'profile:me:update', 'profile:attendance:view',
    'profile:leave:view', 'profile:payslip:view', 'profile:security:manage'
)
WHERE role.role_code IN (
    'SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST',
    'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE'
)
AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission existing
    WHERE existing.role_id = role.id AND existing.permission_id = permission.id
);

-- Duty-specific route menus.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 361000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN (
    SELECT 'HR_SPECIALIST' role_code, 'menu:organization' permission_code UNION ALL
    SELECT 'HR_SPECIALIST', 'menu:hr-flows' UNION ALL
    SELECT 'HR_SPECIALIST', 'menu:hr-resignation-intents' UNION ALL
    SELECT 'HR_SPECIALIST', 'menu:reports' UNION ALL
    SELECT 'FINANCE_SPECIALIST', 'menu:salary' UNION ALL
    SELECT 'FINANCE_SPECIALIST', 'menu:reports' UNION ALL
    SELECT 'DEPARTMENT_MANAGER', 'menu:organization' UNION ALL
    SELECT 'DEPARTMENT_MANAGER', 'menu:hr-flows' UNION ALL
    SELECT 'DEPARTMENT_MANAGER', 'menu:reports' UNION ALL
    SELECT 'CEO', 'menu:organization' UNION ALL
    SELECT 'CEO', 'menu:hr-flows' UNION ALL
    SELECT 'CEO', 'menu:salary' UNION ALL
    SELECT 'CEO', 'menu:reports'
) mapping ON mapping.role_code = role.role_code
JOIN sys_permission permission ON permission.permission_code = mapping.permission_code
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_permission existing
    WHERE existing.role_id = role.id AND existing.permission_id = permission.id
);

-- Organization duties: HR manages; managers and CEO receive read-only organization views.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 362000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON (
    (role.role_code = 'HR_SPECIALIST' AND permission.permission_code IN (
        'org:tree:view', 'org:dept:view', 'org:dept:manage', 'org:department:move',
        'org:dept:merge', 'org:node:sort', 'org:position:view', 'org:position:manage',
        'org:employee:transfer'
    )) OR
    (role.role_code IN ('DEPARTMENT_MANAGER', 'CEO') AND permission.permission_code IN (
        'org:tree:view', 'org:dept:view', 'org:position:view', 'org:employee:transfer'
    ))
)
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_permission existing
    WHERE existing.role_id = role.id AND existing.permission_id = permission.id
);

-- Finance manages salary; CEO can inspect batches and personal payslips only.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 363000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON (
    (role.role_code = 'FINANCE_SPECIALIST' AND permission.permission_code IN (
        'salary:account:manage', 'salary:item:manage', 'salary:batch:create',
        'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit',
        'salary:payslip:view', 'salary:payslip:publish'
    )) OR
    (role.role_code = 'CEO' AND permission.permission_code IN (
        'salary:batch:audit', 'salary:payslip:view'
    ))
)
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_permission existing
    WHERE existing.role_id = role.id AND existing.permission_id = permission.id
);

-- Review-capable roles see and can operate their own assigned tasks. Service-level
-- assignee checks still prevent users from handling tasks not routed to them.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 364000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'process:task:list', 'process:task:approve', 'process:task:reject', 'process:task:urge'
)
WHERE role.role_code IN (
    'SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST', 'DEPARTMENT_MANAGER', 'CEO'
)
AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission existing
    WHERE existing.role_id = role.id AND existing.permission_id = permission.id
);

-- Permission context versions and user token versions must change together so that
-- existing sessions cannot retain a stale menu or button set.
UPDATE sys_role
SET permission_version = permission_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code IN (
    'SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST',
    'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE'
);

UPDATE sys_user user_account
SET token_version = token_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE user_account.is_deleted = 0
  AND EXISTS (
      SELECT 1 FROM sys_user_role user_role
      JOIN sys_role role ON role.id = user_role.role_id
      WHERE user_role.user_id = user_account.id
        AND user_role.is_deleted = 0
        AND role.is_deleted = 0
        AND role.role_code IN (
            'SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST',
            'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE'
        )
  );
