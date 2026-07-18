-- Flowora HR / PersonC full web-flow test fixture
--
-- Purpose
--   1. Provide only PersonC-owned prerequisite data for the UI test flow.
--   2. Keep 2026-06 as the read-only historical/reporting month.
--   3. Keep 2026-07 empty of requests, approvals, monthly summaries, payroll batches,
--      payslips and export tasks so those states must be created through the web UI.
--
-- Preconditions
--   - Run after Initialize-CleanDevDatabase.ps1 and the AB employee/account migrations.
--   - Required existing employees: 202604001 (manager), 202604002/202604003 (employees),
--     202605001 (HR), 202606001 (finance).
--
-- Safety
--   - This fixture does not INSERT/UPDATE/DELETE any AB-owned department, employee,
--     account, role, permission, process, request, payroll-batch or payslip record.
--   - Every fixture record uses a PCTEST name/code or an ID in the 498... range.
--   - Every INSERT is guarded, making the script safe to run repeatedly.

START TRANSACTION;

-- Existing employee_salary_info rows reference this account ID.  It must exist before
-- the finance user can calculate a payroll batch through the UI.
INSERT INTO sal_salary_account (
    id, account_name, description, currency, pay_cycle, settlement_day,
    scope_type, scope_values, effective_date, status, is_deleted, creator_id, updater_id
)
SELECT
    380000000000000001, 'PCTEST-标准薪资账套', 'PersonC 网页全流程测试账套', 'CNY', 'MONTHLY', 10,
    'EMPLOYEE', JSON_ARRAY(499000000000000110, 499000000000000111, 499000000000000105),
    '2026-01-01', 'ENABLED', 0, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM sal_salary_account WHERE id = 380000000000000001
);

-- Formula items use only the FormulaEngine whitelist.  TAX and NET are mandatory and
-- must each occur exactly once in an enabled account.
INSERT INTO sal_salary_item (
    id, account_id, item_code, item_name, item_type, formula_expression,
    default_amount, is_editable, sort_order, status, is_deleted
)
SELECT v.id, v.account_id, v.item_code, v.item_name, v.item_type, v.formula_expression,
       v.default_amount, v.is_editable, v.sort_order, 'ENABLED', 0
FROM (
    SELECT 498000000000000101 AS id, 380000000000000001 AS account_id,
           'BASE_SALARY' AS item_code, '基本工资' AS item_name, 'EARNING' AS item_type,
           'BASE_SALARY' AS formula_expression, CAST(NULL AS DECIMAL(12,2)) AS default_amount,
           0 AS is_editable, 10 AS sort_order
    UNION ALL SELECT 498000000000000102, 380000000000000001, 'PERFORMANCE_BONUS', '绩效奖金', 'EARNING',
           'PERFORMANCE_BONUS', NULL, 0, 20
    UNION ALL SELECT 498000000000000103, 380000000000000001, 'PCTEST_MEAL_ALLOWANCE', '测试餐补', 'EARNING',
           NULL, 300.00, 1, 30
    UNION ALL SELECT 498000000000000104, 380000000000000001, 'SOCIAL_SECURITY', '社保扣款', 'DEDUCTION',
           'SOCIAL_SECURITY', NULL, 0, 40
    UNION ALL SELECT 498000000000000105, 380000000000000001, 'HOUSING_FUND', '公积金扣款', 'DEDUCTION',
           'HOUSING_FUND', NULL, 0, 50
    UNION ALL SELECT 498000000000000106, 380000000000000001, 'PERSONAL_TAX', '个人所得税', 'TAX',
           NULL, NULL, 0, 60
    UNION ALL SELECT 498000000000000107, 380000000000000001, 'NET_SALARY', '实发工资', 'NET',
           NULL, NULL, 0, 70
) v
WHERE NOT EXISTS (
    SELECT 1 FROM sal_salary_item i
    WHERE i.account_id = v.account_id AND i.item_code = v.item_code AND i.is_deleted = 0
);

-- Dedicated attendance groups.  They deliberately do not alter the two short-lived
-- manual groups already present in the database.
INSERT INTO att_attendance_group (
    id, group_name, work_type, work_start_time, work_end_time, checkin_start_time,
    checkout_end_time, flexible_minutes, late_threshold_minutes, early_leave_threshold_minutes,
    need_gps, status, is_deleted, creator_id, updater_id
)
SELECT 498000000000000201, 'PCTEST-研发标准班', 'FIXED', '09:00:00', '18:00:00', '08:30:00',
       '19:00:00', NULL, 10, 10, 0, 'ENABLED', 0, 499000000000000104, 499000000000000104
