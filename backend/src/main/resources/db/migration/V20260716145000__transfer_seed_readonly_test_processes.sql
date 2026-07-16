-- Read-only test cases. All processes stay in DRAFT and do not create approval, effect, outbox or idempotency records.
-- Requires the organization, salary and employee seed migrations to have completed.

INSERT INTO transfer_process (id, process_no, employee_id, transfer_type, status, effect_status, apply_reason, applicant_id, effective_date, version, creator_id, updater_id)
VALUES
    (410000000000000001, 'ONB-TEST-202501-001', NULL, 'ONBOARDING', 0, 'NOT_STARTED', '测试用入职草稿，供表单和详情展示验证。', 390000000000010102, '2026-08-03', 0, 0, 0),
    (410000000000000002, 'REG-TEST-202501-001', 390000000000020113, 'REGULARIZATION', 0, 'NOT_STARTED', '测试用转正草稿，供待转正列表和审批前检查验证。', 390000000000010102, '2026-08-03', 0, 0, 0),
    (410000000000000003, 'TRF-TEST-202501-001', 390000000000020116, 'TRANSFER', 0, 'NOT_STARTED', '测试用调岗草稿，验证组织和岗位快照。', 390000000000010102, '2026-08-10', 0, 0, 0),
    (410000000000000004, 'RES-TEST-202501-001', 390000000000020120, 'RESIGNATION', 0, 'NOT_STARTED', '测试用离职草稿，验证离职表单与详情。', 390000000000010102, '2026-08-21', 0, 0, 0)
ON DUPLICATE KEY UPDATE apply_reason = VALUES(apply_reason), status = 0, effect_status = 'NOT_STARTED', is_deleted = 0, updater_id = 0;

INSERT INTO transfer_onboarding (id, process_id, name, gender, phone, email, id_card, expected_hire_date, department_id, position_id, job_level, hire_type, probation_months, probation_ratio, direct_report_id, contract_type, contract_expire_date, salary_account_id, base_salary, position_allowance, performance_base, social_security_base, social_security_rate, housing_fund_base, housing_fund_rate, work_location)
VALUES (410000000000000011, 410000000000000001, '季晓岚', 2, '13800001201', 'jixiaolan@flowora.test', '', '2026-08-03', 310000000000000003, 313000000000000014, 'P2', 1, 3, 0.8000, 390000000000020104, 1, '2029-08-02', 380000000000000001, 14000.00, 0, 2800.00, 14000.00, 0.105000, 14000.00, 0.070000, '上海')
ON DUPLICATE KEY UPDATE expected_hire_date = VALUES(expected_hire_date), department_id = VALUES(department_id), position_id = VALUES(position_id), salary_account_id = VALUES(salary_account_id), base_salary = VALUES(base_salary);

INSERT INTO transfer_regularization (id, process_id, employee_id, probation_start_date, probation_end_date, performance_evaluation, result_type)
VALUES (410000000000000012, 410000000000000002, 390000000000020113, '2025-01-06', '2025-04-05', '测试草稿：完成核心前端模块交付并通过代码审查。', 1)
ON DUPLICATE KEY UPDATE performance_evaluation = VALUES(performance_evaluation), result_type = VALUES(result_type);

INSERT INTO transfer_transfer (id, process_id, employee_id, old_dept_id, new_dept_id, old_position_id, new_position_id, old_job_level, new_job_level, old_report_id, new_report_id, expected_relation_version, salary_adjustment, transfer_reason)
VALUES (410000000000000013, 410000000000000003, 390000000000020116, 310000000000000004, 310000000000000003, 313000000000000016, 313000000000000014, 'P3', 'P3', 390000000000020110, 390000000000020104, 0, 0, '测试草稿：支持前端项目阶段性人力调整。')
ON DUPLICATE KEY UPDATE new_dept_id = VALUES(new_dept_id), new_position_id = VALUES(new_position_id), new_report_id = VALUES(new_report_id), transfer_reason = VALUES(transfer_reason);

INSERT INTO transfer_resignation (id, process_id, employee_id, resign_date, resign_reason, resign_type, detail_reason, handover_person_id, handover_note, effective_department_id)
VALUES (410000000000000014, 410000000000000004, 390000000000020120, '2026-08-21', 'PERSONAL', 'VOLUNTARY', '测试草稿：验证离职申请字段。', 390000000000020111, '完成测试用例、缺陷清单与交接文档。', 310000000000000007)
ON DUPLICATE KEY UPDATE resign_date = VALUES(resign_date), handover_person_id = VALUES(handover_person_id), handover_note = VALUES(handover_note), effective_department_id = VALUES(effective_department_id);
