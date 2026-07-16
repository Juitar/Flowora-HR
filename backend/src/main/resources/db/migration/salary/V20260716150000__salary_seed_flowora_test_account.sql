ALTER TABLE sal_salary_account
    ADD COLUMN currency VARCHAR(10) NOT NULL DEFAULT 'CNY' AFTER description,
    ADD COLUMN pay_cycle VARCHAR(20) NOT NULL DEFAULT 'MONTHLY' AFTER currency,
    ADD COLUMN settlement_day TINYINT NOT NULL DEFAULT 10 AFTER pay_cycle;

INSERT INTO sal_salary_account (
    id,
    account_name,
    description,
    currency,
    pay_cycle,
    settlement_day,
    scope_type,
    scope_values,
    effective_date,
    status,
    is_deleted
) VALUES (
    380000000000000001,
    'Flowora 测试薪资账套',
    '全组织测试数据',
    'CNY',
    'MONTHLY',
    10,
    'DEPT',
    JSON_ARRAY(
        310000000000000001, 310000000000000002, 310000000000000003,
        310000000000000004, 310000000000000005, 310000000000000006,
        310000000000000007, 310000000000000008, 310000000000000009,
        310000000000000010, 310000000000000011, 310000000000000012,
        310000000000000013, 310000000000000014, 310000000000000015,
        310000000000000016, 310000000000000017
    ),
    '2026-07-16',
    'ENABLED',
    0
) ON DUPLICATE KEY UPDATE
    account_name = VALUES(account_name),
    description = VALUES(description),
    currency = VALUES(currency),
    pay_cycle = VALUES(pay_cycle),
    settlement_day = VALUES(settlement_day),
    scope_type = VALUES(scope_type),
    scope_values = VALUES(scope_values),
    effective_date = VALUES(effective_date),
    status = VALUES(status),
    is_deleted = 0;
