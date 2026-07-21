-- Coordinated test data for the employee module only.
-- Prerequisite: the salary module must seed sal_salary_account id 380000000000000001.
-- Authentication owns sys_user and must bind its 36 users to these employee ids.

CREATE TEMPORARY TABLE employee_test_seed (
    employee_id BIGINT NOT NULL PRIMARY KEY,
    employee_no VARCHAR(12) NOT NULL,
    employee_name VARCHAR(32) NOT NULL,
    gender TINYINT NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(128) NOT NULL,
    department_id BIGINT NOT NULL,
    position_id BIGINT NOT NULL,
    job_level VARCHAR(8) NOT NULL,
    direct_report_id BIGINT NULL,
    base_salary DECIMAL(12,2) NOT NULL
) ENGINE=MEMORY;

INSERT INTO employee_test_seed VALUES
    (390000000000020001, 'E20250001', '高文博', 1, '13800001001', 'gaowenbo@flowora.test', 310000000000000013, 313000000000000027, 'M3', 390000000000020005, 18000.00),
    (390000000000020002, 'E20250002', '周明远', 1, '13800001002', 'zhoumingyuan@flowora.test', 310000000000000002, 313000000000000012, 'M4', 390000000000020005, 32000.00),
    (390000000000020101, 'E20250101', '苏致远', 1, '13800001101', 'suzhiyuan@flowora.test', 310000000000000001, 313000000000000010, 'P5', 390000000000020005, 28000.00),
    (390000000000020102, 'E20250102', '唐婉清', 2, '13800001102', 'tangwanqing@flowora.test', 310000000000000005, 313000000000000029, 'M4', 390000000000020005, 30000.00),
    (390000000000020103, 'E20250103', '方亦诚', 1, '13800001103', 'fangyicheng@flowora.test', 310000000000000006, 313000000000000034, 'M4', 390000000000020005, 30000.00),
    (390000000000020104, 'E20250104', '陈子航', 1, '13800001104', 'chenzihang@flowora.test', 310000000000000003, 313000000000000013, 'M3', 390000000000020002, 24000.00),
    (390000000000020105, 'E20250105', '林正远', 1, '13800001105', 'linzhengyuan@flowora.test', 310000000000000001, 313000000000000011, 'M5', NULL, 50000.00),
    (390000000000020106, 'E20250106', '许安然', 2, '13800001106', 'xuanran@flowora.test', 310000000000000017, 313000000000000037, 'M3', 390000000000020103, 18000.00),
    (390000000000020107, 'E20250107', '沈知夏', 2, '13800001107', 'shenzhixia@flowora.test', 310000000000000014, 313000000000000030, 'M3', 390000000000020102, 20000.00),
    (390000000000020108, 'E20250108', '顾晓彤', 2, '13800001108', 'guxiaotong@flowora.test', 310000000000000014, 313000000000000031, 'S2', 390000000000020107, 11000.00),
    (390000000000020109, 'E20250109', '赵启明', 1, '13800001109', 'zhaoqiming@flowora.test', 310000000000000016, 313000000000000035, 'M3', 390000000000020103, 20000.00),
    (390000000000020110, 'E20250110', '王凯', 1, '13800001110', 'wangkai@flowora.test', 310000000000000004, 313000000000000015, 'M3', 390000000000020002, 24000.00),
    (390000000000020111, 'E20250111', '李泽宇', 1, '13800001111', 'liziyu@flowora.test', 310000000000000007, 313000000000000017, 'M3', 390000000000020002, 22000.00),
    (390000000000020112, 'E20250112', '宋予安', 2, '13800001112', 'songyuan@flowora.test', 310000000000000008, 313000000000000019, 'M4', 390000000000020105, 30000.00),
    (390000000000020113, 'E20250113', '陆晨曦', 1, '13800001113', 'luchenxi@flowora.test', 310000000000000003, 313000000000000014, 'P3', 390000000000020104, 16000.00),
    (390000000000020114, 'E20250114', '韩雨泽', 1, '13800001114', 'hanyuze@flowora.test', 310000000000000003, 313000000000000014, 'P2', 390000000000020104, 13000.00),
    (390000000000020115, 'E20250115', '罗子轩', 1, '13800001115', 'luozixuan@flowora.test', 310000000000000003, 313000000000000014, 'P2', 390000000000020104, 13000.00),
    (390000000000020116, 'E20250116', '吴昊然', 1, '13800001116', 'wuhaoran@flowora.test', 310000000000000004, 313000000000000016, 'P3', 390000000000020110, 16000.00),
    (390000000000020117, 'E20250117', '郑博文', 1, '13800001117', 'zhengbowen@flowora.test', 310000000000000004, 313000000000000016, 'P2', 390000000000020110, 13000.00),
    (390000000000020118, 'E20250118', '马思源', 1, '13800001118', 'masiyuan@flowora.test', 310000000000000004, 313000000000000016, 'P2', 390000000000020110, 13000.00),
    (390000000000020119, 'E20250119', '谢承宇', 1, '13800001119', 'xiechengyu@flowora.test', 310000000000000007, 313000000000000018, 'P3', 390000000000020111, 15000.00),
    (390000000000020120, 'E20250120', '蒋若航', 1, '13800001120', 'jiangruohang@flowora.test', 310000000000000007, 313000000000000018, 'P2', 390000000000020111, 13000.00),
    (390000000000020121, 'E20250121', '宁可欣', 2, '13800001121', 'ningkexin@flowora.test', 310000000000000009, 313000000000000020, 'M3', 390000000000020112, 22000.00),
    (390000000000020122, 'E20250122', '杜思远', 1, '13800001122', 'dusiyuan@flowora.test', 310000000000000009, 313000000000000021, 'P3', 390000000000020121, 16000.00),
    (390000000000020123, 'E20250123', '叶清扬', 1, '13800001123', 'yeqingyang@flowora.test', 310000000000000009, 313000000000000021, 'P2', 390000000000020121, 13000.00),
    (390000000000020124, 'E20250124', '程语桐', 2, '13800001124', 'chengyutong@flowora.test', 310000000000000010, 313000000000000022, 'M3', 390000000000020112, 22000.00),
    (390000000000020125, 'E20250125', '白若宁', 2, '13800001125', 'bairuoning@flowora.test', 310000000000000010, 313000000000000023, 'P3', 390000000000020124, 15000.00),
    (390000000000020126, 'E20250126', '蔡文静', 2, '13800001126', 'caiwenjing@flowora.test', 310000000000000010, 313000000000000023, 'P2', 390000000000020124, 13000.00),
    (390000000000020127, 'E20250127', '孙嘉佑', 1, '13800001127', 'sunjayou@flowora.test', 310000000000000011, 313000000000000024, 'M4', 390000000000020105, 28000.00),
    (390000000000020128, 'E20250128', '彭思涵', 2, '13800001128', 'pengsihan@flowora.test', 310000000000000012, 313000000000000025, 'M3', 390000000000020127, 20000.00),
    (390000000000020129, 'E20250129', '何雨晴', 2, '13800001129', 'heyuqing@flowora.test', 310000000000000012, 313000000000000026, 'P3', 390000000000020128, 14000.00),
    (390000000000020130, 'E20250130', '周奕辰', 1, '13800001130', 'zhouyichen@flowora.test', 310000000000000013, 313000000000000028, 'S2', 390000000000020001, 11000.00),
    (390000000000020131, 'E20250131', '宋婉瑜', 2, '13800001131', 'songwanyu@flowora.test', 310000000000000017, 313000000000000038, 'S2', 390000000000020106, 11000.00),
    (390000000000020132, 'E20250132', '罗欣怡', 2, '13800001132', 'luoxinyi@flowora.test', 310000000000000015, 313000000000000032, 'M3', 390000000000020102, 20000.00),
    (390000000000020133, 'E20250133', '魏子涵', 2, '13800001133', 'weizihan@flowora.test', 310000000000000015, 313000000000000033, 'P3', 390000000000020132, 15000.00),
    (390000000000020134, 'E20250134', '金浩然', 1, '13800001134', 'jinhaoran@flowora.test', 310000000000000016, 313000000000000036, 'P3', 390000000000020109, 15000.00);

