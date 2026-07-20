-- PersonC report demonstration data derived from the completed 2026-06 attendance and payroll month.
-- Employee work information is read only to freeze the historical department dimension.
-- Export tasks are deliberately not seeded as SUCCESS because a successful task must own a real file.

SET NAMES utf8mb4;

CREATE TEMPORARY TABLE pc_report_june_employee (
    employee_id BIGINT NOT NULL PRIMARY KEY
) ENGINE=MEMORY;

INSERT INTO pc_report_june_employee (employee_id) VALUES
    (499000000000000101), (499000000000000102), (499000000000000103),
    (499000000000000104), (499000000000000105), (499000000000000106),
    (499000000000000107), (499000000000000108), (499000000000000109),
    (499000000000000110), (499000000000000111), (499000000000000112),
    (499000000000000113), (499000000000000114), (499000000000000115),
    (499000000000000116), (499000000000000117), (499000000000000118),
    (499000000000000119), (499000000000000120), (499000000000000121),
    (499000000000000122), (499000000000000123), (499000000000000124),
    (499000000000000125), (499000000000000126), (499000000000000127),
    (499000000000000128), (499000000000000129), (499000000000000130),
    (499000000000000131), (499000000000000132), (499000000000000133),
    (499000000000000134), (499000000000000135);

CREATE TEMPORARY TABLE pc_report_june_dimension AS
SELECT seed.employee_id, work.department_id
FROM pc_report_june_employee seed
JOIN employee_work_info work
  ON work.employee_id = seed.employee_id
 AND work.is_deleted = 0
 AND work.effective_start_date <= '2026-06-30'
 AND (work.effective_end_date IS NULL OR work.effective_end_date >= '2026-06-30');

-- June is the trusted closed month and is fully derived from PersonC source tables.
INSERT INTO rpt_dept_monthly_summary (
    id, department_id, summary_month, employee_count, new_employee_count,
    leave_employee_count, attendance_rate, late_count,
    leave_request_employee_count, early_leave_count, absence_days,
    overtime_hours, salary_cost, avg_salary, quality_status, quality_checked_time
)
SELECT 480621000000000000 + MOD(dimension.department_id, 1000), dimension.department_id,
       '2026-06', COUNT(DISTINCT dimension.employee_id),
       SUM(CASE WHEN employee.hire_date BETWEEN '2026-06-01' AND '2026-06-30' THEN 1 ELSE 0 END),
       0,
       ROUND(SUM(monthly.actual_work_days) / NULLIF(SUM(monthly.work_days), 0), 4),
       SUM(CASE WHEN monthly.late_count > 0 THEN 1 ELSE 0 END),
       SUM(CASE WHEN monthly.leave_days > 0 THEN 1 ELSE 0 END),
       SUM(CASE WHEN monthly.early_leave_count > 0 THEN 1 ELSE 0 END),
       SUM(monthly.absence_days), SUM(monthly.overtime_hours),
       SUM(payslip.gross_salary), ROUND(AVG(payslip.gross_salary), 2),
       'VALID', '2026-07-10 10:30:00'
FROM pc_report_june_dimension dimension
JOIN employee ON employee.id = dimension.employee_id AND employee.is_deleted = 0
JOIN att_monthly_summary monthly
  ON monthly.employee_id = dimension.employee_id
 AND monthly.summary_month = '2026-06'
 AND monthly.status IN ('CONFIRMED', 'LOCKED')
JOIN sal_payslip payslip
  ON payslip.employee_id = dimension.employee_id
 AND payslip.salary_month = '2026-06'
 AND payslip.is_deleted = 0
JOIN sal_salary_batch batch
  ON batch.id = payslip.batch_id
 AND batch.status IN ('PAID', 'LOCKED')
 AND batch.is_deleted = 0
GROUP BY dimension.department_id
ON DUPLICATE KEY UPDATE
    employee_count = VALUES(employee_count), new_employee_count = VALUES(new_employee_count),
    leave_employee_count = VALUES(leave_employee_count), attendance_rate = VALUES(attendance_rate),
    late_count = VALUES(late_count),
    leave_request_employee_count = VALUES(leave_request_employee_count),
    early_leave_count = VALUES(early_leave_count), absence_days = VALUES(absence_days),
    overtime_hours = VALUES(overtime_hours), salary_cost = VALUES(salary_cost),
    avg_salary = VALUES(avg_salary), quality_status = 'VALID',
    quality_checked_time = VALUES(quality_checked_time);