WHERE NOT EXISTS (SELECT 1 FROM att_attendance_group WHERE id = 498000000000000201)
UNION ALL
SELECT 498000000000000202, 'PCTEST-财务弹性班', 'FLEXIBLE', '09:00:00', '18:00:00', '08:00:00',
       '20:00:00', 60, 0, 0, 0, 'ENABLED', 0, 499000000000000104, 499000000000000104
WHERE NOT EXISTS (SELECT 1 FROM att_attendance_group WHERE id = 498000000000000202);

INSERT INTO att_group_scope (
    id, group_id, scope_type, scope_id, effective_start_date, effective_end_date,
    is_deleted, creator_id, updater_id
)
SELECT v.id, v.group_id, 'EMPLOYEE', v.employee_id, '2026-01-01', NULL, 0,
       499000000000000104, 499000000000000104
FROM (
    SELECT 498000000000000211 AS id, 498000000000000201 AS group_id, 499000000000000110 AS employee_id
    UNION ALL SELECT 498000000000000212, 498000000000000201, 499000000000000111
    UNION ALL SELECT 498000000000000213, 498000000000000202, 499000000000000105
) v
WHERE NOT EXISTS (SELECT 1 FROM att_group_scope s WHERE s.id = v.id);

-- Explicit calendar exceptions; all other dates retain the server's normal weekday rule.
INSERT INTO att_work_calendar (
    id, calendar_date, day_type, holiday_name, remark, creator_id, updater_id
)
SELECT v.id, v.calendar_date, v.day_type, v.holiday_name, v.remark,
       499000000000000104, 499000000000000104
FROM (
    SELECT 498000000000000221 AS id, DATE('2026-06-19') AS calendar_date,
           'HOLIDAY' AS day_type, 'PCTEST-历史节假日' AS holiday_name, '报表与日历展示数据' AS remark
    UNION ALL SELECT 498000000000000222, DATE('2026-06-27'), 'WORKDAY', NULL, 'PCTEST 调班工作日'
    UNION ALL SELECT 498000000000000223, DATE('2026-07-18'), 'WORKDAY', NULL, 'PCTEST 当前操作月工作日'
) v
WHERE NOT EXISTS (SELECT 1 FROM att_work_calendar c WHERE c.calendar_date = v.calendar_date);

-- Historical June shifts for list, filter and edit-page display.  July shifts are
-- intentionally left to the HR user to create through /attendance/shifts.
INSERT INTO att_employee_shift_calendar (
    id, employee_id, shift_date, attendance_group_id, shift_type, on_duty_time,
    off_duty_time, status, remark, creator_id, updater_id
)
SELECT v.id, v.employee_id, v.shift_date, 498000000000000201, 'FIXED', '09:00:00', '18:00:00',
       'SCHEDULED', v.remark, 499000000000000104, 499000000000000104
FROM (
    SELECT 498000000000000231 AS id, 499000000000000110 AS employee_id, DATE('2026-06-01') AS shift_date, 'PCTEST 正常出勤' AS remark
    UNION ALL SELECT 498000000000000232, 499000000000000110, DATE('2026-06-02'), 'PCTEST 迟到日'
    UNION ALL SELECT 498000000000000233, 499000000000000110, DATE('2026-06-03'), 'PCTEST 补卡日'
    UNION ALL SELECT 498000000000000234, 499000000000000111, DATE('2026-06-01'), 'PCTEST 正常出勤'
    UNION ALL SELECT 498000000000000235, 499000000000000111, DATE('2026-06-02'), 'PCTEST 早退日'
    UNION ALL SELECT 498000000000000236, 499000000000000111, DATE('2026-06-03'), 'PCTEST 缺下班卡日'
) v
WHERE NOT EXISTS (
    SELECT 1 FROM att_employee_shift_calendar s
    WHERE s.employee_id = v.employee_id AND s.shift_date = v.shift_date
);

-- Historical raw records: normal, late, repaired, early-leave and missing checkout.
INSERT INTO att_record (
    id, employee_id, work_date, check_type, check_time, longitude, latitude,
    device_id, status, abnormal_reason, is_deleted
)
SELECT v.id, v.employee_id, v.work_date, v.check_type, v.check_time, 121.473700, 31.230400,
       'PCTEST-DEVICE', v.status, v.abnormal_reason, 0
