-- Normalize the current shared-test organization snapshot to immutable two-digit department codes.
-- This migration intentionally fails if the database snapshot changes before execution.

DELIMITER $$
CREATE PROCEDURE assert_organization_department_code_snapshot()
BEGIN
    IF (SELECT COUNT(*) FROM department WHERE is_deleted = 0) <> 15 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Department-code migration requires exactly 15 active departments';
    END IF;

    IF (SELECT COUNT(*) FROM department WHERE is_deleted <> 0) <> 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Department-code migration requires a separately confirmed mapping for logically deleted departments';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM (
            SELECT 310000000000000001 AS id, 'HQ' AS old_code UNION ALL
            SELECT 310000000000000002, 'RD' UNION ALL
            SELECT 310000000000000003, 'FE' UNION ALL
            SELECT 310000000000000004, 'BE' UNION ALL
            SELECT 310000000000000005, 'HR' UNION ALL
            SELECT 310000000000000006, 'FIN' UNION ALL
            SELECT 310000000000000007, 'QA' UNION ALL
            SELECT 310000000000000011, 'OPS' UNION ALL
            SELECT 310000000000000012, 'MKT' UNION ALL
            SELECT 310000000000000014, 'REC' UNION ALL
            SELECT 310000000000000016, 'TRS' UNION ALL
            SELECT 310000000000000017, 'ACC' UNION ALL
            SELECT 2077699560497414145, 'D018TG99' UNION ALL
            SELECT 2077699964341780482, 'D00IAWW6' UNION ALL
            SELECT 2077700130641739777, 'D00OZ1EL'
        ) expected
        LEFT JOIN department actual ON actual.id = expected.id
        WHERE actual.id IS NULL OR actual.is_deleted <> 0 OR actual.code <> expected.old_code
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Department-code migration snapshot does not match the confirmed database state';
    END IF;
END$$
DELIMITER ;

CALL assert_organization_department_code_snapshot();
DROP PROCEDURE assert_organization_department_code_snapshot;

CREATE TEMPORARY TABLE department_code_rekey (
    department_id BIGINT NOT NULL PRIMARY KEY,
    new_code CHAR(2) NOT NULL UNIQUE
);

INSERT INTO department_code_rekey (department_id, new_code) VALUES
    (310000000000000001, '01'),
    (310000000000000002, '02'),
    (310000000000000003, '03'),
    (310000000000000004, '04'),
    (310000000000000005, '05'),
    (310000000000000006, '06'),
    (310000000000000007, '07'),
    (310000000000000011, '08'),
    (310000000000000012, '09'),
    (310000000000000014, '10'),
    (310000000000000016, '11'),
    (310000000000000017, '12'),
    (2077699560497414145, '13'),
    (2077699964341780482, '14'),
    (2077700130641739777, '15');

UPDATE department actual
JOIN department_code_rekey rekey ON rekey.department_id = actual.id
SET actual.code = rekey.new_code;

ALTER TABLE department
    MODIFY COLUMN code CHAR(2) NOT NULL,
    ADD CONSTRAINT ck_department_code_two_digits CHECK (code REGEXP '^[0-9]{2}$');

DROP TEMPORARY TABLE department_code_rekey;
