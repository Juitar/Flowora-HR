DROP PROCEDURE IF EXISTS repair_resigned_test_account_employee_no;

DELIMITER //

CREATE PROCEDURE repair_resigned_test_account_employee_no()
BEGIN
    DECLARE target_account_count INT DEFAULT 0;
    DECLARE source_account_count INT DEFAULT 0;
    DECLARE disabled_source_account_count INT DEFAULT 0;
    DECLARE archived_account_count INT DEFAULT 0;
    DECLARE archive_alias_conflict_count INT DEFAULT 0;

    SELECT COUNT(*)
    INTO target_account_count
    FROM sys_user
    WHERE id = 499100000000000116;

    SELECT COUNT(*)
    INTO source_account_count
    FROM sys_user
    WHERE id = 499100000000000116
      AND employee_id = 499000000000000116
      AND employee_no = '202607003'
      AND is_deleted = 0;

    SELECT COUNT(*)
    INTO disabled_source_account_count
    FROM sys_user
    WHERE id = 499100000000000116
      AND employee_id = 499000000000000116
      AND employee_no = '202607003'
      AND status = 'DISABLED'
      AND is_deleted = 0;

    SELECT COUNT(*)
    INTO archived_account_count
    FROM sys_user
    WHERE id = 499100000000000116
      AND employee_id = 499000000000000116
      AND employee_no = 'R1d27dc0b_499100000000000116'
      AND status = 'DISABLED'
      AND is_deleted = 0;

    IF target_account_count = 0 THEN
        -- Clean databases without this historical account need no repair.
        SET source_account_count = 0;
    ELSEIF archived_account_count = 1 THEN
        -- The repair has already reached its intended state.
        SET source_account_count = 0;
    ELSEIF source_account_count = 1 AND disabled_source_account_count = 0 THEN
        -- Seeded or active accounts have not reached the resigned state yet.
        SET source_account_count = 0;
    ELSEIF disabled_source_account_count <> 1 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Resigned account repair does not match the confirmed sys_user snapshot';
    ELSE
        SELECT COUNT(*)
        INTO archive_alias_conflict_count
        FROM sys_user
        WHERE employee_no = 'R1d27dc0b_499100000000000116'
          AND id <> 499100000000000116;

        IF archive_alias_conflict_count <> 0 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Resigned account archive alias is already occupied';
        END IF;

        UPDATE sys_user
        SET employee_no = 'R1d27dc0b_499100000000000116',
            status = 'DISABLED',
            updater_id = 0,
            update_time = CURRENT_TIMESTAMP
        WHERE id = 499100000000000116
          AND employee_id = 499000000000000116
          AND employee_no = '202607003'
          AND status = 'DISABLED'
          AND is_deleted = 0;

        IF ROW_COUNT() <> 1 THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Resigned account repair did not update exactly one sys_user row';
        END IF;
    END IF;
END//

DELIMITER ;

CALL repair_resigned_test_account_employee_no();

DROP PROCEDURE repair_resigned_test_account_employee_no;