INSERT INTO employee (id, employee_no, user_id, account_status, status, hire_date, hire_type, version, creator_id, updater_id)
SELECT employee_id, employee_no, NULL, 'ACTIVE', 1, '2025-01-06', 1, 0, 0, 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE employee_no = VALUES(employee_no), status = 1, resign_date = NULL, is_deleted = 0, updater_id = 0;

-- Empty encrypted fields are intentional: this migration must not write plaintext identity or bank data.
INSERT INTO employee_personal_info (id, employee_id, name, gender, phone, email, id_card, emergency_contact, emergency_phone, creator_id, updater_id)
SELECT employee_id, employee_id, employee_name, gender, phone, email, '', CONCAT(employee_name, '家属'), phone, 0, 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE name = VALUES(name), gender = VALUES(gender), phone = VALUES(phone), email = VALUES(email), is_deleted = 0, updater_id = 0;

INSERT INTO employee_work_info (id, employee_id, department_id, position_id, job_level, direct_report_id, work_location, effective_start_date, version, creator_id, updater_id)
SELECT employee_id, employee_id, department_id, position_id, job_level, direct_report_id, '上海', '2025-01-06', 0, 0, 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE department_id = VALUES(department_id), position_id = VALUES(position_id), job_level = VALUES(job_level), direct_report_id = VALUES(direct_report_id), effective_end_date = NULL, is_deleted = 0, updater_id = 0;

