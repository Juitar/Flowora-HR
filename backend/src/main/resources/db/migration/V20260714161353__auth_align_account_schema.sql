ALTER TABLE sys_user
    MODIFY COLUMN id BIGINT NOT NULL,
    CHANGE COLUMN created_at create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHANGE COLUMN updated_at update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    ADD COLUMN real_name VARCHAR(64) NULL AFTER password_hash,
    ADD COLUMN employee_id BIGINT NULL AFTER real_name,
    ADD COLUMN email VARCHAR(128) NULL AFTER employee_id,
    ADD COLUMN mobile VARCHAR(32) NULL AFTER email,
    ADD COLUMN first_login TINYINT NOT NULL DEFAULT 1 AFTER status,
    ADD COLUMN failed_login_count INT NOT NULL DEFAULT 0 AFTER first_login,
    ADD COLUMN locked_until DATETIME NULL AFTER failed_login_count,
    ADD COLUMN last_login_time DATETIME NULL AFTER locked_until,
    ADD COLUMN last_login_ip VARCHAR(64) NULL AFTER last_login_time,
    ADD COLUMN token_version INT NOT NULL DEFAULT 1 AFTER last_login_ip,
    ADD COLUMN password_update_time DATETIME NULL AFTER token_version,
    ADD COLUMN is_deleted TINYINT NOT NULL DEFAULT 0 AFTER password_update_time,
    ADD COLUMN creator_id BIGINT NULL AFTER update_time,
    ADD COLUMN updater_id BIGINT NULL AFTER creator_id;

UPDATE sys_user
SET real_name = employee_no
WHERE real_name IS NULL OR real_name = '';

-- Preserve the usability of accounts that existed before this migration.
-- Accounts created by the account-management module after this migration still
-- inherit first_login = 1 and must complete the initial-password flow.
UPDATE sys_user
SET first_login = 0,
    password_update_time = COALESCE(password_update_time, CURRENT_TIMESTAMP);

UPDATE sys_user
SET status = CASE status
    WHEN 'NORMAL' THEN 'ACTIVE'
    WHEN '1' THEN 'ACTIVE'
    WHEN '2' THEN 'LOCKED'
    WHEN '3' THEN 'DISABLED'
    WHEN '4' THEN 'PASSWORD_EXPIRED'
    ELSE status
END;

ALTER TABLE sys_user
    MODIFY COLUMN real_name VARCHAR(64) NOT NULL,
    MODIFY COLUMN status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    ADD KEY idx_sys_user_employee_id (employee_id),
    ADD KEY idx_sys_user_status (status);

CREATE TABLE sys_login_log (
    id BIGINT NOT NULL,
    user_id BIGINT NULL,
    employee_no VARCHAR(32) NOT NULL,
    login_ip VARCHAR(64) NULL,
    user_agent VARCHAR(255) NULL,
    login_result VARCHAR(32) NOT NULL,
    fail_reason VARCHAR(255) NULL,
    login_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL,
    updater_id BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_login_log_user_time (user_id, login_time),
    KEY idx_login_log_employee_no (employee_no, login_time),
    KEY idx_login_log_result (login_result, login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志';
