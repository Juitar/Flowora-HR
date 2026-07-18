-- Requires V20260718120000__organization_employee_seed_complete_test_data.sql.
-- Only authentication accounts and their role bindings are changed here.
-- The BCrypt value is the existing team test credential hash; no plaintext is stored.

CREATE TEMPORARY TABLE auth_complete_employee_account_seed (
    account_id BIGINT NOT NULL PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE,
    employee_no VARCHAR(32) NOT NULL UNIQUE,
    real_name VARCHAR(64) NOT NULL,
    role_code VARCHAR(64) NOT NULL,
    user_id BIGINT NULL,
    preserve_password TINYINT NOT NULL DEFAULT 0
) ENGINE=MEMORY;

INSERT INTO auth_complete_employee_account_seed
    (account_id, employee_id, employee_no, real_name, role_code)
VALUES
    (499100000000000101, 499000000000000101, '202601001', '周子航', 'EMPLOYEE'),
    (499100000000000102, 499000000000000102, '202601002', '林正远', 'CEO'),
    (499100000000000103, 499000000000000103, '202602001', '顾承宇', 'DEPARTMENT_MANAGER'),
    (499100000000000104, 499000000000000104, '202605001', '沈知夏', 'HR_SPECIALIST'),
    (499100000000000105, 499000000000000105, '202606001', '许文博', 'FINANCE_SPECIALIST'),
    (499100000000000106, 499000000000000106, '202603001', '陈昊', 'DEPARTMENT_MANAGER'),
    (499100000000000107, 499000000000000107, '202603002', '林溪', 'EMPLOYEE'),
    (499100000000000108, 499000000000000108, '202603003', '周宁', 'EMPLOYEE'),
    (499100000000000109, 499000000000000109, '202604001', '王哲', 'DEPARTMENT_MANAGER'),
    (499100000000000110, 499000000000000110, '202604002', '刘珂', 'EMPLOYEE'),
    (499100000000000111, 499000000000000111, '202604003', '赵然', 'EMPLOYEE'),
    (499100000000000112, 499000000000000112, '202605002', '孙敏', 'HR_SPECIALIST'),
    (499100000000000113, 499000000000000113, '202606002', '钱程', 'FINANCE_SPECIALIST'),
    (499100000000000114, 499000000000000114, '202607001', '高远', 'DEPARTMENT_MANAGER'),
    (499100000000000115, 499000000000000115, '202607002', '董玥', 'EMPLOYEE'),
    (499100000000000116, 499000000000000116, '202607003', '沈晨', 'EMPLOYEE'),
    (499100000000000117, 499000000000000117, '202608001', '罗帆', 'DEPARTMENT_MANAGER'),
    (499100000000000118, 499000000000000118, '202609001', '方岳', 'DEPARTMENT_MANAGER'),
    (499100000000000119, 499000000000000119, '202609002', '叶宁', 'EMPLOYEE'),
    (499100000000000120, 499000000000000120, '202609003', '吴悠', 'EMPLOYEE'),
    (499100000000000121, 499000000000000121, '202610001', '徐婧', 'DEPARTMENT_MANAGER'),
    (499100000000000122, 499000000000000122, '202610002', '陈曦', 'EMPLOYEE'),
    (499100000000000123, 499000000000000123, '202611001', '郑航', 'DEPARTMENT_MANAGER'),
    (499100000000000124, 499000000000000124, '202611002', '许岚', 'EMPLOYEE'),
    (499100000000000125, 499000000000000125, '202612001', '蒋凡', 'DEPARTMENT_MANAGER'),
    (499100000000000126, 499000000000000126, '202612002', '林晓', 'EMPLOYEE'),
    (499100000000000127, 499000000000000127, '202613001', '谢明', 'DEPARTMENT_MANAGER'),
    (499100000000000128, 499000000000000128, '202613002', '韩雪', 'EMPLOYEE'),
    (499100000000000129, 499000000000000129, '202613003', '程宇', 'EMPLOYEE'),
    (499100000000000130, 499000000000000130, '202614001', '陆川', 'DEPARTMENT_MANAGER'),
    (499100000000000131, 499000000000000131, '202614002', '谭静', 'EMPLOYEE'),
    (499100000000000132, 499000000000000132, '202615001', '杜衡', 'DEPARTMENT_MANAGER'),
    (499100000000000133, 499000000000000133, '202615002', '苏澄', 'EMPLOYEE'),
    (499100000000000134, 499000000000000134, '202616001', '宋启', 'DEPARTMENT_MANAGER'),
    (499100000000000135, 499000000000000135, '202616002', '顾言', 'EMPLOYEE');

-- Prefer an exact binding, then an employee binding, then an employee-number match.
UPDATE auth_complete_employee_account_seed seed
SET seed.user_id = COALESCE(
    (SELECT MIN(account.id)
     FROM sys_user account
     WHERE account.employee_id = seed.employee_id
       AND account.employee_no = seed.employee_no),
    (SELECT MIN(account.id)
     FROM sys_user account
     WHERE account.employee_id = seed.employee_id),
    (SELECT MIN(account.id)
     FROM sys_user account
     WHERE account.employee_no = seed.employee_no)
);

