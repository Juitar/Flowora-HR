CREATE TABLE file_attachment (
    id BIGINT PRIMARY KEY, request_id VARCHAR(64) NOT NULL, original_name VARCHAR(255) NOT NULL, file_ext VARCHAR(32) NOT NULL,
    content_type VARCHAR(100) NOT NULL, file_size BIGINT NOT NULL, bucket_name VARCHAR(100) NOT NULL, object_key VARCHAR(500) NOT NULL,
    file_hash VARCHAR(128) NULL, business_type VARCHAR(64) NULL, business_id BIGINT NULL, upload_user_id BIGINT NOT NULL,
    file_status VARCHAR(16) NOT NULL, visibility VARCHAR(32) NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NULL, updater_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_file_object_key (bucket_name, object_key), UNIQUE KEY uk_file_request_user (request_id, upload_user_id),
    KEY idx_file_business (business_type, business_id), KEY idx_file_upload_user_time (upload_user_id, create_time)
);
