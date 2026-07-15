CREATE TABLE transfer_process (
 id BIGINT NOT NULL, process_no VARCHAR(32) NOT NULL, employee_id BIGINT NULL,
 transfer_type VARCHAR(32) NOT NULL, status TINYINT NOT NULL DEFAULT 0,
 effect_status VARCHAR(16) NOT NULL DEFAULT 'NOT_STARTED', effect_error_code VARCHAR(32) NULL,
 effect_error_message VARCHAR(256) NULL, organization_version VARCHAR(64) NULL,
 apply_reason VARCHAR(512) NULL, applicant_id BIGINT NOT NULL, process_instance_id BIGINT NULL,
 effective_date DATE NULL, actual_effective_date DATETIME NULL, reject_reason VARCHAR(512) NULL,
 close_reason VARCHAR(512) NULL, closed_time DATETIME NULL, version INT NOT NULL DEFAULT 0,
 is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 creator_id BIGINT NOT NULL, updater_id BIGINT NOT NULL, PRIMARY KEY(id),
 UNIQUE KEY uk_transfer_process_no(process_no), KEY idx_transfer_employee(employee_id),
 KEY idx_transfer_type_status(transfer_type,status), KEY idx_transfer_instance(process_instance_id),
 KEY idx_transfer_effective(transfer_type,status,effect_status,effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee transfer process';

CREATE TABLE transfer_onboarding (
 id BIGINT NOT NULL, process_id BIGINT NOT NULL, name VARCHAR(32) NOT NULL, gender TINYINT NOT NULL,
 phone VARCHAR(20) NOT NULL, email VARCHAR(128) NOT NULL, id_card VARCHAR(256) NOT NULL,
 expected_hire_date DATE NOT NULL, department_id BIGINT NOT NULL, position_id BIGINT NOT NULL,
 job_level VARCHAR(8) NULL, hire_type TINYINT NOT NULL, probation_months INT NOT NULL DEFAULT 3,
 probation_ratio DECIMAL(5,4) NOT NULL DEFAULT 0.8000, direct_report_id BIGINT NULL,
 contract_type TINYINT NOT NULL, contract_expire_date DATE NULL, salary_account_id BIGINT NOT NULL,
 base_salary DECIMAL(12,2) NOT NULL, position_allowance DECIMAL(12,2) NOT NULL DEFAULT 0,
 performance_base DECIMAL(12,2) NOT NULL DEFAULT 0, social_security_base DECIMAL(12,2) NOT NULL DEFAULT 0,
 social_security_rate DECIMAL(7,6) NOT NULL DEFAULT 0, housing_fund_base DECIMAL(12,2) NOT NULL DEFAULT 0,
 housing_fund_rate DECIMAL(7,6) NOT NULL DEFAULT 0, bank_account VARCHAR(256) NULL,
 bank_name VARCHAR(128) NULL, work_location VARCHAR(128) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_onboarding_process(process_id), KEY idx_transfer_onboarding_phone(phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Onboarding form';

CREATE TABLE transfer_regularization (
 id BIGINT NOT NULL, process_id BIGINT NOT NULL, employee_id BIGINT NOT NULL,
 probation_start_date DATE NOT NULL, probation_end_date DATE NOT NULL,
 performance_evaluation VARCHAR(1024) NOT NULL, result_type TINYINT NOT NULL,
 extended_probation_end DATE NULL, salary_adjustment DECIMAL(12,2) NULL, new_base_salary DECIMAL(12,2) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_regularization_process(process_id), KEY idx_transfer_regularization_employee(employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Regularization form';

CREATE TABLE transfer_transfer (
 id BIGINT NOT NULL, process_id BIGINT NOT NULL, employee_id BIGINT NOT NULL,
 old_dept_id BIGINT NOT NULL, new_dept_id BIGINT NOT NULL, old_position_id BIGINT NOT NULL,
 new_position_id BIGINT NULL, old_job_level VARCHAR(8) NULL, new_job_level VARCHAR(8) NULL,
 old_report_id BIGINT NULL, new_report_id BIGINT NULL, expected_relation_version INT NOT NULL,
 salary_adjustment DECIMAL(12,2) NULL, transfer_reason VARCHAR(512) NOT NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_transfer_process(process_id), KEY idx_transfer_transfer_employee(employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Job transfer form';

CREATE TABLE transfer_resignation (
 id BIGINT NOT NULL, process_id BIGINT NOT NULL, employee_id BIGINT NOT NULL,
 resign_date DATE NOT NULL, resign_reason VARCHAR(64) NOT NULL, resign_type VARCHAR(32) NOT NULL,
 detail_reason VARCHAR(512) NULL, handover_person_id BIGINT NOT NULL, handover_note VARCHAR(512) NULL,
 effective_department_id BIGINT NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_resignation_process(process_id),
 KEY idx_transfer_resignation_employee(employee_id), KEY idx_transfer_resignation_month(resign_date,effective_department_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Resignation form';

CREATE TABLE employee_resignation_intent (
 id BIGINT NOT NULL, intent_no VARCHAR(32) NOT NULL, employee_id BIGINT NOT NULL,
 expected_resign_date DATE NULL, reason_type VARCHAR(64) NOT NULL, reason_detail VARCHAR(512) NULL,
 contact_phone VARCHAR(20) NULL, status TINYINT NOT NULL DEFAULT 0, hr_handler_id BIGINT NULL,
 related_process_id BIGINT NULL, hr_remark VARCHAR(512) NULL, version INT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_resignation_intent_no(intent_no),
 KEY idx_resignation_intent_employee(employee_id,status), KEY idx_resignation_intent_process(related_process_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee resignation intent';

CREATE TABLE transfer_no_sequence (
 id BIGINT NOT NULL, sequence_type VARCHAR(8) NOT NULL, business_date DATE NOT NULL,
 current_seq INT NOT NULL DEFAULT 0, version INT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_sequence(sequence_type,business_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Transfer document number sequence';

CREATE TABLE transfer_operation_record (
 id BIGINT NOT NULL, request_id VARCHAR(64) NOT NULL, operation_type VARCHAR(32) NOT NULL,
 aggregate_id BIGINT NULL, status VARCHAR(16) NOT NULL, result_json JSON NULL, error_code VARCHAR(32) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_operation_request(request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Transfer command idempotency';

CREATE TABLE transfer_effect_execution (
 id BIGINT NOT NULL, process_id BIGINT NOT NULL, step_type VARCHAR(32) NOT NULL,
 request_id VARCHAR(64) NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING', attempt_count INT NOT NULL DEFAULT 0,
 result_json JSON NULL, error_code VARCHAR(32) NULL, error_message VARCHAR(256) NULL, next_retry_time DATETIME NULL,
 completed_time DATETIME NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_effect_step(process_id,step_type), UNIQUE KEY uk_transfer_effect_request(request_id),
 KEY idx_transfer_effect_retry(status,next_retry_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Transfer effect steps';

CREATE TABLE transfer_event_outbox (
 id BIGINT NOT NULL, event_id VARCHAR(64) NOT NULL, event_type VARCHAR(64) NOT NULL,
 aggregate_id VARCHAR(64) NOT NULL, payload JSON NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
 retry_count INT NOT NULL DEFAULT 0, next_retry_time DATETIME NULL, published_time DATETIME NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_outbox_event(event_id), KEY idx_transfer_outbox_dispatch(status,next_retry_time,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Transfer event outbox';

CREATE TABLE transfer_export_task (
 id BIGINT NOT NULL, task_id VARCHAR(64) NOT NULL, status VARCHAR(16) NOT NULL,
 operator_id BIGINT NOT NULL, request_id VARCHAR(64) NOT NULL, query_json JSON NOT NULL,
 total_count INT NOT NULL DEFAULT 0, attachment_id BIGINT NULL, file_name VARCHAR(128) NULL,
 error_code VARCHAR(32) NULL, error_message VARCHAR(256) NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_transfer_export_task(task_id), UNIQUE KEY uk_transfer_export_request(request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Transfer export task';

INSERT INTO sys_permission
 (id,parent_id,permission_code,permission_name,permission_type,module_code,route_path,api_url,http_method,component,sort_order)
VALUES
 (321000000000000200,NULL,'emp-flow:onboarding:create','发起入职流程','API','EMP_FLOW',NULL,'/api/v1/transfers/onboarding','POST',NULL,10),
 (321000000000000201,NULL,'emp-flow:regularization:create','发起转正流程','API','EMP_FLOW',NULL,'/api/v1/transfers/regularization','POST',NULL,20),
 (321000000000000202,NULL,'emp-flow:job-transfer:create','发起调岗流程','API','EMP_FLOW',NULL,'/api/v1/transfers/transfer','POST',NULL,30),
 (321000000000000203,NULL,'emp-flow:resignation:create','发起正式离职','API','EMP_FLOW',NULL,'/api/v1/transfers/resignation','POST',NULL,40),
 (321000000000000204,NULL,'emp-flow:resignation-intent:create','提交离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents','POST',NULL,50),
 (321000000000000205,NULL,'emp-flow:resignation-intent:view-self','查看本人离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/my','GET',NULL,60),
 (321000000000000206,NULL,'emp-flow:resignation-intent:cancel','撤销本人离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/cancel','POST',NULL,70),
 (321000000000000207,NULL,'emp-flow:resignation-intent:view','查看离职意向列表','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/pending','GET',NULL,80),
 (321000000000000208,NULL,'emp-flow:resignation-intent:handle','处理离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/reject','POST',NULL,90),
 (321000000000000209,NULL,'emp-flow:resignation-intent:convert','转换正式离职','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/convert','POST',NULL,100),
 (321000000000000210,NULL,'emp-flow:transfer:view','查看异动流程','API','EMP_FLOW',NULL,'/api/v1/transfers','GET',NULL,110),
 (321000000000000211,NULL,'emp-flow:transfer-detail:view','查看异动详情','API','EMP_FLOW',NULL,'/api/v1/transfers/*','GET',NULL,120),
 (321000000000000212,NULL,'emp-flow:transfer:withdraw','撤回异动流程','API','EMP_FLOW',NULL,'/api/v1/transfers/*/withdraw','POST',NULL,130),
 (321000000000000213,NULL,'emp-flow:transfer:confirm','确认员工入职','API','EMP_FLOW',NULL,'/api/v1/transfers/*/confirm-onboard','POST',NULL,140),
 (321000000000000214,NULL,'emp-flow:transfer:approve','审批异动流程','BUTTON','EMP_FLOW',NULL,NULL,NULL,NULL,150);

INSERT INTO sys_role_permission(id,role_id,permission_id,creator_id,updater_id)
SELECT 337000000000000000 + ROW_NUMBER() OVER(ORDER BY p.id),r.id,p.id,0,0
FROM sys_role r JOIN sys_permission p ON p.module_code='EMP_FLOW'
WHERE r.role_code='HR_SPECIALIST';

INSERT INTO sys_role_permission(id,role_id,permission_id,creator_id,updater_id)
SELECT 338000000000000000 + ROW_NUMBER() OVER(ORDER BY r.id,p.id),r.id,p.id,0,0
FROM sys_role r JOIN sys_permission p ON p.permission_code IN ('emp-flow:transfer:view','emp-flow:transfer-detail:view','emp-flow:transfer:approve')
WHERE r.role_code IN ('DEPARTMENT_MANAGER','CEO');

INSERT INTO sys_role_permission(id,role_id,permission_id,creator_id,updater_id)
SELECT 339000000000000000 + ROW_NUMBER() OVER(ORDER BY r.id,p.id),r.id,p.id,0,0
FROM sys_role r JOIN sys_permission p ON p.permission_code IN ('emp-flow:resignation-intent:create','emp-flow:resignation-intent:view-self','emp-flow:resignation-intent:cancel')
WHERE r.role_code='EMPLOYEE';
