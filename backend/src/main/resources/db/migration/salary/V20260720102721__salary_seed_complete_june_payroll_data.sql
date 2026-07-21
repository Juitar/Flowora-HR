-- PersonC closed-month payroll demonstration data.
-- This migration writes salary-owned tables only. employee_salary_info is read as the frozen
-- employee-module salary profile contract; it is never updated here.
-- No 2026-07 batch or payslip is created, so current-month payroll testing remains available.

SET NAMES utf8mb4;

-- Align the active standard account with the profiles that already reference it.
INSERT INTO sal_salary_account (
    id, account_name, description, currency, pay_cycle, settlement_day,
    scope_type, scope_values, effective_date, status, is_deleted,
    creator_id, updater_id
) VALUES
    (380000000000000001, 'Flowora 标准员工薪资账套',
     '正式员工通用账套，包含考勤增减项；员工实际金额由薪资档案决定。',
     'CNY', 'MONTHLY', 10, 'DEPT',
     JSON_ARRAY(310000000000000001, 310000000000000002, 310000000000000003,
                310000000000000004, 310000000000000005, 310000000000000006,
                310000000000000007, 310000000000000008, 310000000000000009,
                310000000000000010, 310000000000000011, 310000000000000012,
                310000000000000013, 310000000000000014, 310000000000000015,
                310000000000000016),
     '2026-01-01', 'ENABLED', 0, 0, 0),
    (480620810000000002, 'Flowora 试用期薪资账套模板',
     '试用期规则模板；由员工模块完成薪资档案分配后才启用。',
     'CNY', 'MONTHLY', 10, 'EMPLOYEE', JSON_ARRAY(499000000000000135),
     '2026-01-01', 'DISABLED', 0, 0, 0),
    (480620810000000003, 'Flowora 管理岗位薪资账套模板',
     '管理岗位规则模板，包含岗位津贴；由员工模块完成薪资档案分配后才启用。',
     'CNY', 'MONTHLY', 10, 'EMPLOYEE',
     JSON_ARRAY(499000000000000102, 499000000000000103, 499000000000000104,
                499000000000000105, 499000000000000106, 499000000000000109),
     '2026-01-01', 'DISABLED', 0, 0, 0)
ON DUPLICATE KEY UPDATE
    account_name = VALUES(account_name), description = VALUES(description),
    currency = VALUES(currency), pay_cycle = VALUES(pay_cycle),
    settlement_day = VALUES(settlement_day), scope_type = VALUES(scope_type),
    scope_values = VALUES(scope_values), effective_date = VALUES(effective_date),
    status = VALUES(status), is_deleted = 0, updater_id = 0;

-- The standard account contains the complete V1 calculation structure.
INSERT INTO sal_salary_item (
    id, account_id, item_code, item_name, item_type, formula_expression,
    default_amount, is_editable, sort_order, status, is_deleted
) VALUES
    (480620820000000101, 380000000000000001, 'BASE_SALARY', '基本工资',
     'EARNING', 'BASE_SALARY', NULL, 0, 10, 'ENABLED', 0),
    (480620820000000102, 380000000000000001, 'POSITION_ALLOWANCE', '岗位津贴',
     'EARNING', 'POSITION_ALLOWANCE', NULL, 0, 20, 'ENABLED', 0),
    (480620820000000103, 380000000000000001, 'PERFORMANCE_BONUS', '绩效奖金',
     'EARNING', 'PERFORMANCE_BONUS', NULL, 1, 30, 'ENABLED', 0),
    (480620820000000104, 380000000000000001, 'PCTEST_MEAL_ALLOWANCE', '餐补',
     'EARNING', NULL, 300.00, 1, 40, 'ENABLED', 0),
    (480620820000000105, 380000000000000001, 'OVERTIME_PAY', '计薪加班工资',
     'EARNING', 'BASE_SALARY / 21.75 / 8 * PAYABLE_OVERTIME_HOURS * 1.5',
     NULL, 0, 50, 'ENABLED', 0),
    (480620820000000106, 380000000000000001, 'ONE_TIME_BONUS', '一次性奖励',
     'EARNING', NULL, 0.00, 1, 60, 'ENABLED', 0),
    (480620820000000107, 380000000000000001, 'SOCIAL_SECURITY', '社保扣款',
     'DEDUCTION', 'SOCIAL_SECURITY', NULL, 0, 70, 'ENABLED', 0),
    (480620820000000108, 380000000000000001, 'HOUSING_FUND', '公积金扣款',
     'DEDUCTION', 'HOUSING_FUND', NULL, 0, 80, 'ENABLED', 0),
    (480620820000000109, 380000000000000001, 'ABSENCE_DEDUCTION', '旷工扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * ABSENCE_DAYS', NULL, 0, 90, 'ENABLED', 0),
    (480620820000000110, 380000000000000001, 'UNPAID_LEAVE_DEDUCTION', '无薪假扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * UNPAID_LEAVE_DAYS', NULL, 0, 100, 'ENABLED', 0),
    (480620820000000111, 380000000000000001, 'ONE_TIME_DEDUCTION', '一次性扣减',
     'DEDUCTION', NULL, 0.00, 1, 110, 'ENABLED', 0),
    (480620820000000112, 380000000000000001, 'PERSONAL_TAX', '个人所得税',
     'TAX', NULL, NULL, 0, 120, 'ENABLED', 0),
    (480620820000000113, 380000000000000001, 'NET_SALARY', '实发工资',
     'NET', NULL, NULL, 0, 130, 'ENABLED', 0)