-- April and May are explicit historical trend snapshots. They are not used as live detail sources.
INSERT INTO rpt_dept_monthly_summary (
    id, department_id, summary_month, employee_count, new_employee_count,
    leave_employee_count, attendance_rate, late_count,
    leave_request_employee_count, early_leave_count, absence_days,
    overtime_hours, salary_cost, avg_salary, quality_status, quality_checked_time
)
SELECT 480621010000000000 + MOD(department_id, 1000), department_id, '2026-05',
       employee_count, 0, 0,
       GREATEST(COALESCE(attendance_rate, 0.0000) - 0.0100, 0.0000),
       late_count + CASE WHEN MOD(department_id, 3) = 0 THEN 1 ELSE 0 END,
       leave_request_employee_count, early_leave_count,
       absence_days, GREATEST(overtime_hours - 1.00, 0.00),
       ROUND(salary_cost * 0.9850, 2), ROUND(avg_salary * 0.9850, 2),
       'VALID', '2026-06-01 02:00:00'
FROM rpt_dept_monthly_summary
WHERE summary_month = '2026-06' AND quality_status = 'VALID'
ON DUPLICATE KEY UPDATE
    employee_count = VALUES(employee_count), attendance_rate = VALUES(attendance_rate),
    late_count = VALUES(late_count), leave_request_employee_count = VALUES(leave_request_employee_count),
    early_leave_count = VALUES(early_leave_count), absence_days = VALUES(absence_days),
    overtime_hours = VALUES(overtime_hours), salary_cost = VALUES(salary_cost),
    avg_salary = VALUES(avg_salary), quality_status = 'VALID',
    quality_checked_time = VALUES(quality_checked_time);

INSERT INTO rpt_dept_monthly_summary (
    id, department_id, summary_month, employee_count, new_employee_count,
    leave_employee_count, attendance_rate, late_count,
    leave_request_employee_count, early_leave_count, absence_days,
    overtime_hours, salary_cost, avg_salary, quality_status, quality_checked_time
)
SELECT 480621020000000000 + MOD(department_id, 1000), department_id, '2026-04',
       employee_count, 0, 0,
       GREATEST(COALESCE(attendance_rate, 0.0000) - 0.0200, 0.0000),
       late_count + CASE WHEN MOD(department_id, 2) = 0 THEN 1 ELSE 0 END,
       leave_request_employee_count, early_leave_count,
       absence_days + CASE WHEN MOD(department_id, 5) = 0 THEN 0.50 ELSE 0.00 END,
       GREATEST(overtime_hours - 2.00, 0.00),
       ROUND(salary_cost * 0.9700, 2), ROUND(avg_salary * 0.9700, 2),
       'VALID', '2026-05-01 02:00:00'
FROM rpt_dept_monthly_summary
WHERE summary_month = '2026-06' AND quality_status = 'VALID'
ON DUPLICATE KEY UPDATE
    employee_count = VALUES(employee_count), attendance_rate = VALUES(attendance_rate),
    late_count = VALUES(late_count), leave_request_employee_count = VALUES(leave_request_employee_count),
    early_leave_count = VALUES(early_leave_count), absence_days = VALUES(absence_days),
    overtime_hours = VALUES(overtime_hours), salary_cost = VALUES(salary_cost),
    avg_salary = VALUES(avg_salary), quality_status = 'VALID',
    quality_checked_time = VALUES(quality_checked_time);

-- Global snapshots provide non-single-point history for the report landing page.
INSERT INTO rpt_metric_snapshot (
    id, metric_code, metric_name, metric_value, dimension_type, dimension_id,
    snapshot_date, quality_status, quality_checked_time
)
SELECT 480621100000000001, 'ACTIVE_EMPLOYEE_COUNT', '在职员工数',
       SUM(employee_count), 'GLOBAL', NULL, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary WHERE summary_month = '2026-06'
UNION ALL
SELECT 480621100000000002, 'ATTENDANCE_RATE', '整体出勤率',
       ROUND(SUM(attendance_rate * employee_count) / NULLIF(SUM(employee_count), 0), 4),
       'GLOBAL', NULL, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary WHERE summary_month = '2026-06'
