-- PersonC closed-month demonstration data.
-- 2026-06 is the only completed attendance month seeded here. This migration deliberately
-- does not create or update any 2026-07 shift, punch, daily summary, or monthly summary.
-- Employee and department identifiers are read-only references to the frozen test-data contract.

SET NAMES utf8mb4;

CREATE TEMPORARY TABLE pc_attendance_demo_employee (
    scenario_no INT NOT NULL PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE,
    group_id BIGINT NOT NULL,
    scenario_code VARCHAR(30) NOT NULL
) ENGINE=MEMORY;

INSERT INTO pc_attendance_demo_employee VALUES
    (1, 499000000000000101, 480620000000000001, 'LATE'),
    (2, 499000000000000107, 480620000000000002, 'NORMAL'),
    (3, 499000000000000109, 480620000000000001, 'EARLY_LEAVE'),
    (4, 499000000000000110, 480620000000000001, 'ABSENCE'),
    (5, 499000000000000111, 480620000000000001, 'NORMAL'),
    (6, 499000000000000112, 480620000000000002, 'ANNUAL_LEAVE'),
    (7, 499000000000000113, 480620000000000002, 'UNPAID_LEAVE'),
    (8, 499000000000000119, 480620000000000002, 'COMP_TIME'),
    (9, 499000000000000122, 480620000000000003, 'GPS_PAY_OVERTIME'),
    (10, 499000000000000124, 480620000000000002, 'REPAIR'),
    (11, 499000000000000125, 480620000000000004, 'FIELD');

-- Historical groups end on 2026-06-30 and are disabled, so they cannot conflict with current-month operations.
INSERT INTO att_attendance_group (
    id, group_name, work_type, work_start_time, work_end_time, checkin_start_time,
    checkout_end_time, flexible_minutes, late_threshold_minutes,
    early_leave_threshold_minutes, need_gps, status, is_deleted, creator_id, updater_id
) VALUES
    (480620000000000001, '六月演示·标准固定班', 'FIXED', '09:00:00', '18:00:00',
     '08:30:00', '19:00:00', NULL, 15, 15, 0, 'DISABLED', 0, 0, 0),
    (480620000000000002, '六月演示·弹性工作制', 'FLEXIBLE', '09:00:00', '18:00:00',
     '08:00:00', '20:00:00', 60, 15, 15, 0, 'DISABLED', 0, 0, 0),
    (480620000000000003, '六月演示·GPS 固定班', 'FIXED', '09:00:00', '18:00:00',
     '08:30:00', '19:00:00', NULL, 15, 15, 1, 'DISABLED', 0, 0, 0),
    (480620000000000004, '六月演示·外勤组', 'FIELD', NULL, NULL,
     NULL, NULL, NULL, 0, 0, 0, 'DISABLED', 0, 0, 0)
ON DUPLICATE KEY UPDATE
    group_name = VALUES(group_name), work_type = VALUES(work_type),
    work_start_time = VALUES(work_start_time), work_end_time = VALUES(work_end_time),
    checkin_start_time = VALUES(checkin_start_time), checkout_end_time = VALUES(checkout_end_time),
    flexible_minutes = VALUES(flexible_minutes), late_threshold_minutes = VALUES(late_threshold_minutes),
    early_leave_threshold_minutes = VALUES(early_leave_threshold_minutes), need_gps = VALUES(need_gps),
    status = 'DISABLED', is_deleted = 0, updater_id = 0;

-- One department-range example and controlled employee-range examples.
INSERT INTO att_group_scope (
    id, group_id, scope_type, scope_id, effective_start_date, effective_end_date,
    is_deleted, creator_id, updater_id
) VALUES
    (480620000000000101, 480620000000000001, 'DEPARTMENT', 310000000000000004,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000102, 480620000000000002, 'EMPLOYEE', 499000000000000107,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000103, 480620000000000002, 'EMPLOYEE', 499000000000000112,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000104, 480620000000000002, 'EMPLOYEE', 499000000000000113,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000105, 480620000000000002, 'EMPLOYEE', 499000000000000119,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000106, 480620000000000002, 'EMPLOYEE', 499000000000000124,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000107, 480620000000000003, 'EMPLOYEE', 499000000000000122,
     '2026-06-01', '2026-06-30', 0, 0, 0),
    (480620000000000108, 480620000000000004, 'EMPLOYEE', 499000000000000125,
     '2026-06-01', '2026-06-30', 0, 0, 0)