ON DUPLICATE KEY UPDATE
    item_name = VALUES(item_name), item_type = VALUES(item_type),
    formula_expression = VALUES(formula_expression), default_amount = VALUES(default_amount),
    is_editable = VALUES(is_editable), sort_order = VALUES(sort_order),
    status = 'ENABLED', is_deleted = 0;

-- Disabled templates are complete configurations but do not claim employee profiles owned by module B.
INSERT INTO sal_salary_item (
    id, account_id, item_code, item_name, item_type, formula_expression,
    default_amount, is_editable, sort_order, status, is_deleted
) VALUES
    (480620820000001201, 480620810000000002, 'BASE_SALARY', '试用期基本工资',
     'EARNING', 'BASE_SALARY * PROBATION_RATIO', NULL, 0, 10, 'ENABLED', 0),
    (480620820000001202, 480620810000000002, 'PERFORMANCE_BONUS', '绩效奖金',
     'EARNING', 'PERFORMANCE_BONUS', NULL, 1, 20, 'ENABLED', 0),
    (480620820000001203, 480620810000000002, 'OVERTIME_PAY', '计薪加班工资',
     'EARNING', 'BASE_SALARY / 21.75 / 8 * PAYABLE_OVERTIME_HOURS * 1.5',
     NULL, 0, 30, 'ENABLED', 0),
    (480620820000001204, 480620810000000002, 'SOCIAL_SECURITY', '社保扣款',
     'DEDUCTION', 'SOCIAL_SECURITY', NULL, 0, 40, 'ENABLED', 0),
    (480620820000001205, 480620810000000002, 'HOUSING_FUND', '公积金扣款',
     'DEDUCTION', 'HOUSING_FUND', NULL, 0, 50, 'ENABLED', 0),
    (480620820000001206, 480620810000000002, 'ABSENCE_DEDUCTION', '旷工扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * ABSENCE_DAYS', NULL, 0, 60, 'ENABLED', 0),
    (480620820000001207, 480620810000000002, 'UNPAID_LEAVE_DEDUCTION', '无薪假扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * UNPAID_LEAVE_DAYS', NULL, 0, 70, 'ENABLED', 0),
    (480620820000001208, 480620810000000002, 'PERSONAL_TAX', '个人所得税',
     'TAX', NULL, NULL, 0, 80, 'ENABLED', 0),
    (480620820000001209, 480620810000000002, 'NET_SALARY', '实发工资',
     'NET', NULL, NULL, 0, 90, 'ENABLED', 0),
    (480620820000001301, 480620810000000003, 'BASE_SALARY', '基本工资',
     'EARNING', 'BASE_SALARY', NULL, 0, 10, 'ENABLED', 0),
    (480620820000001302, 480620810000000003, 'POSITION_ALLOWANCE', '管理岗位津贴',
     'EARNING', 'POSITION_ALLOWANCE', NULL, 1, 20, 'ENABLED', 0),
    (480620820000001303, 480620810000000003, 'PERFORMANCE_BONUS', '绩效奖金',
     'EARNING', 'PERFORMANCE_BONUS', NULL, 1, 30, 'ENABLED', 0),
    (480620820000001304, 480620810000000003, 'OVERTIME_PAY', '计薪加班工资',
     'EARNING', 'BASE_SALARY / 21.75 / 8 * PAYABLE_OVERTIME_HOURS * 1.5',
     NULL, 0, 40, 'ENABLED', 0),
    (480620820000001305, 480620810000000003, 'SOCIAL_SECURITY', '社保扣款',
     'DEDUCTION', 'SOCIAL_SECURITY', NULL, 0, 50, 'ENABLED', 0),
    (480620820000001306, 480620810000000003, 'HOUSING_FUND', '公积金扣款',
     'DEDUCTION', 'HOUSING_FUND', NULL, 0, 60, 'ENABLED', 0),
    (480620820000001307, 480620810000000003, 'ABSENCE_DEDUCTION', '旷工扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * ABSENCE_DAYS', NULL, 0, 70, 'ENABLED', 0),
    (480620820000001308, 480620810000000003, 'UNPAID_LEAVE_DEDUCTION', '无薪假扣款',
     'DEDUCTION', 'BASE_SALARY / 21.75 * UNPAID_LEAVE_DAYS', NULL, 0, 80, 'ENABLED', 0),
    (480620820000001309, 480620810000000003, 'PERSONAL_TAX', '个人所得税',
     'TAX', NULL, NULL, 0, 90, 'ENABLED', 0),
    (480620820000001310, 480620810000000003, 'NET_SALARY', '实发工资',
     'NET', NULL, NULL, 0, 100, 'ENABLED', 0)
