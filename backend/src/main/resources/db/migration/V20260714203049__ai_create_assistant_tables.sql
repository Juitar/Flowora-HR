CREATE TABLE ai_session (
    id BIGINT PRIMARY KEY, user_id BIGINT NOT NULL, title VARCHAR(100) NOT NULL, last_module VARCHAR(50) NULL,
    last_page_route VARCHAR(255) NULL, status VARCHAR(20) NOT NULL, last_message_time DATETIME NULL, version INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_ai_session_user_status_time (user_id, status, last_message_time)
);
CREATE TABLE ai_message (
    id BIGINT PRIMARY KEY, session_id BIGINT NOT NULL, user_id BIGINT NOT NULL, client_message_id VARCHAR(64) NULL,
    parent_message_id BIGINT NULL, request_id VARCHAR(64) NULL, role VARCHAR(20) NOT NULL, content_summary TEXT NOT NULL,
    intent_type VARCHAR(50) NULL, status VARCHAR(30) NOT NULL, last_sequence INT NOT NULL DEFAULT 0,
    context_snapshot JSON NULL, tool_calls JSON NULL, evidence JSON NULL, warnings JSON NULL, model_name VARCHAR(100) NULL,
    prompt_tokens INT NULL, completion_tokens INT NULL, latency_ms INT NULL, error_code VARCHAR(40) NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_ai_message_session_client (session_id, client_message_id), KEY idx_ai_message_session_time (session_id, create_time), KEY idx_ai_message_request (request_id)
);
CREATE TABLE ai_action_draft (
    id BIGINT PRIMARY KEY, session_id BIGINT NOT NULL, message_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
    action_type VARCHAR(50) NOT NULL, target_module VARCHAR(50) NOT NULL, business_payload JSON NOT NULL,
    risk_level VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL, prefill_token_hash CHAR(64) NULL,
    expire_time DATETIME NOT NULL, version INT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    KEY idx_ai_draft_user_status_expire (user_id, status, expire_time)
);
CREATE TABLE ai_feedback (
    id BIGINT PRIMARY KEY, message_id BIGINT NOT NULL, user_id BIGINT NOT NULL, feedback_type VARCHAR(20) NOT NULL,
    reason_code VARCHAR(40) NULL, comment_summary VARCHAR(500) NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_ai_feedback_user_message (user_id, message_id)
);
CREATE TABLE ai_call_log (
    id BIGINT PRIMARY KEY, request_id VARCHAR(64) NOT NULL, user_id BIGINT NULL, session_id BIGINT NULL, message_id BIGINT NULL,
    page_route VARCHAR(255) NULL, intent_type VARCHAR(50) NULL, tool_code VARCHAR(100) NULL, permission_result VARCHAR(30) NULL,
    model_name VARCHAR(100) NULL, tokens INT NULL, latency_ms INT NULL, status VARCHAR(30) NOT NULL, result_summary TEXT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, KEY idx_ai_call_request (request_id), KEY idx_ai_call_time (create_time)
);
