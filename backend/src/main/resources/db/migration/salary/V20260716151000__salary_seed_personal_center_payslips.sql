INSERT INTO sal_salary_item (
    id, account_id, item_code, item_name, item_type, formula_expression,
    default_amount, is_editable, sort_order, status, is_deleted
) VALUES
    (380000000000000101, 380000000000000001, 'BASE_SALARY', '基本工资', 'EARNING', 'BASE_SALARY', NULL, 0, 10, 'ENABLED', 0),
    (380000000000000102, 380000000000000001, 'PERFORMANCE_BONUS', '绩效奖金', 'EARNING', 'PERFORMANCE_BONUS', NULL, 0, 20, 'ENABLED', 0),
    (380000000000000103, 380000000000000001, 'SOCIAL_SECURITY', '社保扣款', 'DEDUCTION', 'SOCIAL_SECURITY', NULL, 0, 30, 'ENABLED', 0),
    (380000000000000104, 380000000000000001, 'HOUSING_FUND', '公积金扣款', 'DEDUCTION', 'HOUSING_FUND', NULL, 0, 40, 'ENABLED', 0),
    (380000000000000105, 380000000000000001, 'PERSONAL_TAX', '个人所得税', 'TAX', NULL, NULL, 0, 50, 'ENABLED', 0),
    (380000000000000106, 380000000000000001, 'NET_SALARY', '实发工资', 'NET', NULL, NULL, 0, 60, 'ENABLED', 0);

INSERT INTO sal_salary_batch (
    id, salary_month, batch_name, business_code, request_id, employee_scope, status,
    total_gross_salary, total_deduction, total_tax, total_net_salary, creator_id,
    calculate_time, submit_time, approve_time, publish_time, paid_time, paid_operator_id,
    payment_reference, version, is_deleted
)
SELECT
    380000000000000201, '2026-07', '2026年7月测试工资', 'TEST_SALARY_202607',
    'seed-personal-center-payslips-202607', '全组织测试数据', 'PAID',
    COALESCE(SUM(info.base_salary + info.position_allowance + info.performance_base), 0),
    COALESCE(SUM(info.social_security_base * info.social_security_rate
        + info.housing_fund_base * info.housing_fund_rate), 0),
    0,
    COALESCE(SUM(info.base_salary + info.position_allowance + info.performance_base
        - info.social_security_base * info.social_security_rate
        - info.housing_fund_base * info.housing_fund_rate), 0),
    0, '2026-07-01 09:00:00', '2026-07-02 09:00:00', '2026-07-03 09:00:00',
    '2026-07-03 10:00:00', '2026-07-10 10:00:00', 0, 'TEST-PAY-20260710', 0, 0
FROM employee employee
JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_batch_member (id, batch_id, employee_id)
SELECT 380000000000001000 + MOD(employee.id, 1000), 380000000000000201, employee.id
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_profile_snapshot (
    id, batch_id, employee_id, account_id, base_salary, position_allowance, performance_base,
    probation_ratio, social_security_base, social_security_rate, housing_fund_base,
    housing_fund_rate, effective_start_date, effective_end_date
)
SELECT
    380000000000002000 + MOD(employee.id, 1000), 380000000000000201, employee.id,
    info.salary_account_id, info.base_salary, info.position_allowance, info.performance_base,
    info.probation_ratio, info.social_security_base, info.social_security_rate,
    info.housing_fund_base, info.housing_fund_rate, info.effective_start_date, info.effective_end_date
FROM employee employee
JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 1, 380000000000000201,
       employee.id, 'BASE_SALARY', '基本工资', info.base_salary, 'FORMULA', 'BASE_SALARY'
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 2, 380000000000000201,
       employee.id, 'PERFORMANCE_BONUS', '绩效奖金', info.performance_base, 'FORMULA', 'PERFORMANCE_BONUS'
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 3, 380000000000000201,
       employee.id, 'SOCIAL_SECURITY', '社保扣款', info.social_security_base * info.social_security_rate,
       'FORMULA', 'SOCIAL_SECURITY'
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 4, 380000000000000201,
       employee.id, 'HOUSING_FUND', '公积金扣款', info.housing_fund_base * info.housing_fund_rate,
       'FORMULA', 'HOUSING_FUND'
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 5, 380000000000000201,
       employee.id, 'PERSONAL_TAX', '个人所得税', 0, 'TAX', NULL
FROM employee employee
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_salary_detail (
    id, batch_id, employee_id, item_code, item_name, amount, source_type, formula_snapshot
)
SELECT 380000000000010000 + MOD(employee.id, 1000) * 10 + 6, 380000000000000201,
       employee.id, 'NET_SALARY', '实发工资',
       info.base_salary + info.position_allowance + info.performance_base
       - info.social_security_base * info.social_security_rate
       - info.housing_fund_base * info.housing_fund_rate,
       'FORMULA', NULL
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;

INSERT INTO sal_payslip (
    id, batch_id, employee_id, salary_month, gross_salary, deduction_amount, tax_amount,
    net_salary, calculation_status, publish_status, is_deleted
)
SELECT
    380000000000003000 + MOD(employee.id, 1000), 380000000000000201, employee.id, '2026-07',
    info.base_salary + info.position_allowance + info.performance_base,
    info.social_security_base * info.social_security_rate + info.housing_fund_base * info.housing_fund_rate,
    0,
    info.base_salary + info.position_allowance + info.performance_base
        - info.social_security_base * info.social_security_rate
        - info.housing_fund_base * info.housing_fund_rate,
    'NORMAL', 'PUBLISHED', 0
FROM employee employee JOIN employee_salary_info info ON info.employee_id = employee.id
    AND info.is_deleted = 0 AND info.effective_end_date IS NULL
WHERE employee.is_deleted = 0 AND employee.status = 1;