ON DUPLICATE KEY UPDATE
    group_id = VALUES(group_id), scope_type = VALUES(scope_type), scope_id = VALUES(scope_id),
    effective_end_date = VALUES(effective_end_date), is_deleted = 0, updater_id = 0;

INSERT INTO att_group_member (
    id, group_id, employee_id, effective_start_date, effective_end_date, is_deleted
)
SELECT 480620000000000200 + scenario_no, group_id, employee_id,
       '2026-06-01', '2026-06-30', 0
FROM pc_attendance_demo_employee
ON DUPLICATE KEY UPDATE
    group_id = VALUES(group_id), effective_end_date = VALUES(effective_end_date), is_deleted = 0;

INSERT INTO att_group_point (
    id, group_id, point_name, longitude, latitude, radius_meters, status, is_deleted
) VALUES
    (480620000000000301, 480620000000000003, 'Flowora 教学园区东门',
     116.397128, 39.916527, 300, 'ENABLED', 0),
    (480620000000000302, 480620000000000003, 'Flowora 历史办公点',
     116.391200, 39.907500, 200, 'DISABLED', 0)
ON DUPLICATE KEY UPDATE
    point_name = VALUES(point_name), longitude = VALUES(longitude), latitude = VALUES(latitude),
    radius_meters = VALUES(radius_meters), status = VALUES(status), is_deleted = 0;

-- June calendar: Dragon Boat Festival is a holiday and the following Saturday is an adjusted workday.
INSERT INTO att_work_calendar (
    id, calendar_date, day_type, holiday_name, remark, creator_id, updater_id
)
WITH RECURSIVE june_dates AS (
    SELECT DATE('2026-06-01') AS calendar_date
    UNION ALL
    SELECT DATE_ADD(calendar_date, INTERVAL 1 DAY)
    FROM june_dates
    WHERE calendar_date < '2026-06-30'
)
SELECT 480620100000000000 + DAY(calendar_date), calendar_date,
       CASE
           WHEN calendar_date = '2026-06-19' THEN 'HOLIDAY'
           WHEN calendar_date = '2026-06-20' THEN 'ADJUSTED_WORKDAY'
           WHEN DAYOFWEEK(calendar_date) IN (1, 7) THEN 'REST_DAY'
           ELSE 'WORKDAY'
       END,
       CASE WHEN calendar_date = '2026-06-19' THEN '端午节' ELSE NULL END,
       CASE
           WHEN calendar_date = '2026-06-20' THEN '六月演示调休补班'
           WHEN calendar_date = '2026-06-19' THEN '六月演示法定节假日'
           ELSE '六月完整结算月日历'
       END,
       0, 0
FROM june_dates
ON DUPLICATE KEY UPDATE
    day_type = VALUES(day_type), holiday_name = VALUES(holiday_name),
    remark = VALUES(remark), updater_id = 0;

-- Complete schedules for the eleven representative employees; FIELD does not require a daily shift.
INSERT INTO att_employee_shift_calendar (
    id, employee_id, shift_date, attendance_group_id, shift_type,
    on_duty_time, off_duty_time, status, remark, creator_id, updater_id
)
SELECT 480620200000000000 + employee.scenario_no * 100 + DAY(calendar.calendar_date),
       employee.employee_id, calendar.calendar_date, employee.group_id,
       CASE WHEN employee.group_id = 480620000000000002 THEN 'FLEXIBLE' ELSE 'FIXED' END,
       '09:00:00', '18:00:00', 'SCHEDULED', '六月完整链路演示排班', 0, 0
