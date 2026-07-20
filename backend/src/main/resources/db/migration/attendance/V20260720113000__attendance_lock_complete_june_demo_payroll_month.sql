-- Lock the attendance inputs consumed by the completed June demonstration payroll batch.
-- This is a follow-up migration because the original demo seed migrations are immutable history.

UPDATE att_monthly_summary summary
JOIN sal_salary_batch_member member
  ON member.employee_id = summary.employee_id
 AND member.batch_id = 480620800000000001
JOIN sal_salary_batch batch
  ON batch.id = member.batch_id
 AND batch.status = 'LOCKED'
 AND batch.is_deleted = 0
SET summary.status = 'LOCKED',
    summary.locked_by_salary_batch_id = batch.id,
    summary.lock_time = '2026-07-10 10:00:00'
WHERE summary.summary_month = '2026-06'
  AND ((summary.status = 'CONFIRMED' AND summary.locked_by_salary_batch_id IS NULL)
       OR (summary.status = 'LOCKED' AND summary.locked_by_salary_batch_id = batch.id));

INSERT INTO att_monthly_lock_operation (
    id, request_id, employee_id, summary_month, salary_batch_id, operation_type, processed_time
)
SELECT 480621300000000000 + MOD(summary.employee_id, 1000),
       CONCAT('pc-seed-att-lock-202606-', summary.employee_id),
       summary.employee_id, summary.summary_month, summary.locked_by_salary_batch_id,
       'LOCK', '2026-07-10 10:00:00'
FROM att_monthly_summary summary
WHERE summary.summary_month = '2026-06'
  AND summary.status = 'LOCKED'
  AND summary.locked_by_salary_batch_id = 480620800000000001
ON DUPLICATE KEY UPDATE
    salary_batch_id = VALUES(salary_batch_id),
    operation_type = 'LOCK',
    processed_time = VALUES(processed_time);
