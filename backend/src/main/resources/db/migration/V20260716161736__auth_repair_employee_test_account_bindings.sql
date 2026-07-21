-- Repairs legacy account aliases that occupied the coordinated account ids before V20260716153350.
-- The bcrypt value is the agreed team test credential hash; no plaintext credential is stored here.

CREATE TEMPORARY TABLE auth_test_account_repair_seed (
    account_id BIGINT NOT NULL PRIMARY KEY,
    login_name VARCHAR(32) NOT NULL UNIQUE,
    employee_id BIGINT NOT NULL UNIQUE,
    role_code VARCHAR(64) NOT NULL
) ENGINE=MEMORY;

INSERT INTO auth_test_account_repair_seed VALUES
    (390000000000010001, 'E20250001', 390000000000020001, 'DEPARTMENT_MANAGER'),
    (390000000000010002, 'E20250002', 390000000000020002, 'DEPARTMENT_MANAGER'),
    (390000000000010101, 'admin',      390000000000020101, 'SYSTEM_ADMIN'),
    (390000000000010102, 'E20250102', 390000000000020102, 'HR_SPECIALIST'),
    (390000000000010103, 'E20250103', 390000000000020103, 'FINANCE_SPECIALIST'),
    (390000000000010104, 'E20250104', 390000000000020104, 'DEPARTMENT_MANAGER'),
    (390000000000010105, 'E20250105', 390000000000020105, 'CEO'),
    (390000000000010106, 'E20250106', 390000000000020106, 'FINANCE_SPECIALIST'),
    (390000000000010107, 'E20250107', 390000000000020107, 'HR_SPECIALIST'),
    (390000000000010108, 'E20250108', 390000000000020108, 'HR_SPECIALIST'),
    (390000000000010109, 'E20250109', 390000000000020109, 'FINANCE_SPECIALIST'),
    (390000000000010110, 'E20250110', 390000000000020110, 'DEPARTMENT_MANAGER'),
    (390000000000010111, 'E20250111', 390000000000020111, 'DEPARTMENT_MANAGER'),
    (390000000000010112, 'E20250112', 390000000000020112, 'DEPARTMENT_MANAGER'),
    (390000000000010113, 'E20250113', 390000000000020113, 'EMPLOYEE'),
    (390000000000010114, 'E20250114', 390000000000020114, 'EMPLOYEE'),
    (390000000000010115, 'E20250115', 390000000000020115, 'EMPLOYEE'),
    (390000000000010116, 'E20250116', 390000000000020116, 'EMPLOYEE'),
    (390000000000010117, 'E20250117', 390000000000020117, 'EMPLOYEE'),
    (390000000000010118, 'E20250118', 390000000000020118, 'EMPLOYEE'),
    (390000000000010119, 'E20250119', 390000000000020119, 'EMPLOYEE'),
    (390000000000010120, 'E20250120', 390000000000020120, 'EMPLOYEE'),
    (390000000000010121, 'E20250121', 390000000000020121, 'DEPARTMENT_MANAGER'),
    (390000000000010122, 'E20250122', 390000000000020122, 'EMPLOYEE'),
    (390000000000010123, 'E20250123', 390000000000020123, 'EMPLOYEE'),
    (390000000000010124, 'E20250124', 390000000000020124, 'DEPARTMENT_MANAGER'),
    (390000000000010125, 'E20250125', 390000000000020125, 'EMPLOYEE'),
    (390000000000010126, 'E20250126', 390000000000020126, 'EMPLOYEE'),
    (390000000000010127, 'E20250127', 390000000000020127, 'DEPARTMENT_MANAGER'),
    (390000000000010128, 'E20250128', 390000000000020128, 'DEPARTMENT_MANAGER'),
    (390000000000010129, 'E20250129', 390000000000020129, 'EMPLOYEE'),
    (390000000000010130, 'E20250130', 390000000000020130, 'EMPLOYEE'),
    (390000000000010131, 'E20250131', 390000000000020131, 'FINANCE_SPECIALIST'),
    (390000000000010132, 'E20250132', 390000000000020132, 'HR_SPECIALIST'),
    (390000000000010133, 'E20250133', 390000000000020133, 'HR_SPECIALIST'),
    (390000000000010134, 'E20250134', 390000000000020134, 'FINANCE_SPECIALIST');

-- Preserve the existing canonical admin login and retire every duplicate Su Zhiyuan alias.
UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE account.employee_id = 390000000000020101
  AND account.employee_no <> 'admin';

UPDATE sys_user
SET employee_id = NULL,
    status = 'DISABLED',
    token_version = token_version + 1,
    is_deleted = 1,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE employee_id = 390000000000020101
  AND employee_no <> 'admin';

