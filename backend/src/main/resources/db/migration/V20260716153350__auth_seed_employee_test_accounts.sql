-- Requires the coordinated organization and employee test seeds through V20260716145000.
-- The bcrypt value below is the team test credential hash; no plaintext credential is stored here.

CREATE TEMPORARY TABLE auth_test_account_seed (
    account_id BIGINT NOT NULL PRIMARY KEY,
    login_name VARCHAR(32) NOT NULL UNIQUE,
    employee_id BIGINT NOT NULL UNIQUE,
    real_name VARCHAR(64) NOT NULL,
    email VARCHAR(128) NOT NULL,
    mobile VARCHAR(32) NOT NULL,
    role_code VARCHAR(64) NOT NULL
) ENGINE=MEMORY;

INSERT INTO auth_test_account_seed VALUES
    (390000000000010001, 'E20250001', 390000000000020001, '高文博', 'gaowenbo@flowora.test', '13800001001', 'DEPARTMENT_MANAGER'),
    (390000000000010002, 'E20250002', 390000000000020002, '周明远', 'zhoumingyuan@flowora.test', '13800001002', 'DEPARTMENT_MANAGER'),
    (390000000000010101, 'admin',      390000000000020101, '苏致远', 'suzhiyuan@flowora.test', '13800001101', 'SYSTEM_ADMIN'),
    (390000000000010102, 'E20250102', 390000000000020102, '唐婉清', 'tangwanqing@flowora.test', '13800001102', 'HR_SPECIALIST'),
    (390000000000010103, 'E20250103', 390000000000020103, '方亦诚', 'fangyicheng@flowora.test', '13800001103', 'FINANCE_SPECIALIST'),
    (390000000000010104, 'E20250104', 390000000000020104, '陈子航', 'chenzihang@flowora.test', '13800001104', 'DEPARTMENT_MANAGER'),
    (390000000000010105, 'E20250105', 390000000000020105, '林正远', 'linzhengyuan@flowora.test', '13800001105', 'CEO'),
    (390000000000010106, 'E20250106', 390000000000020106, '许安然', 'xuanran@flowora.test', '13800001106', 'FINANCE_SPECIALIST'),
    (390000000000010107, 'E20250107', 390000000000020107, '沈知夏', 'shenzhixia@flowora.test', '13800001107', 'HR_SPECIALIST'),
    (390000000000010108, 'E20250108', 390000000000020108, '顾晓彤', 'guxiaotong@flowora.test', '13800001108', 'HR_SPECIALIST'),
    (390000000000010109, 'E20250109', 390000000000020109, '赵启明', 'zhaoqiming@flowora.test', '13800001109', 'FINANCE_SPECIALIST'),
    (390000000000010110, 'E20250110', 390000000000020110, '王凯', 'wangkai@flowora.test', '13800001110', 'DEPARTMENT_MANAGER'),
    (390000000000010111, 'E20250111', 390000000000020111, '李泽宇', 'liziyu@flowora.test', '13800001111', 'DEPARTMENT_MANAGER'),
    (390000000000010112, 'E20250112', 390000000000020112, '宋予安', 'songyuan@flowora.test', '13800001112', 'DEPARTMENT_MANAGER'),
    (390000000000010113, 'E20250113', 390000000000020113, '陆晨曦', 'luchenxi@flowora.test', '13800001113', 'EMPLOYEE'),
    (390000000000010114, 'E20250114', 390000000000020114, '韩雨泽', 'hanyuze@flowora.test', '13800001114', 'EMPLOYEE'),
    (390000000000010115, 'E20250115', 390000000000020115, '罗子轩', 'luozixuan@flowora.test', '13800001115', 'EMPLOYEE'),
    (390000000000010116, 'E20250116', 390000000000020116, '吴昊然', 'wuhaoran@flowora.test', '13800001116', 'EMPLOYEE'),
    (390000000000010117, 'E20250117', 390000000000020117, '郑博文', 'zhengbowen@flowora.test', '13800001117', 'EMPLOYEE'),
    (390000000000010118, 'E20250118', 390000000000020118, '马思源', 'masiyuan@flowora.test', '13800001118', 'EMPLOYEE'),
    (390000000000010119, 'E20250119', 390000000000020119, '谢承宇', 'xiechengyu@flowora.test', '13800001119', 'EMPLOYEE'),
    (390000000000010120, 'E20250120', 390000000000020120, '蒋若航', 'jiangruohang@flowora.test', '13800001120', 'EMPLOYEE'),
    (390000000000010121, 'E20250121', 390000000000020121, '宁可欣', 'ningkexin@flowora.test', '13800001121', 'DEPARTMENT_MANAGER'),
    (390000000000010122, 'E20250122', 390000000000020122, '杜思远', 'dusiyuan@flowora.test', '13800001122', 'EMPLOYEE'),
    (390000000000010123, 'E20250123', 390000000000020123, '叶清扬', 'yeqingyang@flowora.test', '13800001123', 'EMPLOYEE'),
    (390000000000010124, 'E20250124', 390000000000020124, '程语桐', 'chengyutong@flowora.test', '13800001124', 'DEPARTMENT_MANAGER'),
    (390000000000010125, 'E20250125', 390000000000020125, '白若宁', 'bairuoning@flowora.test', '13800001125', 'EMPLOYEE'),
    (390000000000010126, 'E20250126', 390000000000020126, '蔡文静', 'caiwenjing@flowora.test', '13800001126', 'EMPLOYEE'),
    (390000000000010127, 'E20250127', 390000000000020127, '孙嘉佑', 'sunjayou@flowora.test', '13800001127', 'DEPARTMENT_MANAGER'),
    (390000000000010128, 'E20250128', 390000000000020128, '彭思涵', 'pengsihan@flowora.test', '13800001128', 'DEPARTMENT_MANAGER'),
    (390000000000010129, 'E20250129', 390000000000020129, '何雨晴', 'heyuqing@flowora.test', '13800001129', 'EMPLOYEE'),
    (390000000000010130, 'E20250130', 390000000000020130, '周奕辰', 'zhouyichen@flowora.test', '13800001130', 'EMPLOYEE'),
    (390000000000010131, 'E20250131', 390000000000020131, '宋婉瑜', 'songwanyu@flowora.test', '13800001131', 'FINANCE_SPECIALIST'),
    (390000000000010132, 'E20250132', 390000000000020132, '罗欣怡', 'luoxinyi@flowora.test', '13800001132', 'HR_SPECIALIST'),
    (390000000000010133, 'E20250133', 390000000000020133, '魏子涵', 'weizihan@flowora.test', '13800001133', 'HR_SPECIALIST'),
    (390000000000010134, 'E20250134', 390000000000020134, '金浩然', 'jinhaoran@flowora.test', '13800001134', 'FINANCE_SPECIALIST');