ON DUPLICATE KEY UPDATE
    item_name = VALUES(item_name), item_type = VALUES(item_type),
    formula_expression = VALUES(formula_expression), default_amount = VALUES(default_amount),
    is_editable = VALUES(is_editable), sort_order = VALUES(sort_order),
    status = 'ENABLED', is_deleted = 0;

CREATE TEMPORARY TABLE pc_salary_june_employee (
    employee_id BIGINT NOT NULL PRIMARY KEY
) ENGINE=MEMORY;

INSERT INTO pc_salary_june_employee (employee_id) VALUES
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

INSERT INTO sal_salary_batch (
    id, salary_month, batch_name, business_code, request_id, employee_scope, status,
    total_gross_salary, total_deduction, total_tax, total_net_salary,
    creator_id, submitter_id, calculate_time, submit_time, approve_time,
    publish_time, paid_time, paid_operator_id, payment_reference, version, is_deleted
) VALUES
    (480620800000000001, '2026-06', '2026年6月完整演示薪资',
     'PC-SEED-PAYROLL-202606', 'pc-seed-payroll-202606-complete',
     '2026-06 历史在职员工完整结算范围', 'LOCKED',
     0, 0, 0, 0, 0, 0, '2026-06-30 23:50:00', '2026-07-01 09:00:00',
     '2026-07-02 10:00:00', '2026-07-02 11:00:00', '2026-07-10 10:00:00',
     0, 'PC-SEED-PAY-20260710', 1, 0)
ON DUPLICATE KEY UPDATE
    employee_scope = VALUES(employee_scope), status = 'LOCKED',
    calculate_time = VALUES(calculate_time), submit_time = VALUES(submit_time),
    approve_time = VALUES(approve_time), publish_time = VALUES(publish_time),
    paid_time = VALUES(paid_time), paid_operator_id = VALUES(paid_operator_id),
    payment_reference = VALUES(payment_reference), is_deleted = 0;

INSERT INTO sal_salary_batch_member (id, batch_id, employee_id)
SELECT 480620830000000000 + MOD(employee_id, 1000), 480620800000000001, employee_id
FROM pc_salary_june_employee
ON DUPLICATE KEY UPDATE employee_id = VALUES(employee_id);

-- Snapshot only the employee-module values effective on 2026-06-30.
INSERT INTO sal_salary_profile_snapshot (
    id, batch_id, employee_id, account_id, base_salary, position_allowance,
    performance_base, probation_ratio, social_security_base, social_security_rate,
    housing_fund_base, housing_fund_rate, effective_start_date, effective_end_date
)
SELECT 480620840000000000 + MOD(seed.employee_id, 1000), 480620800000000001,
       seed.employee_id, profile.salary_account_id, profile.base_salary,
       profile.position_allowance, profile.performance_base, profile.probation_ratio,
       profile.social_security_base, profile.social_security_rate,
       profile.housing_fund_base, profile.housing_fund_rate,
       profile.effective_start_date, profile.effective_end_date