CREATE TEMPORARY TABLE auth_complete_employee_selected_user (
    user_id BIGINT NOT NULL PRIMARY KEY
) ENGINE=MEMORY;

INSERT INTO auth_complete_employee_selected_user (user_id)
SELECT DISTINCT seed.user_id
FROM auth_complete_employee_account_seed seed
WHERE seed.user_id IS NOT NULL;

UPDATE auth_complete_employee_account_seed seed
JOIN sys_user account ON account.id = seed.user_id
SET seed.preserve_password =
    CHAR_LENGTH(account.password_hash) = 60
    AND LEFT(account.password_hash, 4) IN ('$2a$', '$2b$', '$2y$');

-- Temporarily free login names on selected accounts whose employee number changed.
UPDATE sys_user account
JOIN auth_complete_employee_account_seed seed ON seed.user_id = account.id
SET account.employee_no = CONCAT('MIGRATING_', account.id),
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE account.employee_no <> seed.employee_no;

-- Retire duplicate employee bindings and conflicting login aliases.
UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
JOIN auth_complete_employee_account_seed seed
  ON seed.employee_id = account.employee_id OR seed.employee_no = account.employee_no
LEFT JOIN auth_complete_employee_selected_user selected ON selected.user_id = account.id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE selected.user_id IS NULL
  AND user_role.is_deleted = 0;

UPDATE sys_user account
JOIN auth_complete_employee_account_seed seed
  ON seed.employee_id = account.employee_id OR seed.employee_no = account.employee_no
LEFT JOIN auth_complete_employee_selected_user selected ON selected.user_id = account.id
SET account.employee_no = CONCAT('RETIRED_', account.id),
    account.employee_id = NULL,
    account.status = 'DISABLED',
    account.first_login = 1,
    account.failed_login_count = 0,
    account.locked_until = NULL,
    account.token_version = GREATEST(COALESCE(account.token_version, 0) + 1, 1),
    account.is_deleted = 1,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE selected.user_id IS NULL;

-- Correct existing bindings, including the clean-baseline account for employee 101.
UPDATE sys_user account
JOIN auth_complete_employee_account_seed seed ON seed.user_id = account.id
SET account.employee_no = seed.employee_no,
    account.real_name = seed.real_name,
    account.employee_id = seed.employee_id,
    account.status = 'ACTIVE',
    account.first_login = CASE
        WHEN seed.preserve_password = 1 THEN account.first_login
        ELSE 1
    END,
    account.failed_login_count = 0,
    account.locked_until = NULL,
    account.token_version = GREATEST(COALESCE(account.token_version, 0), 1),
    account.password_update_time = CASE
        WHEN seed.preserve_password = 1 THEN account.password_update_time
        ELSE NULL
    END,
    account.password_hash = CASE
        WHEN seed.preserve_password = 1 THEN account.password_hash
        ELSE '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy'
    END,
    account.is_deleted = 0,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP;

-- Create only accounts that could not be matched by employee id or employee number.
INSERT INTO sys_user
    (id, employee_no, password_hash, real_name, employee_id, status, first_login,
     failed_login_count, locked_until, token_version, password_update_time,
     is_deleted, creator_id, updater_id)
SELECT seed.account_id,
       seed.employee_no,
       '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy',
       seed.real_name,
       seed.employee_id,
       'ACTIVE', 1, 0, NULL, 1, NULL, 0, 0, 0
FROM auth_complete_employee_account_seed seed
WHERE seed.user_id IS NULL;

UPDATE auth_complete_employee_account_seed seed
JOIN sys_user account
  ON account.employee_id = seed.employee_id
 AND account.employee_no = seed.employee_no
SET seed.user_id = account.id;

-- Keep one active duty-role relationship for every coordinated account.
UPDATE sys_user_role user_role
JOIN auth_complete_employee_account_seed seed ON seed.user_id = user_role.user_id
JOIN sys_role role ON role.id = user_role.role_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE role.role_code <> seed.role_code
  AND user_role.is_deleted = 0;

INSERT INTO sys_user_role
    (id, user_id, role_id, is_deleted, creator_id, updater_id)
SELECT 499200000000000000 + ROW_NUMBER() OVER (ORDER BY seed.employee_id),
       seed.user_id,
       role.id,
       0, 0, 0
FROM auth_complete_employee_account_seed seed
JOIN sys_role role
  ON role.role_code = seed.role_code
 AND role.status = 1
 AND role.is_deleted = 0
ON DUPLICATE KEY UPDATE
    is_deleted = 0,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP;

DROP TEMPORARY TABLE auth_complete_employee_selected_user;
DROP TEMPORARY TABLE auth_complete_employee_account_seed;
