CREATE TABLE sys_config (
    id BIGINT PRIMARY KEY,
    config_key VARCHAR(100) NOT NULL,
    config_value VARCHAR(1000) NOT NULL,
    config_name VARCHAR(100) NOT NULL,
    config_group VARCHAR(64) NOT NULL,
    value_type VARCHAR(32) NOT NULL,
    editable TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sys_config_key (config_key)
);
CREATE TABLE sys_dict_type (
    id BIGINT PRIMARY KEY, dict_code VARCHAR(64) NOT NULL, dict_name VARCHAR(100) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1, remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sys_dict_type_code (dict_code)
);
CREATE TABLE sys_dict_item (
    id BIGINT PRIMARY KEY, dict_type_id BIGINT NOT NULL, item_label VARCHAR(100) NOT NULL, item_value VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0, enabled TINYINT NOT NULL DEFAULT 1, remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dict_item_type_value (dict_type_id, item_value), KEY idx_dict_item_type (dict_type_id)
);
CREATE TABLE system_audit_log (
    id BIGINT PRIMARY KEY, operator_user_id BIGINT NOT NULL, operator_name VARCHAR(100) NULL,
    module VARCHAR(64) NOT NULL, operation VARCHAR(100) NOT NULL, business_type VARCHAR(64) NULL, business_id BIGINT NULL,
    request_id VARCHAR(64) NULL, request_method VARCHAR(16) NULL, request_uri VARCHAR(500) NULL, client_ip VARCHAR(64) NULL, user_agent VARCHAR(500) NULL,
    old_value JSON NULL, new_value JSON NULL, operation_status VARCHAR(16) NOT NULL, error_message VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_audit_operator_time (operator_user_id, create_time), KEY idx_audit_business (business_type, business_id), KEY idx_audit_request (request_id)
);
CREATE TABLE sys_job (
    id BIGINT PRIMARY KEY, job_code VARCHAR(100) NOT NULL, job_name VARCHAR(100) NOT NULL, cron_expression VARCHAR(100) NOT NULL,
    bean_name VARCHAR(100) NOT NULL, enabled TINYINT NOT NULL DEFAULT 1, remark VARCHAR(500) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sys_job_code (job_code)
);
CREATE TABLE sys_job_log (
    id BIGINT PRIMARY KEY, job_id BIGINT NOT NULL, job_code VARCHAR(100) NOT NULL, start_time DATETIME NOT NULL,
    end_time DATETIME NULL, duration_ms INT NULL, execute_status VARCHAR(16) NOT NULL, error_message VARCHAR(1000) NULL,
    trigger_type VARCHAR(32) NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_job_log_job_time (job_id, create_time)
);