FROM pc_salary_june_employee seed
JOIN employee_salary_info profile
  ON profile.employee_id = seed.employee_id
 AND profile.is_deleted = 0
 AND profile.effective_start_date <= '2026-06-30'
 AND (profile.effective_end_date IS NULL OR profile.effective_end_date >= '2026-06-30')
ON DUPLICATE KEY UPDATE
    account_id = VALUES(account_id), base_salary = VALUES(base_salary),
    position_allowance = VALUES(position_allowance), performance_base = VALUES(performance_base),
    probation_ratio = VALUES(probation_ratio), social_security_base = VALUES(social_security_base),
    social_security_rate = VALUES(social_security_rate), housing_fund_base = VALUES(housing_fund_base),
    housing_fund_rate = VALUES(housing_fund_rate), effective_start_date = VALUES(effective_start_date),
    effective_end_date = VALUES(effective_end_date);

INSERT INTO sal_adjustment (
    id, batch_id, employee_id, item_code, before_amount, after_amount, reason,
    operator_id, create_time
) VALUES
    (480620850000000001, 480620800000000001, 499000000000000101,
     'ONE_TIME_BONUS', 0.00, 1200.00, '六月项目交付一次性奖励', 0, '2026-06-30 20:00:00'),
    (480620850000000002, 480620800000000001, 499000000000000124,
     'ONE_TIME_DEDUCTION', 0.00, 300.00, '六月一次性合规扣减教学样本', 0, '2026-06-30 20:05:00')
ON DUPLICATE KEY UPDATE
    before_amount = VALUES(before_amount), after_amount = VALUES(after_amount),
    reason = VALUES(reason), operator_id = VALUES(operator_id), create_time = VALUES(create_time);

INSERT INTO sal_adjustment (
    id, batch_id, employee_id, item_code, before_amount, after_amount, reason,
    operator_id, create_time
)
SELECT 480620850000000003, 480620800000000001, 499000000000000110,
       'PERFORMANCE_BONUS', performance_base, performance_base + 800.00,
       '六月绩效复核补差', 0, '2026-06-30 20:10:00'
FROM sal_salary_profile_snapshot
WHERE batch_id = 480620800000000001 AND employee_id = 499000000000000110
ON DUPLICATE KEY UPDATE
    before_amount = VALUES(before_amount), after_amount = VALUES(after_amount),
    reason = VALUES(reason), operator_id = VALUES(operator_id), create_time = VALUES(create_time);

CREATE TEMPORARY TABLE pc_salary_seed_amount AS
SELECT snapshot.employee_id, snapshot.base_salary, snapshot.position_allowance,
       CASE WHEN snapshot.employee_id = 499000000000000110
            THEN snapshot.performance_base + 800.00 ELSE snapshot.performance_base END AS performance_amount,
       snapshot.performance_base AS recurring_performance,
       300.00 AS meal_allowance,
       CASE WHEN snapshot.employee_id = 499000000000000101 THEN 1200.00 ELSE 0.00 END AS one_time_bonus,
       CASE WHEN snapshot.employee_id = 499000000000000124 THEN 300.00 ELSE 0.00 END AS one_time_deduction,
       ROUND(snapshot.social_security_base * snapshot.social_security_rate, 2) AS social_security,
       ROUND(snapshot.housing_fund_base * snapshot.housing_fund_rate, 2) AS housing_fund,
       ROUND(snapshot.base_salary / 21.75 * monthly.absence_days, 2) AS absence_deduction,
       ROUND(snapshot.base_salary / 21.75 * monthly.unpaid_leave_days, 2) AS unpaid_leave_deduction,
       ROUND(snapshot.base_salary / 21.75 / 8 * monthly.payable_overtime_hours * 1.5, 2) AS overtime_pay
FROM sal_salary_profile_snapshot snapshot
JOIN att_monthly_summary monthly
  ON monthly.employee_id = snapshot.employee_id
 AND monthly.summary_month = '2026-06'
 AND monthly.status IN ('CONFIRMED', 'LOCKED')
