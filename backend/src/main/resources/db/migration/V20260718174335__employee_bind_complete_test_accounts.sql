-- Requires V20260718120000__organization_employee_seed_complete_test_data.sql
-- and V20260718172106__auth_seed_complete_employee_test_accounts.sql.
-- This migration completes the employee-side account binding only.

DROP PROCEDURE IF EXISTS assert_complete_test_employee_account_bindings;

DELIMITER $$
CREATE PROCEDURE assert_complete_test_employee_account_bindings(IN require_binding TINYINT)
BEGIN
    IF (SELECT COUNT(*)
        FROM employee employee_record
        WHERE employee_record.id BETWEEN 499000000000000101 AND 499000000000000135
          AND employee_record.is_deleted = 0) <> 35 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Employee-account binding requires all 35 active seed employees';
    END IF;

    IF (SELECT COUNT(*)
        FROM employee employee_record
        JOIN sys_user account
          ON account.employee_id = employee_record.id
         AND account.employee_no = employee_record.employee_no
         AND account.status = 'ACTIVE'
         AND account.is_deleted = 0
        WHERE employee_record.id BETWEEN 499000000000000101 AND 499000000000000135
          AND employee_record.is_deleted = 0) <> 35
       OR (SELECT COUNT(DISTINCT account.employee_id)
           FROM sys_user account
           WHERE account.employee_id BETWEEN 499000000000000101 AND 499000000000000135
             AND account.status = 'ACTIVE'
             AND account.is_deleted = 0) <> 35 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Employee-account binding requires one active canonical account per seed employee';
    END IF;

    IF require_binding = 1 AND
       (SELECT COUNT(*)
        FROM employee employee_record
        JOIN sys_user account
          ON account.id = employee_record.user_id
         AND account.employee_id = employee_record.id
         AND account.employee_no = employee_record.employee_no
         AND account.status = 'ACTIVE'
         AND account.is_deleted = 0
        WHERE employee_record.id BETWEEN 499000000000000101 AND 499000000000000135
          AND employee_record.account_status = 'ACTIVE'
          AND employee_record.is_deleted = 0) <> 35 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Employee-account binding verification failed for the 35 seed employees';
    END IF;
END$$
DELIMITER ;

CALL assert_complete_test_employee_account_bindings(0);

UPDATE employee employee_record
JOIN sys_user account
  ON account.employee_id = employee_record.id
 AND account.employee_no = employee_record.employee_no
 AND account.status = 'ACTIVE'
 AND account.is_deleted = 0
SET employee_record.user_id = account.id,
    employee_record.account_status = 'ACTIVE',
    employee_record.version = employee_record.version + 1,
    employee_record.updater_id = 0,
    employee_record.update_time = CURRENT_TIMESTAMP
WHERE employee_record.id BETWEEN 499000000000000101 AND 499000000000000135
  AND employee_record.is_deleted = 0
  AND (employee_record.user_id IS NULL
       OR employee_record.user_id <> account.id
       OR employee_record.account_status <> 'ACTIVE');

CALL assert_complete_test_employee_account_bindings(1);

DROP PROCEDURE assert_complete_test_employee_account_bindings;