-- Retire non-canonical aliases already bound to one of the coordinated employees.
UPDATE sys_user account
JOIN auth_test_account_seed seed ON seed.employee_id = account.employee_id
SET account.status = 'DISABLED',
    account.is_deleted = 1,
    account.token_version = account.token_version + 1,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE account.employee_no <> seed.login_name;

-- Normalize all 36 login accounts and require a password change on first login.
INSERT INTO sys_user
    (id, employee_no, password_hash, real_name, employee_id, email, mobile, status,
     first_login, failed_login_count, locked_until, token_version, password_update_time,
     is_deleted, creator_id, updater_id)
SELECT seed.account_id, seed.login_name,
       '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy',
       seed.real_name, seed.employee_id, seed.email, seed.mobile, 'ACTIVE',
       1, 0, NULL, 1, NULL, 0, 0, 0
FROM auth_test_account_seed seed
ON DUPLICATE KEY UPDATE
    password_hash = VALUES(password_hash), real_name = VALUES(real_name),
    employee_id = VALUES(employee_id), email = VALUES(email), mobile = VALUES(mobile),
    status = 'ACTIVE', first_login = 1, failed_login_count = 0, locked_until = NULL,
    token_version = token_version + 1, password_update_time = NULL, is_deleted = 0,
    updater_id = 0, update_time = CURRENT_TIMESTAMP;

-- The bootstrap-only identity must never remain as a second administrator.
UPDATE sys_user
SET status = 'DISABLED', employee_id = NULL, first_login = 1,
    token_version = token_version + 1, is_deleted = 1,
    updater_id = 0, update_time = CURRENT_TIMESTAMP
WHERE employee_no = 'INIT_SYSTEM_ADMIN';

UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE account.employee_no = 'INIT_SYSTEM_ADMIN';

-- Keep exactly one duty role on each coordinated test account.
UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
JOIN auth_test_account_seed seed ON seed.login_name = account.employee_no
JOIN sys_role role ON role.id = user_role.role_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE role.role_code <> seed.role_code;

INSERT INTO sys_user_role (id, user_id, role_id, is_deleted, creator_id, updater_id)
SELECT 391000000000000000 + ROW_NUMBER() OVER (ORDER BY seed.account_id),
       account.id, role.id, 0, 0, 0