WHERE snapshot.batch_id = 480620800000000001;

CREATE TEMPORARY TABLE pc_salary_seed_tax_base AS
SELECT amount.*,
       amount.base_salary + amount.position_allowance + amount.performance_amount
           + amount.meal_allowance + amount.overtime_pay + amount.one_time_bonus AS gross_salary,
       amount.social_security + amount.housing_fund + amount.absence_deduction
           + amount.unpaid_leave_deduction + amount.one_time_deduction AS deduction_amount,
       (amount.base_salary + amount.position_allowance + amount.recurring_performance
           + amount.meal_allowance) * 5 AS prior_accumulated_income,
       GREATEST(
           (amount.base_salary + amount.position_allowance + amount.recurring_performance
               + amount.meal_allowance) * 5
               - 25000.00 - (amount.social_security + amount.housing_fund) * 5,
           0.00
       ) AS prior_taxable_income,
       GREATEST(
           (amount.base_salary + amount.position_allowance + amount.recurring_performance
               + amount.meal_allowance) * 5
               + amount.base_salary + amount.position_allowance + amount.performance_amount
               + amount.meal_allowance + amount.overtime_pay + amount.one_time_bonus
               - 30000.00 - (amount.social_security + amount.housing_fund) * 6,
           0.00
       ) AS after_taxable_income
FROM pc_salary_seed_amount amount;

CREATE TEMPORARY TABLE pc_salary_seed_tax AS
SELECT base.*,
       ROUND(GREATEST(CASE
           WHEN prior_taxable_income <= 36000 THEN prior_taxable_income * 0.03
           WHEN prior_taxable_income <= 144000 THEN prior_taxable_income * 0.10 - 2520
           WHEN prior_taxable_income <= 300000 THEN prior_taxable_income * 0.20 - 16920
           WHEN prior_taxable_income <= 420000 THEN prior_taxable_income * 0.25 - 31920
           WHEN prior_taxable_income <= 660000 THEN prior_taxable_income * 0.30 - 52920
           WHEN prior_taxable_income <= 960000 THEN prior_taxable_income * 0.35 - 85920
           ELSE prior_taxable_income * 0.45 - 181920
       END, 0.00), 2) AS prior_paid_tax,
       ROUND(GREATEST(CASE
           WHEN after_taxable_income <= 36000 THEN after_taxable_income * 0.03
           WHEN after_taxable_income <= 144000 THEN after_taxable_income * 0.10 - 2520
           WHEN after_taxable_income <= 300000 THEN after_taxable_income * 0.20 - 16920
           WHEN after_taxable_income <= 420000 THEN after_taxable_income * 0.25 - 31920
           WHEN after_taxable_income <= 660000 THEN after_taxable_income * 0.30 - 52920
           WHEN after_taxable_income <= 960000 THEN after_taxable_income * 0.35 - 85920
           ELSE after_taxable_income * 0.45 - 181920
       END, 0.00), 2) AS after_accumulated_tax
FROM pc_salary_seed_tax_base base;

CREATE TEMPORARY TABLE pc_salary_seed_result AS
SELECT tax.*,
       ROUND(GREATEST(after_accumulated_tax - prior_paid_tax, 0.00), 2) AS current_tax,
       ROUND(gross_salary - deduction_amount
           - GREATEST(after_accumulated_tax - prior_paid_tax, 0.00), 2) AS net_salary
FROM pc_salary_seed_tax tax;

CREATE TEMPORARY TABLE pc_salary_seed_item (
    item_no INT NOT NULL PRIMARY KEY,
    item_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    formula_snapshot VARCHAR(1000) NULL
) ENGINE=MEMORY;

