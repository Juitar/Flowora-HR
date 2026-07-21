-- Synchronize the 36 re-keyed employee numbers to their login accounts.
-- This follows V20260717173001 and preserves the canonical admin account's old login snapshot.

CREATE TEMPORARY TABLE employee_account_rekey (
    employee_id BIGINT NOT NULL PRIMARY KEY,
    old_employee_no VARCHAR(32) NOT NULL UNIQUE,
    new_employee_no CHAR(9) NULL UNIQUE
);

INSERT INTO employee_account_rekey (employee_id, old_employee_no) VALUES
    (390000000000020001, 'E20250001'),
    (390000000000020002, 'E20250002'),
    (390000000000020101, 'admin'),
    (390000000000020102, 'E20250102'), (390000000000020103, 'E20250103'),
    (390000000000020104, 'E20250104'), (390000000000020105, 'E20250105'),
    (390000000000020106, 'E20250106'), (390000000000020107, 'E20250107'),
    (390000000000020108, 'E20250108'), (390000000000020109, 'E20250109'),
    (390000000000020110, 'E20250110'), (390000000000020111, 'E20250111'),
    (390000000000020112, 'E20250112'), (390000000000020113, 'E20250113'),
    (390000000000020114, 'E20250114'), (390000000000020115, 'E20250115'),
    (390000000000020116, 'E20250116'), (390000000000020117, 'E20250117'),
    (390000000000020118, 'E20250118'), (390000000000020119, 'E20250119'),
    (390000000000020120, 'E20250120'), (390000000000020121, 'E20250121'),
    (390000000000020122, 'E20250122'), (390000000000020123, 'E20250123'),
    (390000000000020124, 'E20250124'), (390000000000020125, 'E20250125'),
    (390000000000020126, 'E20250126'), (390000000000020127, 'E20250127'),
    (390000000000020128, 'E20250128'), (390000000000020129, 'E20250129'),
    (390000000000020130, 'E20250130'), (390000000000020131, 'E20250131'),
    (390000000000020132, 'E20250132'), (390000000000020133, 'E20250133'),
    (390000000000020134, 'E20250134');

UPDATE employee_account_rekey rekey
JOIN employee employee_record ON employee_record.id = rekey.employee_id
SET rekey.new_employee_no = employee_record.employee_no;

DELIMITER $$
CREATE PROCEDURE assert_employee_account_rekey_snapshot()
BEGIN
    IF (SELECT COUNT(*) FROM employee_account_rekey) <> 36
       OR (SELECT COUNT(*) FROM employee_account_rekey WHERE new_employee_no IS NULL OR new_employee_no NOT REGEXP '^[0-9]{9}$') <> 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-account rekey requires all 36 re-keyed employee numbers';
    END IF;

    IF (
        SELECT COUNT(*)
        FROM employee_account_rekey rekey
        JOIN sys_user account ON account.employee_id = rekey.employee_id
            AND account.employee_no = rekey.old_employee_no
            AND account.is_deleted = 0
    ) <> 36 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-account rekey requires the confirmed active account and old employee-number snapshot';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM employee_account_rekey rekey
        JOIN sys_user account ON account.employee_no = rekey.new_employee_no
        WHERE account.employee_id <> rekey.employee_id
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Employee-account rekey cannot overwrite an existing login employee number';
    END IF;
END$$
DELIMITER ;

CALL assert_employee_account_rekey_snapshot();
DROP PROCEDURE assert_employee_account_rekey_snapshot;

UPDATE sys_user account
JOIN employee_account_rekey rekey
    ON rekey.employee_id = account.employee_id
   AND rekey.old_employee_no = account.employee_no
SET account.employee_no = rekey.new_employee_no,
    account.token_version = account.token_version + 1,
    account.updater_id = 0,
    account.update_time = CURRENT_TIMESTAMP
WHERE account.is_deleted = 0;

DROP TEMPORARY TABLE employee_account_rekey;
