-- Re-key only the confirmed 36 shared-test employee records.
-- Employee IDs and all employee-id based relationships remain unchanged.

DELIMITER $$
CREATE PROCEDURE assert_employee_number_rekey_snapshot()
BEGIN
    IF (SELECT COUNT(*) FROM employee_no_sequence) <> 0
       OR (SELECT COUNT(*) FROM employee_no_reuse_pool) <> 0
       OR (SELECT COUNT(*) FROM employee_no_reservation) <> 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-number migration requires empty sequence, reuse-pool, and reservation tables';
    END IF;

    IF (
        SELECT COUNT(*)
        FROM employee
        WHERE is_deleted = 0
          AND id IN (
            390000000000020001, 390000000000020002,
            390000000000020101, 390000000000020102, 390000000000020103, 390000000000020104,
            390000000000020105, 390000000000020106, 390000000000020107, 390000000000020108,
            390000000000020109, 390000000000020110, 390000000000020111, 390000000000020112,
            390000000000020113, 390000000000020114, 390000000000020115, 390000000000020116,
            390000000000020117, 390000000000020118, 390000000000020119, 390000000000020120,
            390000000000020121, 390000000000020122, 390000000000020123, 390000000000020124,
            390000000000020125, 390000000000020126, 390000000000020127, 390000000000020128,
            390000000000020129, 390000000000020130, 390000000000020131, 390000000000020132,
            390000000000020133, 390000000000020134
        )
    ) <> 36 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-number migration requires all 36 confirmed active test employees';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT COUNT(*) AS employee_count
            FROM employee employee_record
            JOIN employee_work_info work_info
                ON work_info.employee_id = employee_record.id AND work_info.is_deleted = 0
            JOIN department department_record
                ON department_record.id = work_info.department_id AND department_record.is_deleted = 0
            WHERE employee_record.is_deleted = 0
              AND employee_record.id IN (
                390000000000020001, 390000000000020002,
                390000000000020101, 390000000000020102, 390000000000020103, 390000000000020104,
                390000000000020105, 390000000000020106, 390000000000020107, 390000000000020108,
                390000000000020109, 390000000000020110, 390000000000020111, 390000000000020112,
                390000000000020113, 390000000000020114, 390000000000020115, 390000000000020116,
                390000000000020117, 390000000000020118, 390000000000020119, 390000000000020120,
                390000000000020121, 390000000000020122, 390000000000020123, 390000000000020124,
                390000000000020125, 390000000000020126, 390000000000020127, 390000000000020128,
                390000000000020129, 390000000000020130, 390000000000020131, 390000000000020132,
                390000000000020133, 390000000000020134
            )
            GROUP BY YEAR(employee_record.hire_date), department_record.code
            HAVING COUNT(*) > 999
        ) oversized_group
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-number migration cannot assign more than 999 employees to one year-and-department group';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM employee employee_record
        LEFT JOIN employee_work_info work_info
            ON work_info.employee_id = employee_record.id AND work_info.is_deleted = 0
        LEFT JOIN department department_record
            ON department_record.id = work_info.department_id AND department_record.is_deleted = 0
        WHERE employee_record.id IN (
            390000000000020001, 390000000000020002,
            390000000000020101, 390000000000020102, 390000000000020103, 390000000000020104,
            390000000000020105, 390000000000020106, 390000000000020107, 390000000000020108,
            390000000000020109, 390000000000020110, 390000000000020111, 390000000000020112,
            390000000000020113, 390000000000020114, 390000000000020115, 390000000000020116,
            390000000000020117, 390000000000020118, 390000000000020119, 390000000000020120,
            390000000000020121, 390000000000020122, 390000000000020123, 390000000000020124,
            390000000000020125, 390000000000020126, 390000000000020127, 390000000000020128,
            390000000000020129, 390000000000020130, 390000000000020131, 390000000000020132,
            390000000000020133, 390000000000020134
        )
          AND (work_info.employee_id IS NULL OR department_record.id IS NULL OR department_record.code NOT REGEXP '^[0-9]{2}$')
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-number migration requires every target employee to have one active work department with a two-digit code';
    END IF;
END$$
DELIMITER ;

CALL assert_employee_number_rekey_snapshot();
DROP PROCEDURE assert_employee_number_rekey_snapshot;

CREATE TEMPORARY TABLE employee_number_rekey (
    employee_id BIGINT NOT NULL PRIMARY KEY,
    old_employee_no VARCHAR(12) NOT NULL,
    entry_year SMALLINT NOT NULL,
    dept_code CHAR(2) NOT NULL,
    new_employee_no CHAR(9) NOT NULL UNIQUE
);

INSERT INTO employee_number_rekey (employee_id, old_employee_no, entry_year, dept_code, new_employee_no)
SELECT employee_record.id,
       employee_record.employee_no,
       YEAR(employee_record.hire_date),
       department_record.code,
       CONCAT(
           YEAR(employee_record.hire_date),
           department_record.code,
           LPAD(
               ROW_NUMBER() OVER (
                   PARTITION BY YEAR(employee_record.hire_date), department_record.code
                   ORDER BY employee_record.id
               ),
               3,
               '0'
           )
       )
FROM employee employee_record
JOIN employee_work_info work_info
    ON work_info.employee_id = employee_record.id AND work_info.is_deleted = 0
JOIN department department_record
    ON department_record.id = work_info.department_id AND department_record.is_deleted = 0
WHERE employee_record.id IN (
    390000000000020001, 390000000000020002,
    390000000000020101, 390000000000020102, 390000000000020103, 390000000000020104,
    390000000000020105, 390000000000020106, 390000000000020107, 390000000000020108,
    390000000000020109, 390000000000020110, 390000000000020111, 390000000000020112,
    390000000000020113, 390000000000020114, 390000000000020115, 390000000000020116,
    390000000000020117, 390000000000020118, 390000000000020119, 390000000000020120,
    390000000000020121, 390000000000020122, 390000000000020123, 390000000000020124,
    390000000000020125, 390000000000020126, 390000000000020127, 390000000000020128,
    390000000000020129, 390000000000020130, 390000000000020131, 390000000000020132,
    390000000000020133, 390000000000020134
)
  AND employee_record.is_deleted = 0;

UPDATE employee employee_record
JOIN employee_number_rekey rekey ON rekey.employee_id = employee_record.id
SET employee_record.employee_no = rekey.new_employee_no,
    employee_record.updater_id = 0;

UPDATE employee_contract contract_record
JOIN employee_number_rekey rekey ON rekey.employee_id = contract_record.employee_id
SET contract_record.contract_no = CONCAT('FL-', rekey.entry_year, '-', rekey.new_employee_no),
    contract_record.updater_id = 0
WHERE contract_record.is_deleted = 0
  AND contract_record.contract_no = CONCAT('FL-2025-', rekey.old_employee_no);

ALTER TABLE employee_no_sequence MODIFY COLUMN dept_code CHAR(2) NOT NULL;
ALTER TABLE employee_no_reuse_pool MODIFY COLUMN dept_code CHAR(2) NOT NULL;
ALTER TABLE employee_no_reservation MODIFY COLUMN dept_code CHAR(2) NOT NULL;

INSERT INTO employee_no_sequence (
    id, year, dept_code, current_seq, version, creator_id, updater_id
)
SELECT ROW_NUMBER() OVER (ORDER BY entry_year, dept_code),
       entry_year,
       dept_code,
       MAX(CAST(RIGHT(new_employee_no, 3) AS UNSIGNED)),
       0,
       0,
       0
FROM employee_number_rekey
GROUP BY entry_year, dept_code;

DROP TEMPORARY TABLE employee_number_rekey;
