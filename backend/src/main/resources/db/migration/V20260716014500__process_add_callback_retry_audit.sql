CREATE TABLE process_callback_retry_audit (
    id BIGINT NOT NULL,
    event_id VARCHAR(64) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    retry_from_status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_callback_retry_request (request_id),
    KEY idx_callback_retry_event (event_id, create_time),
    CONSTRAINT fk_callback_retry_event FOREIGN KEY (event_id)
        REFERENCES process_callback_event (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Approval callback manual retry audit';