INSERT INTO pc_salary_seed_item VALUES
    (1, 'BASE_SALARY', '基本工资', 'FORMULA', 'BASE_SALARY'),
    (2, 'POSITION_ALLOWANCE', '岗位津贴', 'FORMULA', 'POSITION_ALLOWANCE'),
    (3, 'PERFORMANCE_BONUS', '绩效奖金', 'FORMULA', 'PERFORMANCE_BONUS'),
    (4, 'PCTEST_MEAL_ALLOWANCE', '餐补', 'FIXED', NULL),
    (5, 'OVERTIME_PAY', '计薪加班工资', 'ATTENDANCE',
     'BASE_SALARY / 21.75 / 8 * PAYABLE_OVERTIME_HOURS * 1.5'),
    (6, 'ONE_TIME_BONUS', '一次性奖励', 'FIXED', NULL),
    (7, 'SOCIAL_SECURITY', '社保扣款', 'FORMULA', 'SOCIAL_SECURITY'),
    (8, 'HOUSING_FUND', '公积金扣款', 'FORMULA', 'HOUSING_FUND'),
    (9, 'ABSENCE_DEDUCTION', '旷工扣款', 'ATTENDANCE',
     'BASE_SALARY / 21.75 * ABSENCE_DAYS'),
    (10, 'UNPAID_LEAVE_DEDUCTION', '无薪假扣款', 'ATTENDANCE',
     'BASE_SALARY / 21.75 * UNPAID_LEAVE_DAYS'),
    (11, 'ONE_TIME_DEDUCTION', '一次性扣减', 'FIXED', NULL),
    (12, 'PERSONAL_TAX', '个人所得税', 'TAX', NULL),
    (13, 'NET_SALARY', '实发工资', 'FORMULA', NULL);

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount,
    source_type, formula_snapshot, remark
)
SELECT 480620860000000000 + MOD(result.employee_id, 1000) * 100 + item.item_no,
       480620800000000001, result.employee_id, item.item_code, item.item_name,
       CASE item.item_no
           WHEN 1 THEN result.base_salary
           WHEN 2 THEN result.position_allowance
           WHEN 3 THEN result.performance_amount
           WHEN 4 THEN result.meal_allowance
           WHEN 5 THEN result.overtime_pay
           WHEN 6 THEN result.one_time_bonus
           WHEN 7 THEN result.social_security
           WHEN 8 THEN result.housing_fund
           WHEN 9 THEN result.absence_deduction
           WHEN 10 THEN result.unpaid_leave_deduction
           WHEN 11 THEN result.one_time_deduction
           WHEN 12 THEN result.current_tax
           WHEN 13 THEN result.net_salary
       END,
       CASE
           WHEN item.item_no = 3 AND result.employee_id = 499000000000000110 THEN 'MANUAL'
           WHEN item.item_no = 6 AND result.employee_id = 499000000000000101 THEN 'MANUAL'
           WHEN item.item_no = 11 AND result.employee_id = 499000000000000124 THEN 'MANUAL'
           ELSE item.source_type
       END,
       item.formula_snapshot,
       CASE
           WHEN item.item_no = 3 AND result.employee_id = 499000000000000110 THEN '六月绩效复核补差'
           WHEN item.item_no = 6 AND result.employee_id = 499000000000000101 THEN '六月项目交付一次性奖励'
           WHEN item.item_no = 11 AND result.employee_id = 499000000000000124 THEN '六月一次性合规扣减教学样本'
           ELSE NULL
       END
FROM pc_salary_seed_result result
CROSS JOIN pc_salary_seed_item item
WHERE TRUE
ON DUPLICATE KEY UPDATE
    item_name = VALUES(item_name), amount = VALUES(amount), source_type = VALUES(source_type),
    formula_snapshot = VALUES(formula_snapshot), remark = VALUES(remark);

INSERT INTO sal_payslip (
    id, batch_id, employee_id, salary_month, gross_salary, deduction_amount,
    tax_amount, net_salary, calculation_status, anomaly_message,
    publish_status, first_read_time, is_deleted
)
SELECT 480620870000000000 + MOD(employee_id, 1000), 480620800000000001,
       employee_id, '2026-06', gross_salary, deduction_amount, current_tax, net_salary,
       'NORMAL', NULL, 'PUBLISHED',
       CASE WHEN employee_id = 499000000000000110 THEN '2026-07-11 09:00:00' ELSE NULL END,
       0
FROM pc_salary_seed_result
ON DUPLICATE KEY UPDATE
    batch_id = VALUES(batch_id), gross_salary = VALUES(gross_salary),
    deduction_amount = VALUES(deduction_amount), tax_amount = VALUES(tax_amount),
    net_salary = VALUES(net_salary), calculation_status = VALUES(calculation_status),
    anomaly_message = NULL, publish_status = 'PUBLISHED', is_deleted = 0;

