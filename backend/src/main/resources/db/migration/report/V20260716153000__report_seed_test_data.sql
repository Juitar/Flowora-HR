INSERT INTO rpt_dept_monthly_summary (
    id, department_id, summary_month, employee_count, new_employee_count, leave_employee_count,
    attendance_rate, late_count, leave_request_employee_count, early_leave_count, absence_days,
    overtime_hours, salary_cost, avg_salary, quality_status, quality_checked_time
)
SELECT
    380000000000700000 + MOD(work.department_id, 1000), work.department_id, '2026-07',
    COUNT(DISTINCT employee.id), 0, 0,
    ROUND(COALESCE(SUM(monthly.actual_work_days) / NULLIF(SUM(monthly.work_days), 0), 0), 4),
    SUM(CASE WHEN monthly.late_count > 0 THEN 1 ELSE 0 END),
    SUM(CASE WHEN monthly.leave_days > 0 THEN 1 ELSE 0 END),
    SUM(CASE WHEN monthly.early_leave_count > 0 THEN 1 ELSE 0 END),
    COALESCE(SUM(monthly.absence_days), 0), COALESCE(SUM(monthly.overtime_hours), 0),
    SUM(payslip.gross_salary), ROUND(AVG(payslip.gross_salary), 2), 'VALID', '2026-07-16 09:00:00'
FROM employee_work_info work
JOIN employee employee ON employee.id = work.employee_id AND employee.is_deleted = 0 AND employee.status = 1
JOIN att_monthly_summary monthly ON monthly.employee_id = employee.id
    AND monthly.summary_month = '2026-07' AND monthly.status IN ('CONFIRMED', 'LOCKED')
LEFT JOIN sal_payslip payslip ON payslip.employee_id = employee.id AND payslip.salary_month = '2026-07'
    AND payslip.is_deleted = 0
WHERE work.is_deleted = 0 AND work.effective_end_date IS NULL
GROUP BY work.department_id;

INSERT INTO rpt_metric_snapshot (
    id, metric_code, metric_name, metric_value, dimension_type, dimension_id, snapshot_date,
    quality_status, quality_checked_time
)
SELECT 380000000000710001, 'ACTIVE_EMPLOYEE_COUNT', '在职员工数', COUNT(*), 'GLOBAL', NULL,
       '2026-07-16', 'VALID', '2026-07-16 09:00:00'
FROM employee WHERE is_deleted = 0 AND status = 1;

INSERT INTO rpt_metric_snapshot (
    id, metric_code, metric_name, metric_value, dimension_type, dimension_id, snapshot_date,
    quality_status, quality_checked_time
)
SELECT 380000000000711000 + MOD(work.department_id, 1000), 'DEPARTMENT_ATTENDANCE_RATE', '部门出勤率',
       ROUND(COALESCE(SUM(monthly.actual_work_days) / NULLIF(SUM(monthly.work_days), 0), 0), 4),
       'DEPARTMENT', work.department_id, '2026-07-16', 'VALID', '2026-07-16 09:00:00'
FROM employee_work_info work
JOIN employee employee ON employee.id = work.employee_id AND employee.is_deleted = 0 AND employee.status = 1
JOIN att_monthly_summary monthly ON monthly.employee_id = employee.id AND monthly.summary_month = '2026-07'
WHERE work.is_deleted = 0 AND work.effective_end_date IS NULL
GROUP BY work.department_id;