INSERT INTO employee_salary_info (id, employee_id, contract_type, contract_expire_date, salary_account_id, base_salary, position_allowance, performance_base, social_security_base, social_security_rate, housing_fund_base, housing_fund_rate, effective_start_date, creator_id, updater_id)
SELECT employee_id, employee_id, 1, '2028-01-05', 380000000000000001, base_salary, 0, base_salary * 0.2, base_salary, 0.105000, base_salary, 0.070000, '2025-01-06', 0, 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE salary_account_id = VALUES(salary_account_id), base_salary = VALUES(base_salary), performance_base = VALUES(performance_base), effective_end_date = NULL, is_deleted = 0, updater_id = 0;

INSERT INTO employee_contract (id, employee_id, contract_no, contract_type, start_date, end_date, sign_date, is_renewal, creator_id, updater_id)
SELECT employee_id, employee_id, CONCAT('FL-2025-', employee_no), 1, '2025-01-06', '2028-01-05', '2025-01-03', 0, 0, 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE contract_no = VALUES(contract_no), start_date = VALUES(start_date), end_date = VALUES(end_date), is_deleted = 0, updater_id = 0;

INSERT INTO employee_work_history (id, employee_id, new_dept_id, new_position_id, new_job_level, new_report_id, change_type, change_reason, effective_date, operator_id)
SELECT employee_id, employee_id, department_id, position_id, job_level, direct_report_id, 'ONBOARD', '测试数据初始入职记录', '2025-01-06', 0 FROM employee_test_seed
ON DUPLICATE KEY UPDATE new_dept_id = VALUES(new_dept_id), new_position_id = VALUES(new_position_id), new_job_level = VALUES(new_job_level), new_report_id = VALUES(new_report_id), change_reason = VALUES(change_reason);

INSERT INTO employee_change_log (id, employee_id, field_name, field_desc, new_value, change_type, operator_id, remark)
SELECT employee_id, employee_id, 'hireDate', '入职日期', '2025-01-06', 'ONBOARD', 0, '测试数据初始档案' FROM employee_test_seed
ON DUPLICATE KEY UPDATE new_value = VALUES(new_value), remark = VALUES(remark);

DROP TEMPORARY TABLE employee_test_seed;