INSERT INTO sal_salary_calculation_attempt (
    id, batch_id, attempt_no, trigger_type, status, failure_type,
    error_code, error_message, handling_remark, started_time, finished_time,
    operator_id
) VALUES
    (480620880000000001, 480620800000000001, 1, 'MANUAL', 'SUCCEEDED', NULL,
     NULL, NULL, '六月完整演示批次计算成功', '2026-06-30 23:49:00',
     '2026-06-30 23:50:00', 0)
ON DUPLICATE KEY UPDATE
    status = 'SUCCEEDED', failure_type = NULL, error_code = NULL, error_message = NULL,
    handling_remark = VALUES(handling_remark), started_time = VALUES(started_time),
    finished_time = VALUES(finished_time), operator_id = 0;

-- Preserve any later (for example July) live accumulation already present in the test database.
INSERT IGNORE INTO sal_tax_accumulation (
    id, employee_id, tax_year, accumulated_income, accumulated_deduction,
    accumulated_special_deduction, accumulated_taxable_income,
    accumulated_tax, accumulated_paid_tax, version
)
SELECT 480620890000000000 + MOD(employee_id, 1000), employee_id, 2026,
       prior_accumulated_income + gross_salary, 30000.00,
       (social_security + housing_fund) * 6, after_taxable_income,
       after_accumulated_tax, after_accumulated_tax, 0
FROM pc_salary_seed_result;

INSERT INTO sal_tax_accumulation_contribution (
    id, batch_id, employee_id, tax_year,
    before_accumulated_income, before_accumulated_deduction,
    before_accumulated_special_deduction, before_accumulated_taxable_income,
    before_accumulated_tax, before_accumulated_paid_tax,
    after_accumulated_income, after_accumulated_deduction,
    after_accumulated_special_deduction, after_accumulated_taxable_income,
    after_accumulated_tax, after_accumulated_paid_tax
)
SELECT 480620900000000000 + MOD(employee_id, 1000), 480620800000000001,
       employee_id, 2026, prior_accumulated_income, 25000.00,
       (social_security + housing_fund) * 5, prior_taxable_income,
       prior_paid_tax, prior_paid_tax,
       prior_accumulated_income + gross_salary, 30000.00,
       (social_security + housing_fund) * 6, after_taxable_income,
       after_accumulated_tax, after_accumulated_tax
FROM pc_salary_seed_result
ON DUPLICATE KEY UPDATE
    before_accumulated_income = VALUES(before_accumulated_income),
    before_accumulated_deduction = VALUES(before_accumulated_deduction),
    before_accumulated_special_deduction = VALUES(before_accumulated_special_deduction),
    before_accumulated_taxable_income = VALUES(before_accumulated_taxable_income),
    before_accumulated_tax = VALUES(before_accumulated_tax),
    before_accumulated_paid_tax = VALUES(before_accumulated_paid_tax),
    after_accumulated_income = VALUES(after_accumulated_income),
    after_accumulated_deduction = VALUES(after_accumulated_deduction),
    after_accumulated_special_deduction = VALUES(after_accumulated_special_deduction),
    after_accumulated_taxable_income = VALUES(after_accumulated_taxable_income),
    after_accumulated_tax = VALUES(after_accumulated_tax),
    after_accumulated_paid_tax = VALUES(after_accumulated_paid_tax);

UPDATE sal_salary_batch batch
JOIN (
    SELECT batch_id, SUM(gross_salary) total_gross, SUM(deduction_amount) total_deduction,
           SUM(tax_amount) total_tax, SUM(net_salary) total_net
    FROM sal_payslip
    WHERE batch_id = 480620800000000001 AND is_deleted = 0
    GROUP BY batch_id
) totals ON totals.batch_id = batch.id
SET batch.total_gross_salary = totals.total_gross,
    batch.total_deduction = totals.total_deduction,
    batch.total_tax = totals.total_tax,
    batch.total_net_salary = totals.total_net,
    batch.status = 'LOCKED',
    batch.version = 1
WHERE batch.id = 480620800000000001;

DROP TEMPORARY TABLE pc_salary_seed_result;
DROP TEMPORARY TABLE pc_salary_seed_item;
DROP TEMPORARY TABLE pc_salary_seed_tax;
DROP TEMPORARY TABLE pc_salary_seed_tax_base;
DROP TEMPORARY TABLE pc_salary_seed_amount;
DROP TEMPORARY TABLE pc_salary_june_employee;
