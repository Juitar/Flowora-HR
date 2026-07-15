CREATE TABLE notification_template (
    id BIGINT PRIMARY KEY, template_code VARCHAR(64) NOT NULL, template_name VARCHAR(100) NOT NULL,
    channel VARCHAR(32) NOT NULL, title_template VARCHAR(200) NOT NULL, content_template TEXT NOT NULL, variables_schema JSON NULL,
    enabled TINYINT NOT NULL DEFAULT 1, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_notification_template_code (template_code)
);
CREATE TABLE notification_message (
    id BIGINT PRIMARY KEY, request_id VARCHAR(64) NOT NULL, receiver_user_id BIGINT NOT NULL, sender_user_id BIGINT NULL,
    business_type VARCHAR(64) NOT NULL, business_id BIGINT NULL, template_code VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL, content TEXT NOT NULL, link_url VARCHAR(500) NULL, priority VARCHAR(16) NOT NULL,
    read_status VARCHAR(16) NOT NULL, read_time DATETIME NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_notification_request_receiver_template (request_id, receiver_user_id, template_code),
    KEY idx_receiver_read_time (receiver_user_id, read_status, create_time), KEY idx_notification_business (business_type, business_id)
);
CREATE TABLE notification_send_log (
    id BIGINT PRIMARY KEY, message_id BIGINT NULL, receiver_user_id BIGINT NOT NULL, channel VARCHAR(32) NOT NULL,
    target_address VARCHAR(200) NULL, send_status VARCHAR(16) NOT NULL, retry_count INT NOT NULL DEFAULT 0,
    next_retry_time DATETIME NULL, error_message VARCHAR(500) NULL, sent_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_send_log_status_retry (send_status, next_retry_time), KEY idx_send_log_message (message_id)
);
