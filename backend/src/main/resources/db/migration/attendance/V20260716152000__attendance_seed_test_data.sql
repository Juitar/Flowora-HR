INSERT INTO att_attendance_group (
    id, group_name, work_type, work_start_time, work_end_time, checkin_start_time,
    checkout_end_time, late_threshold_minutes, early_leave_threshold_minutes, need_gps, status, is_deleted
) VALUES (
    380000000000100001, 'Flowora 测试标准考勤组', 'FIXED', '09:00:00', '18:00:00', '08:30:00',
    '19:00:00', 15, 15, 0, 'ENABLED', 0
);

INSERT INTO att_group_scope (id, group_id, scope_type, scope_id, effective_start_date, is_deleted)
SELECT 380000000000101000 + MOD(work.department_id, 1000), 380000000000100001,
       'DEPARTMENT', work.department_id, '2025-01-01', 0
FROM employee_work_info work
WHERE work.is_deleted = 0 AND work.effective_end_date IS NULL
GROUP BY work.department_id;

INSERT INTO att_group_member (id, group_id, employee_id, effective_start_date, is_deleted)
SELECT 380000000000102000 + MOD(employee.id, 1000), 380000000000100001, employee.id, '2025-01-01', 0
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_work_calendar (id, calendar_date, day_type, remark)
WITH RECURSIVE dates AS (
    SELECT DATE('2026-07-01') AS calendar_date
    UNION ALL
    SELECT DATE_ADD(calendar_date, INTERVAL 1 DAY) FROM dates WHERE calendar_date < '2026-07-31'
)
SELECT 380000000000103000 + DAY(calendar_date), calendar_date,
       CASE WHEN DAYOFWEEK(calendar_date) IN (1, 7) THEN 'REST_DAY' ELSE 'WORKDAY' END,
       'Flowora 测试日历'
FROM dates;

INSERT INTO att_employee_shift_calendar (
    id, employee_id, shift_date, attendance_group_id, shift_type, on_duty_time, off_duty_time, status, remark
)
SELECT 380000000000200000 + MOD(employee.id, 1000) * 100 + DAY(calendar.calendar_date),
       employee.id, calendar.calendar_date, 380000000000100001, 'FIXED', '09:00:00', '18:00:00',
       'SCHEDULED', 'Flowora 测试排班'
FROM employee employee
JOIN att_work_calendar calendar ON calendar.calendar_date BETWEEN '2026-07-01' AND '2026-07-31'
    AND calendar.day_type = 'WORKDAY'
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_record (
    id, employee_id, work_date, check_type, check_time, status, abnormal_reason, is_deleted
)
SELECT 380000000000300000 + MOD(employee.id, 1000) * 1000 + DAY(calendar.calendar_date) * 2,
       employee.id, calendar.calendar_date, 'ON_DUTY',
       TIMESTAMP(calendar.calendar_date, CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8
           THEN '09:20:00' ELSE '08:58:00' END),
       CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8 THEN 'ABNORMAL' ELSE 'NORMAL' END,
       CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8 THEN 'LATE' ELSE NULL END, 0
FROM employee employee
JOIN att_work_calendar calendar ON calendar.calendar_date BETWEEN '2026-07-01' AND '2026-07-31'
    AND calendar.day_type = 'WORKDAY'
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_record (
    id, employee_id, work_date, check_type, check_time, status, is_deleted
)
SELECT 380000000000300000 + MOD(employee.id, 1000) * 1000 + DAY(calendar.calendar_date) * 2 + 1,
       employee.id, calendar.calendar_date, 'OFF_DUTY', TIMESTAMP(calendar.calendar_date, '18:05:00'), 'NORMAL', 0
