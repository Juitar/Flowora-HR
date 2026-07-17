-- Normalize the 36 extended employee seed records. Keep only three ordinary employees
-- in probation so regularization can be tested without affecting department managers.
UPDATE employee
SET status = 2,
    resign_date = NULL,
    updater_id = 0
WHERE employee_no IN (
    'E20250001', 'E20250002',
    'E20250101', 'E20250102', 'E20250103', 'E20250104', 'E20250105',
    'E20250106', 'E20250107', 'E20250108', 'E20250109', 'E20250110',
    'E20250111', 'E20250112', 'E20250113', 'E20250114', 'E20250115',
    'E20250116', 'E20250117', 'E20250118', 'E20250119', 'E20250120',
    'E20250121', 'E20250122', 'E20250123', 'E20250124', 'E20250125',
    'E20250126', 'E20250127', 'E20250128', 'E20250129', 'E20250130',
    'E20250131', 'E20250132', 'E20250133', 'E20250134'
);

CREATE TEMPORARY TABLE employee_probation_repair (
    employee_no VARCHAR(12) NOT NULL,
    hire_date DATE NOT NULL,
    contract_sign_date DATE NOT NULL,
    PRIMARY KEY (employee_no)
);

INSERT INTO employee_probation_repair (employee_no, hire_date, contract_sign_date) VALUES
    ('E20250113', '2026-06-08', '2026-06-05'),
    ('E20250114', '2026-06-10', '2026-06-09'),
    ('E20250115', '2026-06-12', '2026-06-11');

UPDATE employee employee_record
JOIN employee_probation_repair repair ON repair.employee_no = employee_record.employee_no
SET employee_record.status = 1,
    employee_record.hire_date = repair.hire_date,
    employee_record.resign_date = NULL,
    employee_record.updater_id = 0;

UPDATE employee_work_info work_info
JOIN employee employee_record ON employee_record.id = work_info.employee_id
JOIN employee_probation_repair repair ON repair.employee_no = employee_record.employee_no
SET work_info.effective_start_date = repair.hire_date,
    work_info.effective_end_date = NULL,
    work_info.updater_id = 0
WHERE work_info.is_deleted = 0;

UPDATE employee_salary_info salary_info
JOIN employee employee_record ON employee_record.id = salary_info.employee_id
JOIN employee_probation_repair repair ON repair.employee_no = employee_record.employee_no
SET salary_info.effective_start_date = repair.hire_date,
    salary_info.effective_end_date = NULL,
    salary_info.updater_id = 0
WHERE salary_info.is_deleted = 0
  AND salary_info.effective_end_date IS NULL;

UPDATE employee_contract contract_record
JOIN employee employee_record ON employee_record.id = contract_record.employee_id
JOIN employee_probation_repair repair ON repair.employee_no = employee_record.employee_no
SET contract_record.start_date = repair.hire_date,
    contract_record.sign_date = repair.contract_sign_date,
    contract_record.updater_id = 0
WHERE contract_record.is_deleted = 0
  AND contract_record.is_renewal = 0;

DROP TEMPORARY TABLE employee_probation_repair;
