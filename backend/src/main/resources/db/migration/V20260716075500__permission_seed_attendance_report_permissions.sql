INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000300, NULL, 'att:group:manage', '管理考勤组', 'API', 'ATTENDANCE', NULL, '/api/attendance/groups/**', NULL, NULL, 10),
    (321000000000000301, NULL, 'att:record:checkin', '员工打卡', 'API', 'ATTENDANCE', NULL, '/api/attendance/check-ins', 'POST', NULL, 20),
    (321000000000000302, NULL, 'att:record:view', '查看考勤记录', 'API', 'ATTENDANCE', NULL, '/api/attendance/**', 'GET', NULL, 30),
    (321000000000000303, NULL, 'att:leave:apply', '发起请假申请', 'API', 'ATTENDANCE', NULL, '/api/attendance/leaves/**', NULL, NULL, 40),
    (321000000000000304, NULL, 'att:overtime:apply', '发起加班申请', 'API', 'ATTENDANCE', NULL, '/api/attendance/overtimes', 'POST', NULL, 50),
    (321000000000000305, NULL, 'att:repair:apply', '发起补卡申请', 'API', 'ATTENDANCE', NULL, '/api/attendance/repairs', 'POST', NULL, 60),
    (321000000000000306, NULL, 'att:summary:review', '复核考勤汇总', 'API', 'ATTENDANCE', NULL, '/api/attendance/summaries/**', NULL, NULL, 70),
    (321000000000000307, NULL, 'report:hr:view', '查看 HR 概览', 'API', 'REPORT', NULL, '/api/reports/dashboard/hr', 'GET', NULL, 80),
    (321000000000000308, NULL, 'report:dept:view', '查看部门仪表盘', 'API', 'REPORT', NULL, '/api/reports/dashboard/department', 'GET', NULL, 90),
    (321000000000000309, NULL, 'report:personal:view', '查看个人仪表盘', 'API', 'REPORT', NULL, '/api/reports/dashboard/personal', 'GET', NULL, 100),
    (321000000000000310, NULL, 'report:decision:view', '查看全局决策仪表盘', 'API', 'REPORT', NULL, '/api/reports/dashboard/decision', 'GET', NULL, 110),
    (321000000000000311, NULL, 'report:attendance:export', '导出考勤报表', 'API', 'REPORT', NULL, '/api/reports/exports', 'POST', NULL, 120),
    (321000000000000312, NULL, 'report:salary:export', '导出薪资报表', 'API', 'REPORT', NULL, '/api/reports/exports', 'POST', NULL, 130),
    (321000000000000313, NULL, 'report:data-quality:view', '查看数据质量问题', 'API', 'REPORT', NULL, '/api/reports/data-quality/**', NULL, NULL, 140)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    module_code = VALUES(module_code),
    api_url = VALUES(api_url),
    http_method = VALUES(http_method),
    sort_order = VALUES(sort_order),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT 356000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0
FROM sys_role role
JOIN (
    SELECT 'HR_SPECIALIST' role_code, 'att:group:manage' permission_code UNION ALL
    SELECT 'HR_SPECIALIST', 'att:record:view' UNION ALL
    SELECT 'HR_SPECIALIST', 'att:summary:review' UNION ALL
    SELECT 'HR_SPECIALIST', 'report:hr:view' UNION ALL
    SELECT 'HR_SPECIALIST', 'report:attendance:export' UNION ALL
    SELECT 'HR_SPECIALIST', 'report:data-quality:view' UNION ALL
    SELECT 'DEPARTMENT_MANAGER', 'att:record:view' UNION ALL
    SELECT 'DEPARTMENT_MANAGER', 'report:dept:view' UNION ALL
    SELECT 'CEO', 'att:record:view' UNION ALL
    SELECT 'CEO', 'report:decision:view' UNION ALL
    SELECT 'FINANCE_SPECIALIST', 'report:salary:export' UNION ALL
    SELECT 'FINANCE_SPECIALIST', 'report:data-quality:view' UNION ALL
    SELECT 'EMPLOYEE', 'att:record:checkin' UNION ALL
    SELECT 'EMPLOYEE', 'att:record:view' UNION ALL
    SELECT 'EMPLOYEE', 'att:leave:apply' UNION ALL
    SELECT 'EMPLOYEE', 'att:overtime:apply' UNION ALL
    SELECT 'EMPLOYEE', 'att:repair:apply' UNION ALL
    SELECT 'EMPLOYEE', 'report:personal:view'
) mapping ON mapping.role_code = role.role_code
JOIN sys_permission permission ON permission.permission_code = mapping.permission_code
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_role_permission existing
    WHERE existing.role_id = role.id
      AND existing.permission_id = permission.id
);