FROM pc_attendance_demo_employee employee
JOIN att_work_calendar calendar
  ON calendar.calendar_date BETWEEN '2026-06-01' AND '2026-06-30'
 AND calendar.day_type IN ('WORKDAY', 'ADJUSTED_WORKDAY')
WHERE employee.scenario_code <> 'FIELD'
ON DUPLICATE KEY UPDATE
    attendance_group_id = VALUES(attendance_group_id), shift_type = VALUES(shift_type),
    on_duty_time = VALUES(on_duty_time), off_duty_time = VALUES(off_duty_time),
    status = 'SCHEDULED', remark = VALUES(remark), updater_id = 0;

-- Normal and representative abnormal punches. Full-day absence/leave and FIELD days have no punch rows.
INSERT INTO att_record (
    id, employee_id, work_date, check_type, check_time, longitude, latitude,
    device_id, status, abnormal_reason, is_deleted
)
SELECT 480620300000000000 + employee.scenario_no * 1000 + DAY(calendar.calendar_date) * 2,
       employee.employee_id, calendar.calendar_date, 'ON_DUTY',
       TIMESTAMP(calendar.calendar_date,
           CASE WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08'
                THEN '09:25:00' ELSE '08:55:00' END),
       CASE WHEN employee.scenario_code = 'GPS_PAY_OVERTIME' THEN 116.397128 ELSE NULL END,
       CASE WHEN employee.scenario_code = 'GPS_PAY_OVERTIME' THEN 39.916527 ELSE NULL END,
       CONCAT('SEED-DEVICE-', employee.scenario_no),
       CASE
           WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08' THEN 'ABNORMAL'
           WHEN employee.scenario_code = 'REPAIR' AND calendar.calendar_date = '2026-06-24' THEN 'REPAIRED'
           ELSE 'NORMAL'
       END,
       CASE
           WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08' THEN 'LATE'
           WHEN employee.scenario_code = 'REPAIR' AND calendar.calendar_date = '2026-06-24' THEN '补卡审批通过'
           ELSE NULL
       END,
       0
FROM pc_attendance_demo_employee employee
JOIN att_work_calendar calendar
  ON calendar.calendar_date BETWEEN '2026-06-01' AND '2026-06-30'
 AND calendar.day_type IN ('WORKDAY', 'ADJUSTED_WORKDAY')
