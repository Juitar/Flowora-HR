ALTER TABLE process_instance
    ADD COLUMN business_module VARCHAR(64) NULL AFTER process_type,
    ADD COLUMN business_id BIGINT NULL AFTER business_module,
    ADD COLUMN business_code VARCHAR(128) NULL AFTER business_id,
    ADD COLUMN callback_key VARCHAR(128) NULL AFTER business_summary,
    ADD COLUMN submit_round INT NULL AFTER callback_key;

UPDATE process_instance
SET business_module = 'LEGACY',
    business_id = id,
    business_code = business_key,
    callback_key = 'legacyCallback',
    submit_round = 1
WHERE business_module IS NULL
   OR business_id IS NULL
   OR business_code IS NULL
   OR callback_key IS NULL
   OR submit_round IS NULL;

ALTER TABLE process_instance
    MODIFY COLUMN business_module VARCHAR(64) NOT NULL,
    MODIFY COLUMN business_id BIGINT NOT NULL,
    MODIFY COLUMN business_code VARCHAR(128) NOT NULL,
    MODIFY COLUMN callback_key VARCHAR(128) NOT NULL,
    MODIFY COLUMN submit_round INT NOT NULL,
    ADD UNIQUE KEY uk_process_business_round (business_module, business_id, submit_round),
    ADD KEY idx_process_callback (callback_key, status);

CREATE TABLE process_callback_event (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    instance_id BIGINT NOT NULL,
    business_module VARCHAR(64) NOT NULL,
    business_id BIGINT NOT NULL,
    result VARCHAR(32) NOT NULL,
    callback_key VARCHAR(128) NOT NULL,
    payload_json JSON NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    delivery_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_time DATETIME NULL,
    last_error_code VARCHAR(64) NULL,
    last_error VARCHAR(500) NULL,
    consumer_name VARCHAR(64) NULL,
    consumer_status VARCHAR(32) NULL,
    acknowledged_at DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_callback_event_id (event_id),
    KEY idx_callback_retry (delivery_status, next_retry_time),
    KEY idx_callback_instance (instance_id),
    CONSTRAINT fk_callback_event_instance FOREIGN KEY (instance_id) REFERENCES process_instance (id),
    CONSTRAINT ck_callback_result CHECK (result IN ('APPROVED', 'REJECTED', 'CANCELLED', 'TERMINATED')),
    CONSTRAINT ck_callback_delivery_status CHECK (delivery_status IN ('PENDING', 'SUCCESS', 'RETRYING', 'DEAD', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval completion callback outbox';
