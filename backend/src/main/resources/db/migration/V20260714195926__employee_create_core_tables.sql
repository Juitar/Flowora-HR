CREATE TABLE employee (
 id BIGINT NOT NULL, employee_no VARCHAR(12) NOT NULL, user_id BIGINT NULL,
 account_status VARCHAR(32) NOT NULL DEFAULT 'NOT_OPENED', status TINYINT NOT NULL DEFAULT 1,
 hire_date DATE NOT NULL, hire_type TINYINT NOT NULL, resign_date DATE NULL, version INT NOT NULL DEFAULT 0,
 is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 creator_id BIGINT NOT NULL, updater_id BIGINT NOT NULL, PRIMARY KEY(id), KEY idx_employee_no(employee_no),
 UNIQUE KEY uk_employee_user(user_id), KEY idx_employee_status(status), KEY idx_employee_hire_date(hire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee master';

CREATE TABLE employee_personal_info (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, name VARCHAR(32) NOT NULL, gender TINYINT NOT NULL,
 phone VARCHAR(20) NOT NULL, email VARCHAR(128) NOT NULL, id_card VARCHAR(256) NOT NULL,
 birthday DATE NULL, registered_address VARCHAR(256) NULL, current_address VARCHAR(256) NULL,
 emergency_contact VARCHAR(32) NULL, emergency_phone VARCHAR(20) NULL, is_deleted TINYINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 creator_id BIGINT NOT NULL, updater_id BIGINT NOT NULL, PRIMARY KEY(id), UNIQUE KEY uk_employee_personal(employee_id),
 KEY idx_employee_personal_name(name), KEY idx_employee_personal_phone(phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee personal information';

CREATE TABLE employee_work_info (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, department_id BIGINT NOT NULL, position_id BIGINT NOT NULL,
 job_level VARCHAR(8) NULL, direct_report_id BIGINT NULL, work_location VARCHAR(128) NULL,
 effective_start_date DATE NOT NULL, effective_end_date DATE NULL, version INT NOT NULL DEFAULT 0,
 is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NOT NULL,
 updater_id BIGINT NOT NULL, PRIMARY KEY(id), UNIQUE KEY uk_employee_work(employee_id),
 KEY idx_employee_work_department(department_id), KEY idx_employee_work_position(position_id), KEY idx_employee_work_report(direct_report_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Current employee work information';

CREATE TABLE employee_salary_info (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, contract_type TINYINT NOT NULL, contract_expire_date DATE NULL,
 probation_ratio DECIMAL(5,4) NOT NULL DEFAULT 0.8000, salary_account_id BIGINT NOT NULL,
 base_salary DECIMAL(12,2) NOT NULL, position_allowance DECIMAL(12,2) NOT NULL DEFAULT 0,
 performance_base DECIMAL(12,2) NOT NULL DEFAULT 0, social_security_base DECIMAL(12,2) NOT NULL DEFAULT 0,
 social_security_rate DECIMAL(7,6) NOT NULL DEFAULT 0, housing_fund_base DECIMAL(12,2) NOT NULL DEFAULT 0,
 housing_fund_rate DECIMAL(7,6) NOT NULL DEFAULT 0, bank_account VARCHAR(256) NULL, bank_name VARCHAR(128) NULL,
 effective_start_date DATE NOT NULL, effective_end_date DATE NULL, version INT NOT NULL DEFAULT 0,
 is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NOT NULL,
 updater_id BIGINT NOT NULL, PRIMARY KEY(id), UNIQUE KEY uk_employee_salary_start(employee_id,effective_start_date),
 KEY idx_employee_salary_effective(employee_id,effective_start_date,effective_end_date), KEY idx_employee_salary_account(salary_account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Current and future employee salary profiles';

CREATE TABLE employee_work_history (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, old_dept_id BIGINT NULL, new_dept_id BIGINT NULL,
 old_position_id BIGINT NULL, new_position_id BIGINT NULL, old_job_level VARCHAR(8) NULL, new_job_level VARCHAR(8) NULL,
 old_report_id BIGINT NULL, new_report_id BIGINT NULL, change_type VARCHAR(32) NOT NULL, change_reason VARCHAR(256) NULL,
 effective_date DATE NOT NULL, operator_id BIGINT NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), KEY idx_employee_work_history(employee_id,effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee work history';

CREATE TABLE employee_salary_history (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, old_base_salary DECIMAL(12,2) NULL, new_base_salary DECIMAL(12,2) NULL,
 old_salary_account_id BIGINT NULL, new_salary_account_id BIGINT NULL, change_reason VARCHAR(256) NULL,
 effective_date DATE NOT NULL, operator_id BIGINT NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), KEY idx_employee_salary_history(employee_id,effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee salary history';

CREATE TABLE employee_contract (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, contract_no VARCHAR(32) NOT NULL, contract_type TINYINT NOT NULL,
 start_date DATE NOT NULL, end_date DATE NULL, sign_date DATE NOT NULL, is_renewal TINYINT NOT NULL DEFAULT 0,
 attachment_id BIGINT NULL, is_deleted TINYINT NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, creator_id BIGINT NOT NULL,
 updater_id BIGINT NOT NULL, PRIMARY KEY(id), KEY idx_employee_contract(employee_id), KEY idx_employee_contract_end(end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee contracts';

CREATE TABLE employee_change_log (
 id BIGINT NOT NULL, employee_id BIGINT NOT NULL, field_name VARCHAR(64) NOT NULL, field_desc VARCHAR(64) NULL,
 old_value VARCHAR(512) NULL, new_value VARCHAR(512) NULL, change_type VARCHAR(32) NOT NULL,
 operator_id BIGINT NULL, remark VARCHAR(256) NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), KEY idx_employee_change(employee_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee field change log';