UNION ALL
SELECT 480621100000000003, 'SALARY_COST', '薪资成本',
       SUM(salary_cost), 'GLOBAL', NULL, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary WHERE summary_month = '2026-06'
UNION ALL
SELECT 480621100000000004, 'ABSENCE_DAYS', '旷工天数',
       SUM(absence_days), 'GLOBAL', NULL, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary WHERE summary_month = '2026-06'
UNION ALL
SELECT 480621100000000005, 'OVERTIME_HOURS', '加班小时',
       SUM(overtime_hours), 'GLOBAL', NULL, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary WHERE summary_month = '2026-06';

INSERT INTO rpt_metric_snapshot (
    id, metric_code, metric_name, metric_value, dimension_type, dimension_id,
    snapshot_date, quality_status, quality_checked_time
)
SELECT 480621110000000000 + MOD(department_id, 1000),
       'DEPARTMENT_ATTENDANCE_RATE', '部门出勤率', attendance_rate,
       'DEPARTMENT', department_id, '2026-06-30', 'VALID', '2026-07-10 10:30:00'
FROM rpt_dept_monthly_summary
WHERE summary_month = '2026-06' AND quality_status = 'VALID';

-- Resolve the obsolete salary-profile seed error now that the June payroll range is complete.
UPDATE rpt_data_quality_issue
SET status = 'RESOLVED', resolved_time = '2026-07-10 10:30:00', resolver_id = 0,
    ignore_reason = NULL, updater_id = 0
WHERE summary_month = '2026-06'
  AND rule_code = 'PCTEST_SALARY_PROFILE_REVIEW'
  AND is_deleted = 0;

INSERT INTO rpt_data_quality_issue (
    id, summary_month, data_domain, source_type, source_id, department_id,
    rule_code, severity, message, status, ignore_reason,
    detected_time, resolved_time, resolver_id, is_deleted, creator_id, updater_id
) VALUES
    (480621200000000001, '2026-06', 'ATTENDANCE', 'ATT_MONTHLY_SUMMARY',
     480620700000000101, 310000000000000004, 'LATE_RECORD_REVIEW', 'WARN',
     '六月存在迟到记录，建议结合考勤组阈值复核。', 'OPEN', NULL,
     '2026-06-30 23:50:00', NULL, NULL, 0, 0, 0),
    (480621200000000002, '2026-06', 'SALARY', 'SALARY_BATCH',
     480620800000000001, NULL, 'PAYROLL_SCOPE_COMPLETED', 'ERROR',
     '六月薪资范围曾不完整，现已补齐全部历史在职员工。', 'RESOLVED', NULL,
     '2026-06-30 23:55:00', '2026-07-10 10:30:00', 0, 0, 0, 0),
    (480621200000000003, '2026-05', 'REPORT', 'DEPT_MONTHLY_SUMMARY',
     NULL, NULL, 'HISTORICAL_TREND_VARIANCE', 'WARN',
     '五月历史趋势存在可解释波动，教学演示中保留该样本。', 'IGNORED',
     '教学数据已标明为历史趋势快照，不影响六月实时口径。',
     '2026-06-01 02:10:00', NULL, 0, 0, 0, 0),
    (480621200000000004, '2026-04', 'ATTENDANCE', 'DEPT_MONTHLY_SUMMARY',
     NULL, NULL, 'HISTORICAL_ATTENDANCE_RECONCILED', 'WARN',
     '四月部门考勤汇总曾存在差异，已完成对账。', 'RESOLVED', NULL,
     '2026-05-01 02:10:00', '2026-05-02 10:00:00', 0, 0, 0, 0)
ON DUPLICATE KEY UPDATE
    data_domain = VALUES(data_domain), department_id = VALUES(department_id),
    severity = VALUES(severity), message = VALUES(message), status = VALUES(status),
    ignore_reason = VALUES(ignore_reason), detected_time = VALUES(detected_time),
    resolved_time = VALUES(resolved_time), resolver_id = VALUES(resolver_id),
    is_deleted = 0, updater_id = 0;

DROP TEMPORARY TABLE pc_report_june_dimension;
DROP TEMPORARY TABLE pc_report_june_employee;