WHERE employee.scenario_code <> 'FIELD'
  AND NOT (employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16')
  AND NOT (employee.scenario_code = 'ANNUAL_LEAVE' AND calendar.calendar_date = '2026-06-15')
  AND NOT (employee.scenario_code = 'UNPAID_LEAVE' AND calendar.calendar_date = '2026-06-18')
ON DUPLICATE KEY UPDATE
    check_time = VALUES(check_time), longitude = VALUES(longitude), latitude = VALUES(latitude),
    device_id = VALUES(device_id), status = VALUES(status),
    abnormal_reason = VALUES(abnormal_reason), is_deleted = 0;

INSERT INTO att_record (
    id, employee_id, work_date, check_type, check_time, longitude, latitude,
    device_id, status, abnormal_reason, is_deleted
)
SELECT 480620300000000000 + employee.scenario_no * 1000 + DAY(calendar.calendar_date) * 2 + 1,
       employee.employee_id, calendar.calendar_date, 'OFF_DUTY',
       TIMESTAMP(calendar.calendar_date,
           CASE WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12'
                THEN '17:20:00' ELSE '18:05:00' END),
       CASE WHEN employee.scenario_code = 'GPS_PAY_OVERTIME' THEN 116.397128 ELSE NULL END,
       CASE WHEN employee.scenario_code = 'GPS_PAY_OVERTIME' THEN 39.916527 ELSE NULL END,
       CONCAT('SEED-DEVICE-', employee.scenario_no),
       CASE WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12'
            THEN 'ABNORMAL' ELSE 'NORMAL' END,
       CASE WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12'
            THEN 'EARLY_LEAVE' ELSE NULL END,
       0
FROM pc_attendance_demo_employee employee
JOIN att_work_calendar calendar
  ON calendar.calendar_date BETWEEN '2026-06-01' AND '2026-06-30'
 AND calendar.day_type IN ('WORKDAY', 'ADJUSTED_WORKDAY')
WHERE employee.scenario_code <> 'FIELD'
  AND NOT (employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16')
  AND NOT (employee.scenario_code = 'ANNUAL_LEAVE' AND calendar.calendar_date = '2026-06-15')
  AND NOT (employee.scenario_code = 'UNPAID_LEAVE' AND calendar.calendar_date = '2026-06-18')
ON DUPLICATE KEY UPDATE
    check_time = VALUES(check_time), longitude = VALUES(longitude), latitude = VALUES(latitude),
    device_id = VALUES(device_id), status = VALUES(status),
    abnormal_reason = VALUES(abnormal_reason), is_deleted = 0;

INSERT INTO att_daily_summary (
    id, employee_id, work_date, on_duty_time, off_duty_time, late_minutes,
    early_leave_minutes, absence_hours, leave_hours, overtime_hours,
    attendance_result, calc_time
)
SELECT 480620400000000000 + employee.scenario_no * 100 + DAY(calendar.calendar_date),
       employee.employee_id, calendar.calendar_date,
       CASE
           WHEN employee.scenario_code = 'FIELD'
             OR (employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16')
             OR (employee.scenario_code = 'ANNUAL_LEAVE' AND calendar.calendar_date = '2026-06-15')
             OR (employee.scenario_code = 'UNPAID_LEAVE' AND calendar.calendar_date = '2026-06-18') THEN NULL
           WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08'
                THEN TIMESTAMP(calendar.calendar_date, '09:25:00')
           ELSE TIMESTAMP(calendar.calendar_date, '08:55:00')
       END,
       CASE
           WHEN employee.scenario_code = 'FIELD'
             OR (employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16')
             OR (employee.scenario_code = 'ANNUAL_LEAVE' AND calendar.calendar_date = '2026-06-15')
             OR (employee.scenario_code = 'UNPAID_LEAVE' AND calendar.calendar_date = '2026-06-18') THEN NULL
           WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12'
                THEN TIMESTAMP(calendar.calendar_date, '17:20:00')
           ELSE TIMESTAMP(calendar.calendar_date, '18:05:00')
       END,
       CASE WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08' THEN 25 ELSE 0 END,
       CASE WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12' THEN 40 ELSE 0 END,
       CASE WHEN employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16' THEN 8 ELSE 0 END,
       CASE
           WHEN employee.scenario_code = 'ANNUAL_LEAVE' AND calendar.calendar_date = '2026-06-15' THEN 8
           WHEN employee.scenario_code = 'UNPAID_LEAVE' AND calendar.calendar_date = '2026-06-18' THEN 8
           WHEN employee.scenario_code = 'COMP_TIME' AND calendar.calendar_date = '2026-06-24' THEN 2
           ELSE 0
       END,
       0,
       CASE
           WHEN employee.scenario_code = 'FIELD' THEN 'FIELD'
           WHEN employee.scenario_code = 'LATE' AND calendar.calendar_date = '2026-06-08' THEN 'LATE'
           WHEN employee.scenario_code = 'EARLY_LEAVE' AND calendar.calendar_date = '2026-06-12' THEN 'EARLY_LEAVE'
           WHEN employee.scenario_code = 'ABSENCE' AND calendar.calendar_date = '2026-06-16' THEN 'ABSENCE'
           WHEN employee.scenario_code = 'ANNUAL_LEAVE'
                AND calendar.calendar_date = '2026-06-15' THEN 'LEAVE'
           WHEN employee.scenario_code = 'UNPAID_LEAVE'
                AND calendar.calendar_date = '2026-06-18' THEN 'LEAVE'
           ELSE 'NORMAL'
       END,
       '2026-06-30 23:30:00'
FROM pc_attendance_demo_employee employee
JOIN att_work_calendar calendar
  ON calendar.calendar_date BETWEEN '2026-06-01' AND '2026-06-30'
 AND calendar.day_type IN ('WORKDAY', 'ADJUSTED_WORKDAY')
ON DUPLICATE KEY UPDATE
    on_duty_time = VALUES(on_duty_time), off_duty_time = VALUES(off_duty_time),
    late_minutes = VALUES(late_minutes), early_leave_minutes = VALUES(early_leave_minutes),
    absence_hours = VALUES(absence_hours), leave_hours = VALUES(leave_hours),
    overtime_hours = VALUES(overtime_hours), attendance_result = VALUES(attendance_result),
    calc_time = VALUES(calc_time);

-- Correct the only legacy state spelling without touching other months or unrelated rows.
UPDATE att_daily_summary
SET attendance_result = 'ABSENCE', calc_time = '2026-06-30 23:30:00'
WHERE work_date BETWEEN '2026-06-01' AND '2026-06-30'
  AND attendance_result = 'ABSENT';

-- Approved, rejected, canceled, and approving leave examples stay in the closed month.
INSERT INTO att_leave_request (
    id, employee_id, leave_type, start_time, end_time, duration_hours, reason,
    request_id, business_code, process_instance_id, approval_status,
    submit_time, approve_time, is_deleted
) VALUES
    (480620500000000001, 499000000000000112, 'ANNUAL', '2026-06-15 09:00:00',
     '2026-06-15 18:00:00', 8.00, '六月演示年假', 'pc-seed-leave-202606-annual-approved',
     'ATT-LEAVE-SEED-202606-001', NULL, 'APPROVED', '2026-06-10 09:00:00', '2026-06-10 11:00:00', 0),
    (480620500000000002, 499000000000000113, 'PERSONAL', '2026-06-18 09:00:00',
     '2026-06-18 18:00:00', 8.00, '六月演示无薪事假', 'pc-seed-leave-202606-personal-approved',
     'ATT-LEAVE-SEED-202606-002', NULL, 'APPROVED', '2026-06-12 09:00:00', '2026-06-12 11:00:00', 0),
    (480620500000000003, 499000000000000119, 'COMP_TIME', '2026-06-24 16:00:00',
     '2026-06-24 18:00:00', 2.00, '六月演示使用调休', 'pc-seed-leave-202606-comp-approved',
     'ATT-LEAVE-SEED-202606-003', NULL, 'APPROVED', '2026-06-21 09:00:00', '2026-06-21 11:00:00', 0),
    (480620500000000004, 499000000000000107, 'SICK', '2026-06-25 09:00:00',
     '2026-06-25 13:00:00', 4.00, '六月演示驳回病假', 'pc-seed-leave-202606-sick-rejected',
     'ATT-LEAVE-SEED-202606-004', NULL, 'REJECTED', '2026-06-22 09:00:00', '2026-06-22 11:00:00', 0),
    (480620500000000005, 499000000000000109, 'ANNUAL', '2026-06-26 09:00:00',
     '2026-06-26 13:00:00', 4.00, '六月演示取消年假', 'pc-seed-leave-202606-annual-canceled',
     'ATT-LEAVE-SEED-202606-005', NULL, 'CANCELED', '2026-06-22 09:30:00', '2026-06-22 10:00:00', 0),
    (480620500000000006, 499000000000000101, 'ANNUAL', '2026-06-29 14:00:00',
     '2026-06-29 18:00:00', 4.00, '六月演示审批中年假', 'pc-seed-leave-202606-annual-approving',
     'ATT-LEAVE-SEED-202606-006', NULL, 'APPROVING', '2026-06-28 09:00:00', NULL, 0)
ON DUPLICATE KEY UPDATE
    employee_id = VALUES(employee_id), leave_type = VALUES(leave_type),
    start_time = VALUES(start_time), end_time = VALUES(end_time),
    duration_hours = VALUES(duration_hours), reason = VALUES(reason),
    approval_status = VALUES(approval_status), submit_time = VALUES(submit_time),
    approve_time = VALUES(approve_time), is_deleted = 0;

INSERT INTO att_overtime_request (
    id, employee_id, start_time, end_time, duration_hours, convert_type, reason,
    request_id, business_code, process_instance_id, approval_status,
    submit_time, approve_time, is_deleted
) VALUES
    (480620510000000001, 499000000000000119, '2026-06-06 09:00:00',
     '2026-06-06 13:00:00', 4.00, 'COMP_TIME', '六月演示加班转调休',
     'pc-seed-overtime-202606-comp-approved', 'ATT-OT-SEED-202606-001', NULL,
     'APPROVED', '2026-06-05 09:00:00', '2026-06-06 14:00:00', 0),
    (480620510000000002, 499000000000000122, '2026-06-13 09:00:00',
     '2026-06-13 15:00:00', 6.00, 'PAY', '六月演示计薪加班',
     'pc-seed-overtime-202606-pay-approved', 'ATT-OT-SEED-202606-002', NULL,
     'APPROVED', '2026-06-12 09:00:00', '2026-06-13 16:00:00', 0),
    (480620510000000003, 499000000000000107, '2026-04-11 09:00:00',
     '2026-04-11 11:00:00', 2.00, 'COMP_TIME', '历史已过期调休来源',
     'pc-seed-overtime-202604-comp-expired', 'ATT-OT-SEED-202604-001', NULL,
     'APPROVED', '2026-04-10 09:00:00', '2026-04-11 12:00:00', 0),
    (480620510000000004, 499000000000000101, '2026-06-27 09:00:00',
     '2026-06-27 12:00:00', 3.00, 'PAY', '六月演示驳回加班',
     'pc-seed-overtime-202606-pay-rejected', 'ATT-OT-SEED-202606-004', NULL,
     'REJECTED', '2026-06-26 09:00:00', '2026-06-27 13:00:00', 0)
ON DUPLICATE KEY UPDATE
    employee_id = VALUES(employee_id), start_time = VALUES(start_time), end_time = VALUES(end_time),
    duration_hours = VALUES(duration_hours), convert_type = VALUES(convert_type),
    reason = VALUES(reason), approval_status = VALUES(approval_status),
    submit_time = VALUES(submit_time), approve_time = VALUES(approve_time), is_deleted = 0;

INSERT INTO att_repair_request (
    id, employee_id, work_date, check_type, repair_time, repair_month, reason,
    request_id, business_code, process_instance_id, approval_status,
    submit_time, approve_time, is_deleted
) VALUES
    (480620520000000001, 499000000000000124, '2026-06-24', 'ON_DUTY',
     '2026-06-24 09:02:00', '2026-06', '六月演示忘记上班打卡',
     'pc-seed-repair-202606-approved', 'ATT-REPAIR-SEED-202606-001', NULL,
     'APPROVED', '2026-06-24 10:00:00', '2026-06-24 15:00:00', 0),
    (480620520000000002, 499000000000000107, '2026-06-25', 'OFF_DUTY',
     '2026-06-25 18:01:00', '2026-06', '六月演示驳回补卡',
     'pc-seed-repair-202606-rejected', 'ATT-REPAIR-SEED-202606-002', NULL,
     'REJECTED', '2026-06-25 19:00:00', '2026-06-26 10:00:00', 0)
ON DUPLICATE KEY UPDATE
    employee_id = VALUES(employee_id), work_date = VALUES(work_date), check_type = VALUES(check_type),
    repair_time = VALUES(repair_time), repair_month = VALUES(repair_month), reason = VALUES(reason),
    approval_status = VALUES(approval_status), submit_time = VALUES(submit_time),
    approve_time = VALUES(approve_time), is_deleted = 0;

-- Annual leave is explicitly test/manual opening balance because the frozen employees were hired in 2026.
INSERT INTO att_leave_balance (
    id, employee_id, leave_type, year, total_hours, used_hours, frozen_hours,
    remaining_hours, version
)
SELECT 480620600000000000 + MOD(employee_id, 1000), employee_id, 'ANNUAL', 2026,
       40.00,
       CASE WHEN employee_id = 499000000000000112 THEN 8.00 ELSE 0.00 END,
       CASE WHEN employee_id = 499000000000000101 THEN 4.00 ELSE 0.00 END,
       CASE
           WHEN employee_id = 499000000000000112 THEN 32.00
           WHEN employee_id = 499000000000000101 THEN 36.00
           ELSE 40.00
       END,
       0
FROM pc_attendance_demo_employee
ON DUPLICATE KEY UPDATE
    total_hours = VALUES(total_hours), used_hours = VALUES(used_hours),
    frozen_hours = VALUES(frozen_hours), remaining_hours = VALUES(remaining_hours), version = 0;

INSERT INTO att_leave_balance_detail (
    id, employee_id, leave_type, balance_year, source_type, source_id,
    grant_hours, used_hours, frozen_hours, remaining_hours, expire_time, status
)
SELECT 480620610000000000 + MOD(employee_id, 1000), employee_id, 'ANNUAL', 2026,
       'MANUAL_ADJUST', 480620610000000000 + MOD(employee_id, 1000), 40.00,
       CASE WHEN employee_id = 499000000000000112 THEN 8.00 ELSE 0.00 END,
       CASE WHEN employee_id = 499000000000000101 THEN 4.00 ELSE 0.00 END,
       CASE
           WHEN employee_id = 499000000000000112 THEN 32.00
           WHEN employee_id = 499000000000000101 THEN 36.00
           ELSE 40.00
       END,
       NULL, 'VALID'
FROM pc_attendance_demo_employee
ON DUPLICATE KEY UPDATE
    grant_hours = VALUES(grant_hours), used_hours = VALUES(used_hours),
    frozen_hours = VALUES(frozen_hours), remaining_hours = VALUES(remaining_hours), status = 'VALID';

INSERT INTO att_leave_balance (
    id, employee_id, leave_type, year, total_hours, used_hours, frozen_hours,
    remaining_hours, version
) VALUES
    (480620600000001119, 499000000000000119, 'COMP_TIME', 2026, 4.00, 2.00, 0.00, 2.00, 0),
    (480620600000001107, 499000000000000107, 'COMP_TIME', 2026, 2.00, 0.00, 0.00, 0.00, 0)
ON DUPLICATE KEY UPDATE
    total_hours = VALUES(total_hours), used_hours = VALUES(used_hours),
    frozen_hours = VALUES(frozen_hours), remaining_hours = VALUES(remaining_hours), version = 0;

INSERT INTO att_leave_balance_detail (
    id, employee_id, leave_type, balance_year, source_type, source_id,
    grant_hours, used_hours, frozen_hours, remaining_hours, expire_time, status
) VALUES
    (480620610000001119, 499000000000000119, 'COMP_TIME', 2026, 'OVERTIME',
     480620510000000001, 4.00, 2.00, 0.00, 2.00, '2026-07-31 23:59:59', 'VALID'),
    (480620610000001107, 499000000000000107, 'COMP_TIME', 2026, 'OVERTIME',
     480620510000000003, 2.00, 0.00, 0.00, 0.00, '2026-05-31 23:59:59', 'EXPIRED')
ON DUPLICATE KEY UPDATE
    grant_hours = VALUES(grant_hours), used_hours = VALUES(used_hours),
    frozen_hours = VALUES(frozen_hours), remaining_hours = VALUES(remaining_hours),
    expire_time = VALUES(expire_time), status = VALUES(status);

-- A zero-entitlement onboarding event demonstrates the real first-year policy without inventing tenure.
INSERT INTO att_annual_leave_lifecycle_consumption (
    id, event_id, event_type, employee_id, hire_date, effective_date, balance_year,
    entitlement_hours, remaining_hours, overdraw_hours, manual_salary_adjustment_required,
    processed_time
) VALUES
    (480620620000000101, 'pc-seed-annual-lifecycle-2026-101', 'ONBOARDING_EFFECTIVE',
     499000000000000101, '2026-01-02', '2026-01-02', 2026,
     0.00, 0.00, 0.00, 0, '2026-01-02 09:00:00')
ON DUPLICATE KEY UPDATE
    event_type = VALUES(event_type), employee_id = VALUES(employee_id),
    hire_date = VALUES(hire_date), effective_date = VALUES(effective_date),
    balance_year = VALUES(balance_year), entitlement_hours = VALUES(entitlement_hours),
    remaining_hours = VALUES(remaining_hours), overdraw_hours = VALUES(overdraw_hours),
    manual_salary_adjustment_required = VALUES(manual_salary_adjustment_required);

CREATE TEMPORARY TABLE pc_attendance_june_employee (
    employee_id BIGINT NOT NULL PRIMARY KEY
) ENGINE=MEMORY;

INSERT INTO pc_attendance_june_employee (employee_id) VALUES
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

-- All employees eligible at the end of June receive a confirmed monthly summary.
-- July hires are intentionally absent from this frozen list.
INSERT INTO att_monthly_summary (
    id, employee_id, summary_month, work_days, actual_work_days, late_count, late_minutes,
    early_leave_count, early_leave_minutes, absence_days, leave_days, paid_leave_days,
    unpaid_leave_days, overtime_hours, comp_time_hours, payable_overtime_hours,
    status, locked_by_salary_batch_id, lock_time, reviewer_id, review_time
)
SELECT 480620700000000000 + MOD(employee_id, 1000), employee_id, '2026-06', 22.00,
       CASE WHEN employee_id IN (499000000000000110, 499000000000000112,
                                 499000000000000113) THEN 21.00 ELSE 22.00 END,
       CASE WHEN employee_id = 499000000000000101 THEN 1 ELSE 0 END,
       CASE WHEN employee_id = 499000000000000101 THEN 25 ELSE 0 END,
       CASE WHEN employee_id = 499000000000000109 THEN 1 ELSE 0 END,
       CASE WHEN employee_id = 499000000000000109 THEN 40 ELSE 0 END,
       CASE WHEN employee_id = 499000000000000110 THEN 1.00 ELSE 0.00 END,
       CASE
           WHEN employee_id IN (499000000000000112, 499000000000000113) THEN 1.00
           WHEN employee_id = 499000000000000119 THEN 0.25
           ELSE 0.00
       END,
       CASE
           WHEN employee_id = 499000000000000112 THEN 1.00
           WHEN employee_id = 499000000000000119 THEN 0.25
           ELSE 0.00
       END,
       CASE WHEN employee_id = 499000000000000113 THEN 1.00 ELSE 0.00 END,
       CASE
           WHEN employee_id = 499000000000000119 THEN 4.00
           WHEN employee_id = 499000000000000122 THEN 6.00
           ELSE 0.00
       END,
       CASE WHEN employee_id = 499000000000000119 THEN 4.00 ELSE 0.00 END,
       CASE WHEN employee_id = 499000000000000122 THEN 6.00 ELSE 0.00 END,
       'CONFIRMED', NULL, NULL, 0, '2026-06-30 23:45:00'
FROM pc_attendance_june_employee
ON DUPLICATE KEY UPDATE
    work_days = VALUES(work_days), actual_work_days = VALUES(actual_work_days),
    late_count = VALUES(late_count), late_minutes = VALUES(late_minutes),
    early_leave_count = VALUES(early_leave_count), early_leave_minutes = VALUES(early_leave_minutes),
    absence_days = VALUES(absence_days), leave_days = VALUES(leave_days),
    paid_leave_days = VALUES(paid_leave_days), unpaid_leave_days = VALUES(unpaid_leave_days),
    overtime_hours = VALUES(overtime_hours), comp_time_hours = VALUES(comp_time_hours),
    payable_overtime_hours = VALUES(payable_overtime_hours), status = 'CONFIRMED',
    locked_by_salary_batch_id = NULL, lock_time = NULL, reviewer_id = 0,
    review_time = '2026-06-30 23:45:00';

DROP TEMPORARY TABLE pc_attendance_june_employee;
DROP TEMPORARY TABLE pc_attendance_demo_employee;
