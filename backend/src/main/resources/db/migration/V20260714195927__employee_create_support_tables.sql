CREATE TABLE employee_no_sequence (
 id BIGINT NOT NULL, year SMALLINT NOT NULL, dept_code VARCHAR(4) NOT NULL, current_seq INT NOT NULL DEFAULT 0,
 version INT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_employee_no_year_dept(year,dept_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee number sequence';

CREATE TABLE employee_no_reuse_pool (
 id BIGINT NOT NULL, employee_no VARCHAR(12) NOT NULL, year SMALLINT NOT NULL, dept_code VARCHAR(4) NOT NULL,
 source_employee_id BIGINT NULL, used_employee_id BIGINT NULL, status TINYINT NOT NULL DEFAULT 0,
 release_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, used_time DATETIME NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 creator_id BIGINT NOT NULL, updater_id BIGINT NOT NULL, PRIMARY KEY(id),
 KEY idx_employee_no_pool_number(employee_no), KEY idx_employee_no_pool_pick(year,dept_code,status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Reusable employee numbers';

CREATE TABLE employee_no_reservation (
 id BIGINT NOT NULL, reservation_id VARCHAR(64) NOT NULL, request_id VARCHAR(64) NOT NULL, employee_no VARCHAR(12) NOT NULL,
 entry_year SMALLINT NOT NULL, dept_code VARCHAR(4) NOT NULL, source_type VARCHAR(16) NOT NULL, source_id BIGINT NULL,
 employee_id BIGINT NULL, status VARCHAR(16) NOT NULL, expires_at DATETIME NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, PRIMARY KEY(id),
 UNIQUE KEY uk_employee_no_reservation_id(reservation_id), UNIQUE KEY uk_employee_no_reservation_request(request_id),
 KEY idx_employee_no_reservation_expiry(status,expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee number reservations';

CREATE TABLE employee_command_record (
 id BIGINT NOT NULL, request_id VARCHAR(64) NOT NULL, command_type VARCHAR(32) NOT NULL,
 process_id VARCHAR(64) NULL, change_type VARCHAR(32) NULL, employee_id BIGINT NULL, status VARCHAR(16) NOT NULL,
 result_json JSON NULL, error_code INT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, PRIMARY KEY(id),
 UNIQUE KEY uk_employee_command_request(request_id), UNIQUE KEY uk_employee_command_process(process_id,change_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee command idempotency';

CREATE TABLE employee_io_task (
 id BIGINT NOT NULL, task_id VARCHAR(64) NOT NULL, task_type VARCHAR(16) NOT NULL, mode VARCHAR(16) NULL,
 status VARCHAR(16) NOT NULL, operator_id BIGINT NOT NULL, request_id VARCHAR(64) NULL,
 total_count INT NOT NULL DEFAULT 0, success_count INT NOT NULL DEFAULT 0, failure_count INT NOT NULL DEFAULT 0,
 source_attachment_id BIGINT NULL, result_attachment_id BIGINT NULL, error_summary VARCHAR(512) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_employee_io_task(task_id), UNIQUE KEY uk_employee_io_request(request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee import and export tasks';

CREATE TABLE employee_event_outbox (
 id BIGINT NOT NULL, event_id VARCHAR(64) NOT NULL, event_type VARCHAR(64) NOT NULL, aggregate_id VARCHAR(64) NOT NULL,
 payload JSON NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING', retry_count INT NOT NULL DEFAULT 0,
 next_retry_time DATETIME NULL, published_time DATETIME NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, PRIMARY KEY(id),
 UNIQUE KEY uk_employee_outbox_event(event_id), KEY idx_employee_outbox_dispatch(status,next_retry_time,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee event outbox';