FROM auth_test_account_seed seed
JOIN sys_user account ON account.employee_no = seed.login_name AND account.is_deleted = 0
JOIN sys_role role ON role.role_code = seed.role_code AND role.is_deleted = 0
ON DUPLICATE KEY UPDATE
    is_deleted = 0, updater_id = 0, update_time = CURRENT_TIMESTAMP;

-- Preserve the agreed data scopes used by organization and employee projections.
UPDATE sys_role
SET data_scope = CASE role_code
        WHEN 'SYSTEM_ADMIN' THEN 'ALL_PLATFORM'
        WHEN 'HR_SPECIALIST' THEN 'ALL_EMPLOYEE'
        WHEN 'FINANCE_SPECIALIST' THEN 'SALARY_RELATED'
        WHEN 'DEPARTMENT_MANAGER' THEN 'DEPT_AND_CHILD'
        WHEN 'CEO' THEN 'ALL_EMPLOYEE'
        WHEN 'EMPLOYEE' THEN 'SELF'
    END,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code IN ('SYSTEM_ADMIN', 'HR_SPECIALIST', 'FINANCE_SPECIALIST',
                    'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE');

-- Functional organization-page permission used in addition to the route menu resource.
INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order, creator_id, updater_id)
VALUES
    (321000000000000509, NULL, 'org:menu:view', '访问组织管理', 'BUTTON', 'ORGANIZATION',
     NULL, NULL, NULL, NULL, 5, 0, 0)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name), permission_type = VALUES(permission_type),
    module_code = VALUES(module_code), status = 1, hidden = 0, is_deleted = 0,
    updater_id = 0, update_time = CURRENT_TIMESTAMP;

-- Administrators receive the organization route plus every requested organization capability.
INSERT INTO sys_role_permission (id, role_id, permission_id, is_deleted, creator_id, updater_id)
SELECT 392000000000000000 + ROW_NUMBER() OVER (ORDER BY permission.id),
       role.id, permission.id, 0, 0, 0
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'menu:organization', 'org:menu:view', 'org:tree:view', 'org:dept:view',
    'org:dept:manage', 'org:department:move', 'org:dept:merge',
    'org:position:view', 'org:position:manage'
)
WHERE role.role_code = 'SYSTEM_ADMIN'
ON DUPLICATE KEY UPDATE
    is_deleted = 0, updater_id = 0, update_time = CURRENT_TIMESTAMP;

-- HR keeps organization, employee and personnel-flow test access; managers remain read-only.
INSERT INTO sys_role_permission (id, role_id, permission_id, is_deleted, creator_id, updater_id)
SELECT 393000000000000000 + ROW_NUMBER() OVER (ORDER BY role.id, permission.id),
       role.id, permission.id, 0, 0, 0
FROM sys_role role
JOIN sys_permission permission ON (
    (role.role_code = 'HR_SPECIALIST' AND (
        permission.permission_code IN ('menu:organization', 'menu:hr-flows',
            'menu:hr-resignation-intents', 'org:menu:view')
        OR permission.module_code IN ('EMPLOYEE', 'EMP_FLOW')
    ))
    OR (role.role_code IN ('DEPARTMENT_MANAGER', 'CEO')
        AND permission.permission_code = 'org:menu:view')
)
WHERE role.role_code IN ('HR_SPECIALIST', 'DEPARTMENT_MANAGER', 'CEO')
ON DUPLICATE KEY UPDATE
    is_deleted = 0, updater_id = 0, update_time = CURRENT_TIMESTAMP;

-- Ordinary employees intentionally receive neither organization menu permission.
UPDATE sys_user_role user_role
JOIN sys_role role ON role.id = user_role.role_id AND role.role_code = 'EMPLOYEE'
JOIN sys_role_permission role_permission ON role_permission.role_id = role.id
JOIN sys_permission permission ON permission.id = role_permission.permission_id
SET role_permission.is_deleted = 1,
    role_permission.updater_id = 0,
    role_permission.update_time = CURRENT_TIMESTAMP
WHERE permission.permission_code IN ('menu:organization', 'org:menu:view');

UPDATE sys_role
SET permission_version = permission_version + 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE role_code IN ('SYSTEM_ADMIN', 'HR_SPECIALIST', 'DEPARTMENT_MANAGER', 'CEO', 'EMPLOYEE');

DROP TEMPORARY TABLE auth_test_account_seed;

