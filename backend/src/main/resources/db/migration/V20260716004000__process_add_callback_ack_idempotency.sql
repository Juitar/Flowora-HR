ALTER TABLE process_callback_event
    ADD COLUMN ack_request_id VARCHAR(64) NULL AFTER consumer_status,
    ADD UNIQUE KEY uk_callback_ack_request (ack_request_id);