FROM (
    SELECT 498000000000000241 AS id, 499000000000000110 AS employee_id, DATE('2026-06-01') AS work_date, 'ON_DUTY' AS check_type, TIMESTAMP('2026-06-01 08:55:00') AS check_time, 'NORMAL' AS status, NULL AS abnormal_reason
    UNION ALL SELECT 498000000000000242, 499000000000000110, DATE('2026-06-01'), 'OFF_DUTY', TIMESTAMP('2026-06-01 18:05:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000243, 499000000000000110, DATE('2026-06-02'), 'ON_DUTY', TIMESTAMP('2026-06-02 09:25:00'), 'ABNORMAL', 'LATE'
    UNION ALL SELECT 498000000000000244, 499000000000000110, DATE('2026-06-02'), 'OFF_DUTY', TIMESTAMP('2026-06-02 18:06:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000245, 499000000000000110, DATE('2026-06-03'), 'ON_DUTY', TIMESTAMP('2026-06-03 09:03:00'), 'REPAIRED', NULL
    UNION ALL SELECT 498000000000000246, 499000000000000110, DATE('2026-06-03'), 'OFF_DUTY', TIMESTAMP('2026-06-03 18:02:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000247, 499000000000000111, DATE('2026-06-01'), 'ON_DUTY', TIMESTAMP('2026-06-01 08:58:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000248, 499000000000000111, DATE('2026-06-01'), 'OFF_DUTY', TIMESTAMP('2026-06-01 18:04:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000249, 499000000000000111, DATE('2026-06-02'), 'ON_DUTY', TIMESTAMP('2026-06-02 08:57:00'), 'NORMAL', NULL
    UNION ALL SELECT 498000000000000250, 499000000000000111, DATE('2026-06-02'), 'OFF_DUTY', TIMESTAMP('2026-06-02 17:30:00'), 'ABNORMAL', 'EARLY_LEAVE'
    UNION ALL SELECT 498000000000000251, 499000000000000111, DATE('2026-06-03'), 'ON_DUTY', TIMESTAMP('2026-06-03 09:00:00'), 'NORMAL', NULL
) v
WHERE NOT EXISTS (
    SELECT 1 FROM att_record r
    WHERE r.employee_id = v.employee_id AND r.work_date = v.work_date
      AND r.check_type = v.check_type AND r.is_deleted = 0
);

INSERT INTO att_daily_summary (
    id, employee_id, work_date, on_duty_time, off_duty_time, late_minutes,
    early_leave_minutes, absence_hours, leave_hours, overtime_hours, attendance_result, calc_time
)
SELECT v.id, v.employee_id, v.work_date, v.on_duty_time, v.off_duty_time, v.late_minutes,
       v.early_leave_minutes, 0, 0, v.overtime_hours, v.attendance_result, '2026-06-30 20:00:00'
FROM (
    SELECT 498000000000000261 AS id, 499000000000000110 AS employee_id, DATE('2026-06-01') AS work_date, TIMESTAMP('2026-06-01 08:55:00') AS on_duty_time, TIMESTAMP('2026-06-01 18:05:00') AS off_duty_time, 0 AS late_minutes, 0 AS early_leave_minutes, 0 AS overtime_hours, 'NORMAL' AS attendance_result
    UNION ALL SELECT 498000000000000262, 499000000000000110, DATE('2026-06-02'), TIMESTAMP('2026-06-02 09:25:00'), TIMESTAMP('2026-06-02 18:06:00'), 25, 0, 0, 'LATE'
    UNION ALL SELECT 498000000000000263, 499000000000000110, DATE('2026-06-03'), TIMESTAMP('2026-06-03 09:03:00'), TIMESTAMP('2026-06-03 18:02:00'), 0, 0, 2, 'NORMAL'
    UNION ALL SELECT 498000000000000264, 499000000000000111, DATE('2026-06-01'), TIMESTAMP('2026-06-01 08:58:00'), TIMESTAMP('2026-06-01 18:04:00'), 0, 0, 0, 'NORMAL'
    UNION ALL SELECT 498000000000000265, 499000000000000111, DATE('2026-06-02'), TIMESTAMP('2026-06-02 08:57:00'), TIMESTAMP('2026-06-02 17:30:00'), 0, 30, 0, 'EARLY_LEAVE'
    UNION ALL SELECT 498000000000000266, 499000000000000111, DATE('2026-06-03'), TIMESTAMP('2026-06-03 09:00:00'), NULL, 0, 0, 4, 'ABSENT'
) v
WHERE NOT EXISTS (
    SELECT 1 FROM att_daily_summary s WHERE s.employee_id = v.employee_id AND s.work_date = v.work_date
);

INSERT INTO att_leave_balance (
    id, employee_id, leave_type, year, total_hours, used_hours, frozen_hours,
    remaining_hours, version
)
SELECT v.id, v.employee_id, 'ANNUAL', 2026, v.total_hours, v.used_hours, 0,
       v.total_hours - v.used_hours, 0
FROM (
    SELECT 498000000000000271 AS id, 499000000000000110 AS employee_id, 80.00 AS total_hours, 8.00 AS used_hours
    UNION ALL SELECT 498000000000000272, 499000000000000111, 24.00, 0.00
) v
WHERE NOT EXISTS (
    SELECT 1 FROM att_leave_balance b
    WHERE b.employee_id = v.employee_id AND b.leave_type = 'ANNUAL' AND b.year = 2026
);

-- June is historical, so all active employees have confirmed monthly summaries.  This
-- lets HR/department reports aggregate a complete authorized scope without prebuilding
-- any payroll result.  July remains entirely UI-driven.
INSERT INTO att_monthly_summary (
    id, employee_id, summary_month, work_days, actual_work_days, late_count, late_minutes,
    early_leave_count, early_leave_minutes, absence_days, leave_days, paid_leave_days,
    unpaid_leave_days, overtime_hours, comp_time_hours, payable_overtime_hours, status,
    reviewer_id, review_time
)
SELECT
    498000000000001000 + MOD(e.id, 1000), e.id, '2026-06', 22.00,
    CASE WHEN e.id = 499000000000000111 THEN 20.50 ELSE 21.50 END,
    CASE WHEN e.id = 499000000000000110 THEN 1 ELSE 0 END,
    CASE WHEN e.id = 499000000000000110 THEN 25 ELSE 0 END,
    CASE WHEN e.id = 499000000000000111 THEN 1 ELSE 0 END,
    CASE WHEN e.id = 499000000000000111 THEN 30 ELSE 0 END,
    CASE WHEN e.id = 499000000000000111 THEN 0.50 ELSE 0 END,
    CASE WHEN e.id = 499000000000000110 THEN 0.50 ELSE 0 END,
    CASE WHEN e.id = 499000000000000110 THEN 0.50 ELSE 0 END,
    0,
    CASE WHEN e.id = 499000000000000110 THEN 2.00 ELSE 0 END,
    0,
    CASE WHEN e.id = 499000000000000110 THEN 2.00 ELSE 0 END,
    'CONFIRMED', 499000000000000104, '2026-06-30 20:00:00'
FROM employee e
WHERE e.is_deleted = 0 AND e.status = 2
  AND NOT EXISTS (
      SELECT 1 FROM att_monthly_summary m WHERE m.employee_id = e.id AND m.summary_month = '2026-06'
  );

-- Stored history drives decision-dashboard trends.  The live June department dashboard
-- still uses the confirmed monthly summaries above.
INSERT INTO rpt_dept_monthly_summary (
    id, department_id, summary_month, employee_count, new_employee_count, leave_employee_count,
    attendance_rate, late_count, leave_request_employee_count, early_leave_count, absence_days,
    overtime_hours, salary_cost, avg_salary, quality_status, quality_checked_time
)
SELECT
    498000000000002000 + MOD(w.department_id, 1000), w.department_id, '2026-06', COUNT(*), 0, 0,
    ROUND(SUM(m.actual_work_days) / NULLIF(SUM(m.work_days), 0), 4),
    SUM(CASE WHEN m.late_count > 0 THEN 1 ELSE 0 END),
    SUM(CASE WHEN m.leave_days > 0 THEN 1 ELSE 0 END),
    SUM(CASE WHEN m.early_leave_count > 0 THEN 1 ELSE 0 END),
    SUM(m.absence_days), SUM(m.overtime_hours), NULL, NULL, 'VALID', '2026-06-30 20:00:00'
FROM employee_work_info w
JOIN employee e ON e.id = w.employee_id AND e.is_deleted = 0 AND e.status = 2
JOIN att_monthly_summary m ON m.employee_id = e.id AND m.summary_month = '2026-06'
WHERE w.is_deleted = 0 AND w.effective_start_date <= '2026-06-30'
  AND (w.effective_end_date IS NULL OR w.effective_end_date >= '2026-06-01')
  AND NOT EXISTS (
      SELECT 1 FROM rpt_dept_monthly_summary r
      WHERE r.department_id = w.department_id AND r.summary_month = '2026-06'
  )
GROUP BY w.department_id;

INSERT INTO rpt_metric_snapshot (
    id, metric_code, metric_name, metric_value, dimension_type, dimension_id,
    snapshot_date, quality_status, quality_checked_time
)
SELECT v.id, v.metric_code, v.metric_name, v.metric_value, 'GLOBAL', NULL,
       '2026-06-30', 'VALID', '2026-06-30 20:00:00'
FROM (
    SELECT 498000000000003001 AS id, 'ACTIVE_EMPLOYEE_COUNT' AS metric_code, '在职人数' AS metric_name, 35.0000 AS metric_value
    UNION ALL SELECT 498000000000003002, 'PROBATION_COUNT', '试用期员工', 3.0000
    UNION ALL SELECT 498000000000003003, 'NEW_EMPLOYEE_COUNT', '本月入职', 2.0000
    UNION ALL SELECT 498000000000003004, 'LEAVE_EMPLOYEE_COUNT', '本月离职', 0.0000
    UNION ALL SELECT 498000000000003005, 'PENDING_APPROVAL_COUNT', '待审批事项', 0.0000
    UNION ALL SELECT 498000000000003006, 'ATTENDANCE_ANOMALY_COUNT', '考勤异常人数', 2.0000
) v
WHERE NOT EXISTS (
    SELECT 1 FROM rpt_metric_snapshot s
    WHERE s.metric_code = v.metric_code AND s.dimension_type = 'GLOBAL'
      AND s.dimension_id IS NULL AND s.snapshot_date = '2026-06-30'
);

INSERT INTO rpt_data_quality_issue (
    id, summary_month, data_domain, source_type, source_id, department_id, rule_code,
    severity, message, status, ignore_reason, detected_time, is_deleted, creator_id, updater_id
)
SELECT v.id, '2026-06', v.data_domain, v.source_type, v.source_id, v.department_id, v.rule_code,
       v.severity, v.message, v.status, v.ignore_reason, '2026-06-30 20:00:00', 0,
       499000000000000104, 499000000000000104
FROM (
    SELECT 498000000000004001 AS id, 'ATTENDANCE' AS data_domain, 'ATT_MONTHLY_SUMMARY' AS source_type,
           498000000000001110 AS source_id, 310000000000000004 AS department_id,
           'PCTEST_ATTENDANCE_ANOMALY' AS rule_code, 'WARN' AS severity,
           'PCTEST：员工存在迟到或早退记录，请核验考勤口径。' AS message,
           'OPEN' AS status, NULL AS ignore_reason
    UNION ALL SELECT 498000000000004002, 'SALARY', 'SALARY_PROFILE', 499000000000000111,
           310000000000000004, 'PCTEST_SALARY_PROFILE_REVIEW', 'ERROR',
           'PCTEST：薪资档案需在算薪前复核。', 'OPEN', NULL
    UNION ALL SELECT 498000000000004003, 'EMPLOYEE', 'EMPLOYEE', 499000000000000110,
           310000000000000004, 'PCTEST_CONTACT_REVIEW', 'WARN',
           'PCTEST：员工紧急联系人信息已人工接受风险。', 'IGNORED', 'PCTEST 历史数据展示'
) v
WHERE NOT EXISTS (
    SELECT 1 FROM rpt_data_quality_issue q
    WHERE q.summary_month = '2026-06' AND q.source_type = v.source_type
      AND q.source_identity = IFNULL(v.source_id, -1) AND q.rule_code = v.rule_code
      AND q.is_deleted = 0
);

COMMIT;

-- Post-run smoke checks.  These are read-only and should return non-zero counts.
SELECT 'PCTEST attendance groups' AS check_name, COUNT(*) AS count_value
FROM att_attendance_group WHERE group_name LIKE 'PCTEST-%' AND is_deleted = 0
UNION ALL
SELECT 'June confirmed summaries', COUNT(*)
FROM att_monthly_summary WHERE summary_month = '2026-06' AND status = 'CONFIRMED'
UNION ALL
SELECT 'Salary account', COUNT(*)
FROM sal_salary_account WHERE id = 380000000000000001 AND is_deleted = 0
UNION ALL
SELECT 'Enabled salary items', COUNT(*)
FROM sal_salary_item WHERE account_id = 380000000000000001 AND status = 'ENABLED' AND is_deleted = 0
UNION ALL
SELECT 'PCTEST quality issues', COUNT(*)
FROM rpt_data_quality_issue WHERE rule_code LIKE 'PCTEST_%' AND is_deleted = 0;