INSERT INTO sys_user
    (id, employee_no, password_hash, real_name, employee_id, email, mobile, status,
     first_login, failed_login_count, locked_until, token_version, password_update_time,
     is_deleted, creator_id, updater_id)
SELECT 394000000000010101, 'admin',
       '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy',
       '苏致远', 390000000000020101, 'suzhiyuan@flowora.test', '13800001101',
       'ACTIVE', 1, 0, NULL, 1, NULL, 0, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE employee_no = 'admin');

UPDATE sys_user
SET password_hash = '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy',
    real_name = '苏致远',
    employee_id = 390000000000020101,
    email = 'suzhiyuan@flowora.test',
    mobile = '13800001101',
    status = 'ACTIVE',
    first_login = 1,
    failed_login_count = 0,
    locked_until = NULL,
    token_version = token_version + 1,
    password_update_time = NULL,
    is_deleted = 0,
    updater_id = 0,
    update_time = CURRENT_TIMESTAMP
WHERE employee_no = 'admin';

-- Free canonical login names held by unrelated legacy rows.
UPDATE sys_user account
JOIN auth_test_account_repair_seed seed ON seed.login_name = account.employee_no
SET account.employee_no = CONCAT('RETIRED_', account.id),
    account.status = 'DISABLED',
    account.token_version = account.token_version + 1,
    account.is_deleted = 1,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE seed.login_name <> 'admin'
  AND (account.id <> seed.account_id OR account.employee_id <> seed.employee_id);

-- Retire duplicate employee bindings before restoring the coordinated account ids.
UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
JOIN auth_test_account_repair_seed seed ON seed.employee_id = account.employee_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP
WHERE seed.login_name <> 'admin'
  AND account.id <> seed.account_id;

UPDATE sys_user account
JOIN auth_test_account_repair_seed seed ON seed.employee_id = account.employee_id
SET account.employee_id = NULL,
    account.status = 'DISABLED',
    account.token_version = account.token_version + 1,
    account.is_deleted = 1,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE seed.login_name <> 'admin'
  AND account.id <> seed.account_id;

INSERT INTO sys_user
    (id, employee_no, password_hash, real_name, employee_id, status, first_login,
     failed_login_count, locked_until, token_version, password_update_time,
     is_deleted, creator_id, updater_id)
SELECT seed.account_id, seed.login_name,
       '$2a$10$VX5TzYxWoziUQDSQU4dpy.Sxn50i/JNCWkYewiNSSEpFR.A77bToy',
       seed.login_name, seed.employee_id, 'ACTIVE', 1, 0, NULL, 1, NULL, 0, 0, 0
FROM auth_test_account_repair_seed seed
WHERE seed.login_name <> 'admin'
ON DUPLICATE KEY UPDATE
    employee_no = VALUES(employee_no), password_hash = VALUES(password_hash),
    employee_id = VALUES(employee_id), status = 'ACTIVE', first_login = 1,
    failed_login_count = 0, locked_until = NULL, token_version = token_version + 1,
    password_update_time = NULL, is_deleted = 0, updater_id = 0,
    update_time = CURRENT_TIMESTAMP;

-- Rebuild one and only one duty role per coordinated active account.
UPDATE sys_user_role user_role
JOIN sys_user account ON account.id = user_role.user_id
JOIN auth_test_account_repair_seed seed ON seed.employee_id = account.employee_id
SET user_role.is_deleted = 1,
    user_role.updater_id = 0,
    user_role.update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_user_role (id, user_id, role_id, is_deleted, creator_id, updater_id)
SELECT 394000000000000000 + ROW_NUMBER() OVER (ORDER BY seed.account_id),
       account.id, role.id, 0, 0, 0
FROM auth_test_account_repair_seed seed
JOIN sys_user account ON account.employee_id = seed.employee_id
    AND account.employee_no = seed.login_name
    AND account.status = 'ACTIVE'
    AND account.is_deleted = 0
JOIN sys_role role ON role.role_code = seed.role_code
    AND role.status = 1
    AND role.is_deleted = 0
ON DUPLICATE KEY UPDATE
    is_deleted = 0, updater_id = 0, update_time = CURRENT_TIMESTAMP;

UPDATE sys_user
SET status = 'DISABLED', employee_id = NULL, first_login = 1,
    token_version = token_version + 1, is_deleted = 1,
    updater_id = 0, update_time = CURRENT_TIMESTAMP
WHERE employee_no = 'INIT_SYSTEM_ADMIN';

DROP TEMPORARY TABLE auth_test_account_repair_seed;

