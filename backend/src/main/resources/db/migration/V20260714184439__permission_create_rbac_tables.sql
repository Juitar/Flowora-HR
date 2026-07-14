CREATE TABLE sys_role (
    id BIGINT NOT NULL,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    data_scope VARCHAR(32) NOT NULL,
    description VARCHAR(255) NULL,
    status TINYINT NOT NULL DEFAULT 1,
    built_in TINYINT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    permission_version INT NOT NULL DEFAULT 1,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='System built-in roles';

CREATE TABLE sys_permission (
    id BIGINT NOT NULL,
    parent_id BIGINT NULL,
    permission_code VARCHAR(128) NOT NULL,
    permission_name VARCHAR(64) NOT NULL,
    permission_type VARCHAR(32) NOT NULL,
    module_code VARCHAR(32) NOT NULL,
    route_path VARCHAR(255) NULL,
    api_url VARCHAR(255) NULL,
    http_method VARCHAR(16) NULL,
    component VARCHAR(128) NULL,
    icon VARCHAR(64) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    hidden TINYINT NOT NULL DEFAULT 0,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_code (permission_code),
    KEY idx_permission_parent (parent_id),
    KEY idx_permission_module_type (module_code, permission_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Menu, button and API permission resources';

CREATE TABLE sys_user_role (
    id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_user_role_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='User role bindings';

CREATE TABLE sys_role_permission (
    id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_permission (role_id, permission_id),
    KEY idx_role_permission_permission (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Role permission bindings';

CREATE TABLE sys_role_field_permission (
    id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    module_code VARCHAR(32) NOT NULL,
    field_code VARCHAR(128) NOT NULL,
    field_name VARCHAR(64) NOT NULL,
    permission_action VARCHAR(32) NOT NULL,
    mask_type VARCHAR(32) NULL,
    is_deleted TINYINT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_field_permission (role_id, module_code, field_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Role field-level policies';

INSERT INTO sys_role
    (id, role_code, role_name, data_scope, description, sort_order)
VALUES
    (320000000000000001, 'SYSTEM_ADMIN', '系统管理员', 'ALL_PLATFORM', '系统配置、角色权限和账号维护', 10),
    (320000000000000002, 'HR_SPECIALIST', 'HR专员', 'ALL_EMPLOYEE', '员工、组织、考勤和人事流程管理', 20),
    (320000000000000003, 'FINANCE_SPECIALIST', '财务专员', 'SALARY_RELATED', '薪资核算与薪资报表管理', 30),
    (320000000000000004, 'DEPARTMENT_MANAGER', '部门主管', 'DEPT_AND_CHILD', '本部门及下级数据与审批', 40),
    (320000000000000005, 'CEO', '总经理/老板', 'ALL_EMPLOYEE', '全局业务只读与关键审批终审', 50),
    (320000000000000006, 'EMPLOYEE', '普通员工', 'SELF', '本人信息、流程、考勤和薪资', 60);

INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000001, NULL, 'menu:dashboard', '工作台', 'MENU', 'DASHBOARD', '/dashboard', NULL, NULL, 'dashboard/DashboardPage', 10),
    (321000000000000002, NULL, 'menu:approval', '审批中心', 'MENU', 'PROCESS', '/approvals', NULL, NULL, 'approval/ApprovalLayout', 20),
    (321000000000000003, NULL, 'menu:system', '系统管理', 'MENU', 'SYSTEM', '/system', NULL, NULL, 'system/SystemLayout', 90),
    (321000000000000004, 321000000000000003, 'menu:system:roles', '角色权限', 'MENU', 'SYSTEM', '/system/roles', NULL, NULL, 'permission/RoleListPage', 10),
    (321000000000000005, NULL, 'auth:user:current', '读取当前用户', 'API', 'AUTH', NULL, '/api/auth/current-user', 'GET', NULL, 10),
    (321000000000000006, NULL, 'auth:logout', '退出登录', 'API', 'AUTH', NULL, '/api/auth/logout', 'POST', NULL, 20),
    (321000000000000007, NULL, 'sys:role:list', '查看角色', 'API', 'SYSTEM', NULL, '/api/sys/roles/**', 'GET', NULL, 10),
    (321000000000000008, NULL, 'sys:role:permission', '配置角色权限', 'API', 'SYSTEM', NULL, '/api/sys/roles/*/permissions', 'PUT', NULL, 20),
    (321000000000000009, NULL, 'sys:user:role', '分配用户角色', 'API', 'SYSTEM', NULL, '/api/sys/users/*/roles', 'PUT', NULL, 30),
    (321000000000000010, NULL, 'sys:permission:list', '查看权限树', 'API', 'SYSTEM', NULL, '/api/sys/permissions/tree', 'GET', NULL, 40),
    (321000000000000011, NULL, 'sys:field-permission:update', '配置字段权限', 'API', 'SYSTEM', NULL, '/api/sys/roles/*/field-permissions', 'PUT', NULL, 50),
    (321000000000000012, NULL, 'process:task:list', '查看审批任务', 'API', 'PROCESS', NULL, '/api/approvals/tasks/**', 'GET', NULL, 10),
    (321000000000000013, NULL, 'process:task:approve', '审批通过', 'BUTTON', 'PROCESS', NULL, NULL, NULL, NULL, 20),
    (321000000000000014, NULL, 'process:task:reject', '审批驳回', 'BUTTON', 'PROCESS', NULL, NULL, NULL, NULL, 30),
    (321000000000000015, NULL, 'process:task:urge', '催办审批', 'BUTTON', 'PROCESS', NULL, NULL, NULL, NULL, 40);

-- Every existing account receives the minimum self-service role. Administrative
-- roles must be explicitly assigned, avoiding accidental privilege escalation.
INSERT INTO sys_user_role (id, user_id, role_id, creator_id, updater_id)
SELECT (330000000000000000 + ROW_NUMBER() OVER (ORDER BY u.id)),
       u.id, 320000000000000006, 0, 0
FROM sys_user u
WHERE u.is_deleted = 0;

-- Baseline self-service access shared by all six roles.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT (331000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id, p.id)),
       r.id, p.id, 0, 0
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN ('menu:dashboard', 'auth:user:current', 'auth:logout');

-- System administrators maintain the fixed RBAC model.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT (332000000000000000 + ROW_NUMBER() OVER (ORDER BY p.id)),
       320000000000000001, p.id, 0, 0
FROM sys_permission p
WHERE p.permission_code IN (
    'menu:system', 'menu:system:roles', 'sys:role:list', 'sys:role:permission',
    'sys:user:role', 'sys:permission:list', 'sys:field-permission:update'
);

-- HR and department managers receive the baseline approval workbench rights.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT (333000000000000000 + ROW_NUMBER() OVER (ORDER BY r.id, p.id)),
       r.id, p.id, 0, 0
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
    'menu:approval', 'process:task:list', 'process:task:approve',
    'process:task:reject', 'process:task:urge'
)
WHERE r.role_code IN ('HR_SPECIALIST', 'DEPARTMENT_MANAGER');

-- Employees can see their own approval workbench and initiate later workflows,
-- but do not inherit approval decision permissions.
INSERT INTO sys_role_permission (id, role_id, permission_id, creator_id, updater_id)
SELECT (334000000000000000 + ROW_NUMBER() OVER (ORDER BY p.id)),
       320000000000000006, p.id, 0, 0
FROM sys_permission p
WHERE p.permission_code IN ('menu:approval', 'process:task:list');