FROM employee employee
JOIN att_work_calendar calendar ON calendar.calendar_date BETWEEN '2026-07-01' AND '2026-07-31'
    AND calendar.day_type = 'WORKDAY'
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_daily_summary (
    id, employee_id, work_date, on_duty_time, off_duty_time, late_minutes, early_leave_minutes,
    absence_hours, leave_hours, overtime_hours, attendance_result, calc_time
)
SELECT 380000000000500000 + MOD(employee.id, 1000) * 100 + DAY(calendar.calendar_date),
       employee.id, calendar.calendar_date,
       TIMESTAMP(calendar.calendar_date, CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8
           THEN '09:20:00' ELSE '08:58:00' END),
       TIMESTAMP(calendar.calendar_date, '18:05:00'),
       CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8 THEN 20 ELSE 0 END,
       0, 0, 0, 0,
       CASE WHEN MOD(employee.id, 4) = 1 AND DAY(calendar.calendar_date) = 8 THEN 'LATE' ELSE 'NORMAL' END,
       '2026-07-16 09:00:00'
FROM employee employee
JOIN att_work_calendar calendar ON calendar.calendar_date BETWEEN '2026-07-01' AND '2026-07-31'
    AND calendar.day_type = 'WORKDAY'
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_leave_balance (id, employee_id, leave_type, year, total_hours, used_hours, frozen_hours, remaining_hours, version)
SELECT 380000000000600000 + MOD(employee.id, 1000), employee.id, 'ANNUAL', 2026, 80, 8, 0, 72, 0
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_leave_balance_detail (
    id, employee_id, leave_type, balance_year, source_type, source_id, grant_hours, used_hours,
    frozen_hours, remaining_hours, status
)
SELECT 380000000000610000 + MOD(employee.id, 1000), employee.id, 'ANNUAL', 2026, 'ANNUAL_INIT',
       380000000000610000 + MOD(employee.id, 1000), 80, 8, 0, 72, 'VALID'
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO att_leave_request (
    id, employee_id, leave_type, start_time, end_time, duration_hours, reason, request_id,
    business_code, approval_status, submit_time, approve_time, is_deleted
)
SELECT 380000000000620000 + MOD(employee.id, 1000), employee.id, 'ANNUAL',
       '2026-07-15 09:00:00', '2026-07-15 18:00:00', 8, 'Flowora 测试年假',
       CONCAT('seed-leave-202607-', employee.id), CONCAT('TEST-LEAVE-202607-', employee.id),
       'APPROVED', '2026-07-10 09:00:00', '2026-07-10 10:00:00', 0
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1 AND employee.user_id IS NOT NULL;

INSERT INTO att_overtime_request (
    id, employee_id, start_time, end_time, duration_hours, convert_type, reason, request_id,
    business_code, approval_status, submit_time, approve_time, is_deleted
)
SELECT 380000000000630000 + MOD(employee.id, 1000), employee.id,
       '2026-07-11 09:00:00', '2026-07-11 13:00:00', 4, 'PAY', 'Flowora 测试加班',
       CONCAT('seed-overtime-202607-', employee.id), CONCAT('TEST-OVERTIME-202607-', employee.id),
       'APPROVED', '2026-07-11 08:00:00', '2026-07-11 14:00:00', 0
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1 AND employee.user_id IS NOT NULL;

INSERT INTO att_monthly_summary (
    id, employee_id, summary_month, work_days, actual_work_days, late_count, late_minutes,
    early_leave_count, early_leave_minutes, absence_days, leave_days, paid_leave_days,
    unpaid_leave_days, overtime_hours, comp_time_hours, payable_overtime_hours, status,
    reviewer_id, review_time
)
SELECT 380000000000640000 + MOD(employee.id, 1000), employee.id, '2026-07', 23, 23,
       CASE WHEN MOD(employee.id, 4) = 1 THEN 1 ELSE 0 END,
       CASE WHEN MOD(employee.id, 4) = 1 THEN 20 ELSE 0 END,
       0, 0, 0,
       CASE WHEN employee.user_id IS NOT NULL THEN 1 ELSE 0 END,
       CASE WHEN employee.user_id IS NOT NULL THEN 1 ELSE 0 END,
       0, CASE WHEN employee.user_id IS NOT NULL THEN 4 ELSE 0 END,
       0, CASE WHEN employee.user_id IS NOT NULL THEN 4 ELSE 0 END,
       'CONFIRMED', 0, '2026-07-16 09:00:00'
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;
