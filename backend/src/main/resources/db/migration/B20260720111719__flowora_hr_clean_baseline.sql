-- Flowora HR clean baseline candidate.
-- Frozen source: dev-juitar@8e532bac8a0d357e264cb925e349ee2111c93695.
-- Schema source: B20260717110000__flowora_hr_baseline.sql (DDL only).
-- Final schema deltas: V20260717173000, V20260717173001, and
-- V20260718224528 (structure only).
-- Contract seed source: the frozen baseline RBAC and notification snapshots.
-- Organization seed source: V20260714142412 with confirmed two-digit department codes.
-- Deliberately excluded: users, employees, attendance, salary, process, attachment,
-- notification message/log, audit, report, and all other business records.
-- This candidate must be reviewed and admitted to the formal migration chain
-- before it is used to initialize the shared development database.
-- Empty schemas only: existing schemas continue through V migrations and must
-- never execute this baseline as an upgrade script.

SET NAMES utf8mb4;


CREATE TABLE `ai_action_draft` (
  `id` bigint NOT NULL,
  `session_id` bigint NOT NULL,
  `message_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `action_type` varchar(50) NOT NULL,
  `target_module` varchar(50) NOT NULL,
  `business_payload` json NOT NULL,
  `risk_level` varchar(20) NOT NULL,
  `status` varchar(20) NOT NULL,
  `prefill_token_hash` char(64) DEFAULT NULL,
  `expire_time` datetime NOT NULL,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_ai_draft_user_status_expire` (`user_id`,`status`,`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `ai_call_log` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `session_id` bigint DEFAULT NULL,
  `message_id` bigint DEFAULT NULL,
  `page_route` varchar(255) DEFAULT NULL,
  `intent_type` varchar(50) DEFAULT NULL,
  `tool_code` varchar(100) DEFAULT NULL,
  `permission_result` varchar(30) DEFAULT NULL,
  `model_name` varchar(100) DEFAULT NULL,
  `tokens` int DEFAULT NULL,
  `latency_ms` int DEFAULT NULL,
  `status` varchar(30) NOT NULL,
  `result_summary` text,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_call_request` (`request_id`),
  KEY `idx_ai_call_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `ai_feedback` (
  `id` bigint NOT NULL,
  `message_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `feedback_type` varchar(20) NOT NULL,
  `reason_code` varchar(40) DEFAULT NULL,
  `comment_summary` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_feedback_user_message` (`user_id`,`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `ai_message` (
  `id` bigint NOT NULL,
  `session_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `client_message_id` varchar(64) DEFAULT NULL,
  `parent_message_id` bigint DEFAULT NULL,
  `request_id` varchar(64) DEFAULT NULL,
  `role` varchar(20) NOT NULL,
  `content_summary` text NOT NULL,
  `intent_type` varchar(50) DEFAULT NULL,
  `status` varchar(30) NOT NULL,
  `last_sequence` int NOT NULL DEFAULT '0',
  `context_snapshot` json DEFAULT NULL,
  `tool_calls` json DEFAULT NULL,
  `evidence` json DEFAULT NULL,
  `warnings` json DEFAULT NULL,
  `model_name` varchar(100) DEFAULT NULL,
  `prompt_tokens` int DEFAULT NULL,
  `completion_tokens` int DEFAULT NULL,
  `latency_ms` int DEFAULT NULL,
  `error_code` varchar(40) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_message_session_client` (`session_id`,`client_message_id`),
  KEY `idx_ai_message_session_time` (`session_id`,`create_time`),
  KEY `idx_ai_message_request` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `ai_session` (
  `id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(100) NOT NULL,
  `last_module` varchar(50) DEFAULT NULL,
  `last_page_route` varchar(255) DEFAULT NULL,
  `status` varchar(20) NOT NULL,
  `last_message_time` datetime DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_ai_session_user_status_time` (`user_id`,`status`,`last_message_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `att_annual_leave_lifecycle_consumption` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `event_type` varchar(30) NOT NULL COMMENT 'ONBOARDING_EFFECTIVE/YEAR_FIRST_EFFECTIVE/DEPARTURE_EFFECTIVE',
  `employee_id` bigint NOT NULL,
  `hire_date` date NOT NULL,
  `effective_date` date NOT NULL,
  `balance_year` int NOT NULL,
  `entitlement_hours` decimal(8,2) NOT NULL,
  `remaining_hours` decimal(8,2) NOT NULL,
  `overdraw_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `manual_salary_adjustment_required` tinyint(1) NOT NULL DEFAULT '0' COMMENT '离职重算存在超用年假时需由HR人工录入薪资调整',
  `processed_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_annual_lifecycle_event` (`event_id`),
  KEY `idx_att_annual_lifecycle_employee` (`employee_id`,`balance_year`,`processed_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工生命周期年假生效事件幂等记录';

CREATE TABLE `att_attendance_group` (
  `id` bigint NOT NULL,
  `group_name` varchar(100) NOT NULL,
  `work_type` varchar(30) NOT NULL COMMENT 'FIXED/FLEXIBLE/FIELD',
  `work_start_time` time DEFAULT NULL,
  `work_end_time` time DEFAULT NULL,
  `checkin_start_time` time DEFAULT NULL,
  `checkout_end_time` time DEFAULT NULL,
  `flexible_minutes` int DEFAULT NULL,
  `late_threshold_minutes` int NOT NULL DEFAULT '15',
  `early_leave_threshold_minutes` int NOT NULL DEFAULT '15',
  `need_gps` tinyint NOT NULL DEFAULT '0',
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_att_group_status` (`status`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤组';

CREATE TABLE `att_callback_event_consumption` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `process_instance_id` bigint NOT NULL,
  `business_type` varchar(30) NOT NULL COMMENT 'LEAVE/OVERTIME/REPAIR',
  `business_id` bigint NOT NULL,
  `processed_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_callback_event_id` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤审批回调消费幂等记录';

CREATE TABLE `att_daily_summary` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `work_date` date NOT NULL,
  `on_duty_time` datetime DEFAULT NULL,
  `off_duty_time` datetime DEFAULT NULL,
  `late_minutes` int NOT NULL DEFAULT '0',
  `early_leave_minutes` int NOT NULL DEFAULT '0',
  `absence_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `leave_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `overtime_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `attendance_result` varchar(30) NOT NULL,
  `calc_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_work_date` (`employee_id`,`work_date`),
  KEY `idx_att_daily_date_result` (`work_date`,`attendance_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤日报';

CREATE TABLE `att_employee_shift_calendar` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `shift_date` date NOT NULL,
  `attendance_group_id` bigint NOT NULL,
  `shift_type` varchar(20) NOT NULL COMMENT 'FIXED/FLEXIBLE',
  `on_duty_time` time DEFAULT NULL,
  `off_duty_time` time DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'SCHEDULED' COMMENT 'SCHEDULED/CANCELED',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_shift_date` (`employee_id`,`shift_date`),
  KEY `idx_att_shift_group_date` (`attendance_group_id`,`shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工排班日历';

CREATE TABLE `att_group_member` (
  `id` bigint NOT NULL,
  `group_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `effective_start_date` date NOT NULL,
  `effective_end_date` date DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `active_member_identity` varchar(160) GENERATED ALWAYS AS ((case when (`is_deleted` = 0) then concat(`employee_id`,_utf8mb4':',`effective_start_date`) else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_effective` (`active_member_identity`),
  KEY `idx_att_member_group_effective` (`group_id`,`effective_start_date`,`effective_end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤组成员快照';

CREATE TABLE `att_group_point` (
  `id` bigint NOT NULL,
  `group_id` bigint NOT NULL,
  `point_name` varchar(100) NOT NULL,
  `longitude` decimal(10,6) NOT NULL,
  `latitude` decimal(10,6) NOT NULL,
  `radius_meters` int NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_att_point_group` (`group_id`,`status`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤组打卡点';

CREATE TABLE `att_group_scope` (
  `id` bigint NOT NULL,
  `group_id` bigint NOT NULL,
  `scope_type` varchar(20) NOT NULL COMMENT 'DEPARTMENT/POSITION/EMPLOYEE',
  `scope_id` bigint NOT NULL,
  `effective_start_date` date NOT NULL,
  `effective_end_date` date DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `active_scope_identity` varchar(200) GENERATED ALWAYS AS ((case when (`is_deleted` = 0) then concat(`group_id`,_utf8mb4':',`scope_type`,_utf8mb4':',`scope_id`,_utf8mb4':',`effective_start_date`) else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_scope_effective` (`active_scope_identity`),
  KEY `idx_att_scope_target` (`scope_type`,`scope_id`,`effective_start_date`,`effective_end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤组适用范围规则';

CREATE TABLE `att_leave_balance` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `leave_type` varchar(30) NOT NULL,
  `year` int NOT NULL,
  `total_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `used_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `frozen_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `remaining_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `version` int NOT NULL DEFAULT '0',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_leave_year` (`employee_id`,`leave_type`,`year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='假期余额';

CREATE TABLE `att_leave_balance_detail` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `leave_type` varchar(30) NOT NULL,
  `balance_year` int NOT NULL,
  `source_type` varchar(30) NOT NULL COMMENT 'OVERTIME/ANNUAL_INIT/MANUAL_ADJUST',
  `source_id` bigint NOT NULL,
  `grant_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `used_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `frozen_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `remaining_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `expire_time` datetime DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'VALID' COMMENT 'VALID/EXPIRED/USED_UP',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_balance_detail_source` (`employee_id`,`leave_type`,`balance_year`,`source_type`,`source_id`),
  KEY `idx_att_balance_detail_expire` (`leave_type`,`status`,`expire_time`),
  KEY `idx_att_balance_detail_employee` (`employee_id`,`leave_type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='假期余额明细';

CREATE TABLE `att_leave_request` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `leave_type` varchar(30) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `duration_hours` decimal(8,2) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `attachment_id` bigint DEFAULT NULL,
  `request_id` varchar(64) NOT NULL,
  `business_code` varchar(64) NOT NULL,
  `process_instance_id` bigint DEFAULT NULL,
  `approval_status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `submit_time` datetime DEFAULT NULL,
  `approve_time` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_leave_request_id` (`request_id`),
  UNIQUE KEY `uk_att_leave_business_code` (`business_code`),
  KEY `idx_att_leave_employee_status` (`employee_id`,`approval_status`,`start_time`),
  KEY `idx_att_leave_process` (`process_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='请假申请';

CREATE TABLE `att_monthly_lock_operation` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `employee_id` bigint NOT NULL,
  `summary_month` char(7) NOT NULL,
  `salary_batch_id` bigint NOT NULL,
  `operation_type` varchar(20) NOT NULL COMMENT 'LOCK/UNLOCK',
  `processed_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_monthly_lock_request` (`request_id`),
  KEY `idx_att_monthly_lock_target` (`employee_id`,`summary_month`,`salary_batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤月报锁定操作幂等记录';

CREATE TABLE `att_monthly_summary` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `summary_month` char(7) NOT NULL,
  `work_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `actual_work_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `late_count` int NOT NULL DEFAULT '0',
  `late_minutes` int NOT NULL DEFAULT '0',
  `early_leave_count` int NOT NULL DEFAULT '0',
  `early_leave_minutes` int NOT NULL DEFAULT '0',
  `absence_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `leave_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `paid_leave_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `unpaid_leave_days` decimal(6,2) NOT NULL DEFAULT '0.00',
  `overtime_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `comp_time_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `payable_overtime_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `status` varchar(20) NOT NULL DEFAULT 'GENERATED' COMMENT 'GENERATED/REVIEWING/CONFIRMED/LOCKED',
  `locked_by_salary_batch_id` bigint DEFAULT NULL COMMENT '持有月报锁的薪资批次 ID',
  `lock_time` datetime DEFAULT NULL,
  `reviewer_id` bigint DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_month` (`employee_id`,`summary_month`),
  KEY `idx_att_month_status` (`summary_month`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤月报';

CREATE TABLE `att_overtime_request` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `duration_hours` decimal(8,2) NOT NULL,
  `convert_type` varchar(20) NOT NULL COMMENT 'PAY/COMP_TIME',
  `reason` varchar(500) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `business_code` varchar(64) NOT NULL,
  `process_instance_id` bigint DEFAULT NULL,
  `approval_status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `submit_time` datetime DEFAULT NULL,
  `approve_time` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_overtime_request_id` (`request_id`),
  UNIQUE KEY `uk_att_overtime_business_code` (`business_code`),
  KEY `idx_att_overtime_employee_status` (`employee_id`,`approval_status`,`start_time`),
  KEY `idx_att_overtime_process` (`process_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='加班申请';

CREATE TABLE `att_record` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `work_date` date NOT NULL,
  `check_type` varchar(20) NOT NULL COMMENT 'ON_DUTY/OFF_DUTY',
  `check_time` datetime NOT NULL,
  `longitude` decimal(10,6) DEFAULT NULL,
  `latitude` decimal(10,6) DEFAULT NULL,
  `device_id` varchar(100) DEFAULT NULL,
  `status` varchar(20) NOT NULL COMMENT 'NORMAL/ABNORMAL/REPAIRED/CONFIRMED',
  `abnormal_reason` varchar(255) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_date_type` (`employee_id`,`work_date`,`check_type`,`is_deleted`),
  KEY `idx_employee_date` (`employee_id`,`work_date`),
  KEY `idx_work_date` (`work_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打卡记录';

CREATE TABLE `att_repair_request` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `work_date` date NOT NULL,
  `check_type` varchar(20) NOT NULL COMMENT 'ON_DUTY/OFF_DUTY',
  `repair_time` datetime NOT NULL,
  `repair_month` char(7) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `business_code` varchar(64) NOT NULL,
  `process_instance_id` bigint DEFAULT NULL,
  `approval_status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `submit_time` datetime DEFAULT NULL,
  `approve_time` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_repair_request_id` (`request_id`),
  UNIQUE KEY `uk_att_repair_business_code` (`business_code`),
  KEY `idx_repair_employee_month` (`employee_id`,`repair_month`,`is_deleted`),
  KEY `idx_att_repair_process` (`process_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='补卡申请';

CREATE TABLE `att_summary_recalc_pending` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `business_type` varchar(30) NOT NULL COMMENT 'LEAVE/OVERTIME/REPAIR',
  `business_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `summary_month` char(7) NOT NULL,
  `affected_start_date` date NOT NULL,
  `affected_end_date` date NOT NULL,
  `reason` varchar(500) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RESOLVED',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `resolved_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_att_recalc_pending_event_month` (`event_id`,`summary_month`),
  KEY `idx_att_recalc_pending_month_status` (`employee_id`,`summary_month`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='锁定月报的待重算事项';

CREATE TABLE `att_work_calendar` (
  `id` bigint NOT NULL,
  `calendar_date` date NOT NULL,
  `day_type` varchar(20) NOT NULL COMMENT 'WORKDAY/REST_DAY/HOLIDAY',
  `holiday_name` varchar(100) DEFAULT NULL,
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_calendar_date` (`calendar_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公司工作日历';

CREATE TABLE `department` (
  `id` bigint NOT NULL,
  `name` varchar(64) NOT NULL,
  `code` char(2) NOT NULL,
  `parent_id` bigint DEFAULT NULL,
  `dept_path` varchar(256) DEFAULT NULL,
  `level` tinyint NOT NULL DEFAULT '1',
  `manager_id` bigint DEFAULT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `description` varchar(256) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_department_code` (`code`),
  KEY `idx_department_parent_id` (`parent_id`),
  KEY `idx_department_dept_path` (`dept_path`),
  KEY `idx_department_level` (`level`),
  KEY `idx_department_is_deleted` (`is_deleted`),
  CONSTRAINT `ck_department_level` CHECK ((`level` between 1 and 5)),
  CONSTRAINT `ck_department_code_two_digits` CHECK ((`code` regexp _utf8mb4'^[0-9]{2}$'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门表';

CREATE TABLE `employee` (
  `id` bigint NOT NULL,
  `employee_no` varchar(12) NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `account_status` varchar(32) NOT NULL DEFAULT 'NOT_OPENED',
  `status` tinyint NOT NULL DEFAULT '1',
  `hire_date` date NOT NULL,
  `hire_type` tinyint NOT NULL,
  `resign_date` date DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_user` (`user_id`),
  KEY `idx_employee_no` (`employee_no`),
  KEY `idx_employee_status` (`status`),
  KEY `idx_employee_hire_date` (`hire_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee master';

CREATE TABLE `employee_change_log` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `field_name` varchar(64) NOT NULL,
  `field_desc` varchar(64) DEFAULT NULL,
  `old_value` varchar(512) DEFAULT NULL,
  `new_value` varchar(512) DEFAULT NULL,
  `change_type` varchar(32) NOT NULL,
  `operator_id` bigint DEFAULT NULL,
  `remark` varchar(256) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_employee_change` (`employee_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee field change log';

CREATE TABLE `employee_command_record` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `command_type` varchar(32) NOT NULL,
  `process_id` varchar(64) DEFAULT NULL,
  `change_type` varchar(32) DEFAULT NULL,
  `employee_id` bigint DEFAULT NULL,
  `status` varchar(16) NOT NULL,
  `result_json` json DEFAULT NULL,
  `error_code` int DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_command_request` (`request_id`),
  UNIQUE KEY `uk_employee_command_process` (`process_id`,`change_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee command idempotency';

CREATE TABLE `employee_contract` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `contract_no` varchar(32) NOT NULL,
  `contract_type` tinyint NOT NULL,
  `start_date` date NOT NULL,
  `end_date` date DEFAULT NULL,
  `sign_date` date NOT NULL,
  `is_renewal` tinyint NOT NULL DEFAULT '0',
  `attachment_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_employee_contract` (`employee_id`),
  KEY `idx_employee_contract_end` (`end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee contracts';

CREATE TABLE `employee_event_outbox` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `event_type` varchar(64) NOT NULL,
  `aggregate_id` varchar(64) NOT NULL,
  `payload` json NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `published_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_outbox_event` (`event_id`),
  KEY `idx_employee_outbox_dispatch` (`status`,`next_retry_time`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee event outbox';

CREATE TABLE `employee_io_task` (
  `id` bigint NOT NULL,
  `task_id` varchar(64) NOT NULL,
  `task_type` varchar(16) NOT NULL,
  `mode` varchar(16) DEFAULT NULL,
  `status` varchar(16) NOT NULL,
  `operator_id` bigint NOT NULL,
  `request_id` varchar(64) DEFAULT NULL,
  `total_count` int NOT NULL DEFAULT '0',
  `success_count` int NOT NULL DEFAULT '0',
  `failure_count` int NOT NULL DEFAULT '0',
  `source_attachment_id` bigint DEFAULT NULL,
  `result_attachment_id` bigint DEFAULT NULL,
  `error_summary` varchar(512) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_io_task` (`task_id`),
  UNIQUE KEY `uk_employee_io_request` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee import and export tasks';

CREATE TABLE `employee_no_reservation` (
  `id` bigint NOT NULL,
  `reservation_id` varchar(64) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `employee_no` varchar(12) NOT NULL,
  `entry_year` smallint NOT NULL,
  `dept_code` char(2) NOT NULL,
  `source_type` varchar(16) NOT NULL,
  `source_id` bigint DEFAULT NULL,
  `employee_id` bigint DEFAULT NULL,
  `status` varchar(16) NOT NULL,
  `expires_at` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_no_reservation_id` (`reservation_id`),
  UNIQUE KEY `uk_employee_no_reservation_request` (`request_id`),
  KEY `idx_employee_no_reservation_expiry` (`status`,`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee number reservations';

CREATE TABLE `employee_no_reuse_pool` (
  `id` bigint NOT NULL,
  `employee_no` varchar(12) NOT NULL,
  `year` smallint NOT NULL,
  `dept_code` char(2) NOT NULL,
  `source_employee_id` bigint DEFAULT NULL,
  `used_employee_id` bigint DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '0',
  `release_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `used_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_employee_no_pool_number` (`employee_no`),
  KEY `idx_employee_no_pool_pick` (`year`,`dept_code`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Reusable employee numbers';

CREATE TABLE `employee_no_sequence` (
  `id` bigint NOT NULL,
  `year` smallint NOT NULL,
  `dept_code` char(2) NOT NULL,
  `current_seq` int NOT NULL DEFAULT '0',
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_no_year_dept` (`year`,`dept_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee number sequence';

CREATE TABLE `employee_personal_info` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `name` varchar(32) NOT NULL,
  `gender` tinyint NOT NULL,
  `phone` varchar(20) NOT NULL,
  `email` varchar(128) NOT NULL,
  `id_card` varchar(256) NOT NULL,
  `birthday` date DEFAULT NULL,
  `registered_address` varchar(256) DEFAULT NULL,
  `current_address` varchar(256) DEFAULT NULL,
  `emergency_contact` varchar(32) DEFAULT NULL,
  `emergency_phone` varchar(20) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_personal` (`employee_id`),
  KEY `idx_employee_personal_name` (`name`),
  KEY `idx_employee_personal_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee personal information';

CREATE TABLE `employee_resignation_intent` (
  `id` bigint NOT NULL,
  `intent_no` varchar(32) NOT NULL,
  `employee_id` bigint NOT NULL,
  `expected_resign_date` date DEFAULT NULL,
  `reason_type` varchar(64) NOT NULL,
  `reason_detail` varchar(512) DEFAULT NULL,
  `contact_phone` varchar(20) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '0',
  `hr_handler_id` bigint DEFAULT NULL,
  `related_process_id` bigint DEFAULT NULL,
  `hr_remark` varchar(512) DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_resignation_intent_no` (`intent_no`),
  KEY `idx_resignation_intent_employee` (`employee_id`,`status`),
  KEY `idx_resignation_intent_process` (`related_process_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee resignation intent';

CREATE TABLE `employee_salary_history` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `old_base_salary` decimal(12,2) DEFAULT NULL,
  `new_base_salary` decimal(12,2) DEFAULT NULL,
  `old_salary_account_id` bigint DEFAULT NULL,
  `new_salary_account_id` bigint DEFAULT NULL,
  `change_reason` varchar(256) DEFAULT NULL,
  `effective_date` date NOT NULL,
  `operator_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_employee_salary_history` (`employee_id`,`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee salary history';

CREATE TABLE `employee_salary_info` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `contract_type` tinyint NOT NULL,
  `contract_expire_date` date DEFAULT NULL,
  `probation_ratio` decimal(5,4) NOT NULL DEFAULT '0.8000',
  `salary_account_id` bigint NOT NULL,
  `base_salary` decimal(12,2) NOT NULL,
  `position_allowance` decimal(12,2) NOT NULL DEFAULT '0.00',
  `performance_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `social_security_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `social_security_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `housing_fund_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `housing_fund_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `bank_account` varchar(256) DEFAULT NULL,
  `bank_name` varchar(128) DEFAULT NULL,
  `effective_start_date` date NOT NULL,
  `effective_end_date` date DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_salary_start` (`employee_id`,`effective_start_date`),
  KEY `idx_employee_salary_effective` (`employee_id`,`effective_start_date`,`effective_end_date`),
  KEY `idx_employee_salary_account` (`salary_account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Current and future employee salary profiles';

CREATE TABLE `employee_work_history` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `old_dept_id` bigint DEFAULT NULL,
  `new_dept_id` bigint DEFAULT NULL,
  `old_position_id` bigint DEFAULT NULL,
  `new_position_id` bigint DEFAULT NULL,
  `old_job_level` varchar(8) DEFAULT NULL,
  `new_job_level` varchar(8) DEFAULT NULL,
  `old_report_id` bigint DEFAULT NULL,
  `new_report_id` bigint DEFAULT NULL,
  `change_type` varchar(32) NOT NULL,
  `change_reason` varchar(256) DEFAULT NULL,
  `effective_date` date NOT NULL,
  `operator_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_employee_work_history` (`employee_id`,`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee work history';

CREATE TABLE `employee_work_info` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `position_id` bigint NOT NULL,
  `job_level` varchar(8) DEFAULT NULL,
  `direct_report_id` bigint DEFAULT NULL,
  `work_location` varchar(128) DEFAULT NULL,
  `effective_start_date` date NOT NULL,
  `effective_end_date` date DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_work` (`employee_id`),
  KEY `idx_employee_work_department` (`department_id`),
  KEY `idx_employee_work_position` (`position_id`),
  KEY `idx_employee_work_report` (`direct_report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Current employee work information';

CREATE TABLE `file_attachment` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `original_name` varchar(255) NOT NULL,
  `file_ext` varchar(32) NOT NULL,
  `content_type` varchar(100) NOT NULL,
  `file_size` bigint NOT NULL,
  `bucket_name` varchar(100) NOT NULL,
  `object_key` varchar(500) NOT NULL,
  `file_hash` varchar(128) DEFAULT NULL,
  `business_type` varchar(64) DEFAULT NULL,
  `business_id` bigint DEFAULT NULL,
  `upload_user_id` bigint NOT NULL,
  `file_status` varchar(16) NOT NULL,
  `visibility` varchar(32) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_object_key` (`bucket_name`,`object_key`),
  UNIQUE KEY `uk_file_request_user` (`request_id`,`upload_user_id`),
  KEY `idx_file_business` (`business_type`,`business_id`),
  KEY `idx_file_upload_user_time` (`upload_user_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_message` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `receiver_user_id` bigint NOT NULL,
  `sender_user_id` bigint DEFAULT NULL,
  `business_type` varchar(64) NOT NULL,
  `business_id` bigint DEFAULT NULL,
  `template_code` varchar(64) NOT NULL,
  `title` varchar(200) NOT NULL,
  `content` text NOT NULL,
  `link_url` varchar(500) DEFAULT NULL,
  `priority` varchar(16) NOT NULL,
  `read_status` varchar(16) NOT NULL,
  `read_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_request_receiver_template` (`request_id`,`receiver_user_id`,`template_code`),
  KEY `idx_receiver_read_time` (`receiver_user_id`,`read_status`,`create_time`),
  KEY `idx_notification_business` (`business_type`,`business_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_send_log` (
  `id` bigint NOT NULL,
  `message_id` bigint DEFAULT NULL,
  `receiver_user_id` bigint NOT NULL,
  `channel` varchar(32) NOT NULL,
  `target_address` varchar(200) DEFAULT NULL,
  `send_status` varchar(16) NOT NULL,
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `sent_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_send_log_status_retry` (`send_status`,`next_retry_time`),
  KEY `idx_send_log_message` (`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `notification_template` (
  `id` bigint NOT NULL,
  `template_code` varchar(64) NOT NULL,
  `template_name` varchar(100) NOT NULL,
  `channel` varchar(32) NOT NULL,
  `title_template` varchar(200) NOT NULL,
  `content_template` text NOT NULL,
  `variables_schema` json DEFAULT NULL,
  `enabled` tinyint NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_template_code` (`template_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `organization_event_outbox` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `event_type` varchar(64) NOT NULL,
  `organization_version` varchar(32) NOT NULL,
  `payload` json NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `published_time` datetime DEFAULT NULL,
  `last_error` varchar(512) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_outbox_event_id` (`event_id`),
  KEY `idx_org_outbox_dispatch` (`status`,`next_retry_time`,`create_time`),
  CONSTRAINT `ck_org_outbox_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'PUBLISHED',_utf8mb4'FAILED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织架构事件Outbox';

CREATE TABLE `organization_node` (
  `id` bigint NOT NULL,
  `node_type` varchar(20) NOT NULL,
  `business_id` bigint NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ACTIVE',
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_node_business` (`node_type`,`business_id`),
  KEY `idx_org_node_status` (`node_type`,`status`,`is_deleted`),
  CONSTRAINT `ck_org_node_type` CHECK ((`node_type` in (_utf8mb4'DEPARTMENT',_utf8mb4'EMPLOYEE')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一组织节点表';

CREATE TABLE `organization_revision` (
  `id` bigint NOT NULL,
  `revision` bigint NOT NULL DEFAULT '1',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `ck_org_revision_positive` CHECK ((`revision` >= 1)),
  CONSTRAINT `ck_org_revision_singleton` CHECK ((`id` = 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织架构全局版本';

CREATE TABLE `position` (
  `id` bigint NOT NULL,
  `name` varchar(64) NOT NULL,
  `sequence` varchar(8) NOT NULL,
  `department_id` bigint DEFAULT NULL,
  `parent_position_id` bigint DEFAULT NULL,
  `level_range` varchar(32) NOT NULL,
  `default_probation` int NOT NULL DEFAULT '3',
  `description` varchar(256) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_position_sequence` (`sequence`),
  KEY `idx_position_department_id` (`department_id`),
  KEY `idx_position_parent_position_id` (`parent_position_id`),
  KEY `idx_position_is_deleted` (`is_deleted`),
  CONSTRAINT `ck_position_probation` CHECK ((`default_probation` >= 1)),
  CONSTRAINT `ck_position_sequence` CHECK ((`sequence` in (_utf8mb4'M',_utf8mb4'P',_utf8mb4'S')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='职位表';

CREATE TABLE `process_instance` (
  `id` bigint NOT NULL,
  `process_type` varchar(32) NOT NULL,
  `business_module` varchar(64) NOT NULL,
  `business_id` bigint NOT NULL,
  `business_code` varchar(128) NOT NULL,
  `business_key` varchar(128) NOT NULL,
  `title` varchar(128) NOT NULL,
  `business_summary` text,
  `callback_key` varchar(128) NOT NULL,
  `submit_round` int NOT NULL,
  `route_node_keys` varchar(512) NOT NULL,
  `applicant_user_id` bigint NOT NULL,
  `applicant_employee_id` bigint NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'RUNNING',
  `version` int NOT NULL DEFAULT '0',
  `submitted_at` datetime NOT NULL,
  `completed_at` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_business` (`process_type`,`business_key`),
  UNIQUE KEY `uk_process_business_round` (`business_module`,`business_id`,`submit_round`),
  KEY `idx_process_applicant` (`applicant_user_id`,`submitted_at`),
  KEY `idx_process_status` (`status`,`submitted_at`),
  KEY `idx_process_callback` (`callback_key`,`status`),
  CONSTRAINT `ck_process_instance_status` CHECK ((`status` in (_utf8mb4'RUNNING',_utf8mb4'APPROVED',_utf8mb4'REJECTED',_utf8mb4'CANCELLED',_utf8mb4'TERMINATED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval process instances';

CREATE TABLE `process_outbox_event` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `aggregate_type` varchar(32) NOT NULL,
  `aggregate_id` bigint NOT NULL,
  `event_type` varchar(64) NOT NULL,
  `payload_json` json NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `published_at` datetime DEFAULT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `lock_token` varchar(64) DEFAULT NULL,
  `locked_until` datetime DEFAULT NULL,
  `manual_retry_count` int NOT NULL DEFAULT '0',
  `last_manual_retry_by` bigint DEFAULT NULL,
  `last_manual_retry_at` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_outbox_event_id` (`event_id`),
  KEY `idx_process_outbox_status_retry` (`status`,`next_retry_time`,`create_time`),
  KEY `idx_process_outbox_aggregate` (`aggregate_type`,`aggregate_id`),
  KEY `idx_process_outbox_status_lock` (`status`,`locked_until`,`create_time`),
  CONSTRAINT `ck_process_outbox_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'PROCESSING',_utf8mb4'PUBLISHED',_utf8mb4'FAILED',_utf8mb4'DEAD')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval domain events awaiting reliable delivery';

CREATE TABLE `rpt_data_quality_issue` (
  `id` bigint NOT NULL,
  `summary_month` char(7) NOT NULL,
  `data_domain` varchar(30) NOT NULL COMMENT 'EMPLOYEE/ATTENDANCE/SALARY/REPORT',
  `source_type` varchar(50) NOT NULL,
  `source_id` bigint DEFAULT NULL,
  `source_identity` bigint GENERATED ALWAYS AS (ifnull(`source_id`,-(1))) STORED COMMENT '用于无单一来源问题的幂等键',
  `department_id` bigint DEFAULT NULL,
  `rule_code` varchar(64) NOT NULL,
  `severity` varchar(20) NOT NULL COMMENT 'ERROR/WARN',
  `message` varchar(500) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/RESOLVED/IGNORED',
  `ignore_reason` varchar(500) DEFAULT NULL,
  `detected_time` datetime NOT NULL,
  `resolved_time` datetime DEFAULT NULL,
  `resolver_id` bigint DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quality_issue_month_source_rule` (`summary_month`,`source_type`,`source_identity`,`rule_code`),
  KEY `idx_rpt_quality_domain_status` (`data_domain`,`status`,`severity`,`summary_month`,`is_deleted`),
  KEY `idx_rpt_quality_department` (`department_id`,`summary_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='报表数据质量问题';

CREATE TABLE `rpt_dept_monthly_summary` (
  `id` bigint NOT NULL,
  `department_id` bigint NOT NULL,
  `summary_month` char(7) NOT NULL,
  `employee_count` int NOT NULL DEFAULT '0',
  `new_employee_count` int NOT NULL DEFAULT '0',
  `leave_employee_count` int NOT NULL DEFAULT '0',
  `attendance_rate` decimal(6,4) DEFAULT NULL,
  `late_count` int NOT NULL DEFAULT '0' COMMENT '当月发生迟到的员工人数',
  `leave_request_employee_count` int NOT NULL DEFAULT '0' COMMENT '当月发生请假的员工人数',
  `early_leave_count` int NOT NULL DEFAULT '0',
  `absence_days` decimal(8,2) NOT NULL DEFAULT '0.00',
  `overtime_hours` decimal(10,2) NOT NULL DEFAULT '0.00',
  `salary_cost` decimal(14,2) DEFAULT NULL,
  `avg_salary` decimal(12,2) DEFAULT NULL,
  `quality_status` varchar(20) NOT NULL COMMENT 'VALID/DEGRADED/INVALID',
  `quality_checked_time` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_month` (`department_id`,`summary_month`),
  KEY `idx_rpt_dept_month_quality` (`summary_month`,`quality_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门月度汇总';

CREATE TABLE `rpt_export_task` (
  `id` bigint NOT NULL,
  `report_type` varchar(50) NOT NULL,
  `requester_id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `query_params` json NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `file_id` bigint DEFAULT NULL,
  `error_message` varchar(1000) DEFAULT NULL,
  `error_code` varchar(64) DEFAULT NULL,
  `start_time` datetime DEFAULT NULL,
  `finish_time` datetime DEFAULT NULL,
  `expire_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_export_request_id` (`request_id`),
  KEY `idx_rpt_export_requester` (`requester_id`,`status`,`create_time`,`is_deleted`),
  KEY `idx_rpt_export_expire` (`status`,`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='报表导出任务';

CREATE TABLE `rpt_metric_snapshot` (
  `id` bigint NOT NULL,
  `metric_code` varchar(100) NOT NULL,
  `metric_name` varchar(100) NOT NULL,
  `metric_value` decimal(16,4) DEFAULT NULL,
  `dimension_type` varchar(50) NOT NULL COMMENT 'GLOBAL/DEPARTMENT/PERSONAL',
  `dimension_id` bigint DEFAULT NULL,
  `snapshot_date` date NOT NULL,
  `quality_status` varchar(20) NOT NULL COMMENT 'VALID/DEGRADED/INVALID',
  `quality_checked_time` datetime NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rpt_metric_lookup` (`metric_code`,`dimension_type`,`dimension_id`,`snapshot_date`,`quality_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='报表指标快照';

CREATE TABLE `sal_adjustment` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `item_code` varchar(50) NOT NULL,
  `before_amount` decimal(12,2) NOT NULL,
  `after_amount` decimal(12,2) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `operator_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sal_adjustment_batch_employee` (`batch_id`,`employee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资调整记录';

CREATE TABLE `sal_batch_cancel_operation` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `batch_id` bigint NOT NULL,
  `expected_version` int NOT NULL,
  `operator_id` bigint NOT NULL,
  `reason` varchar(500) NOT NULL,
  `processed_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sal_batch_cancel_request` (`request_id`),
  KEY `idx_sal_batch_cancel_batch` (`batch_id`,`processed_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资批次撤销幂等与审计记录';

CREATE TABLE `sal_callback_event_consumption` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `process_instance_id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `processed_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sal_callback_event_id` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资审批回调消费幂等记录';

CREATE TABLE `sal_payslip` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `active_employee_id` bigint GENERATED ALWAYS AS ((case when (`is_deleted` = 0) then `employee_id` else NULL end)) STORED,
  `salary_month` char(7) NOT NULL,
  `gross_salary` decimal(12,2) NOT NULL,
  `deduction_amount` decimal(12,2) NOT NULL,
  `tax_amount` decimal(12,2) NOT NULL,
  `net_salary` decimal(12,2) NOT NULL,
  `calculation_status` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/WARN/ANOMALY',
  `anomaly_message` varchar(500) DEFAULT NULL,
  `publish_status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/READ',
  `first_read_time` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_active_employee_salary_month` (`active_employee_id`,`salary_month`),
  KEY `idx_sal_payslip_batch` (`batch_id`,`publish_status`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工资条';

CREATE TABLE `sal_salary_account` (
  `id` bigint NOT NULL,
  `account_name` varchar(100) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `currency` varchar(10) NOT NULL DEFAULT 'CNY',
  `pay_cycle` varchar(20) NOT NULL DEFAULT 'MONTHLY',
  `settlement_day` tinyint NOT NULL DEFAULT '10',
  `scope_type` varchar(30) NOT NULL COMMENT 'DEPT/POSITION/LEVEL/EMPLOYEE',
  `scope_values` json NOT NULL,
  `effective_date` date NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_sal_account_status_effective` (`status`,`effective_date`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资账套';

CREATE TABLE `sal_salary_batch` (
  `id` bigint NOT NULL,
  `salary_month` char(7) NOT NULL,
  `batch_name` varchar(100) NOT NULL,
  `business_code` varchar(64) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `employee_scope` varchar(500) NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT',
  `total_gross_salary` decimal(14,2) NOT NULL DEFAULT '0.00',
  `total_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `total_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `total_net_salary` decimal(14,2) NOT NULL DEFAULT '0.00',
  `process_instance_id` bigint DEFAULT NULL,
  `submit_round` int NOT NULL DEFAULT '0',
  `last_approval_result` varchar(20) DEFAULT NULL,
  `last_approval_reason` varchar(500) DEFAULT NULL,
  `last_approval_time` datetime DEFAULT NULL,
  `creator_id` bigint NOT NULL,
  `submitter_id` bigint DEFAULT NULL,
  `calculate_time` datetime DEFAULT NULL,
  `retry_count` int NOT NULL DEFAULT '0',
  `last_failure_type` varchar(30) DEFAULT NULL,
  `last_failure_message` varchar(500) DEFAULT NULL,
  `next_retry_time` datetime DEFAULT NULL,
  `blocked_time` datetime DEFAULT NULL,
  `submit_time` datetime DEFAULT NULL,
  `approve_time` datetime DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  `paid_time` datetime DEFAULT NULL,
  `paid_operator_id` bigint DEFAULT NULL,
  `payment_reference` varchar(128) DEFAULT NULL,
  `canceled_time` datetime DEFAULT NULL,
  `cancel_operator_id` bigint DEFAULT NULL,
  `cancel_reason` varchar(500) DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_salary_month_batch` (`salary_month`,`batch_name`),
  UNIQUE KEY `uk_sal_batch_business_code` (`business_code`),
  UNIQUE KEY `uk_sal_batch_request_id` (`request_id`),
  KEY `idx_sal_batch_month_status` (`salary_month`,`status`,`is_deleted`),
  KEY `idx_sal_batch_retry` (`status`,`next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资批次';

CREATE TABLE `sal_salary_batch_member` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sal_batch_member` (`batch_id`,`employee_id`),
  KEY `idx_sal_batch_member_employee` (`employee_id`,`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资批次员工范围快照';

CREATE TABLE `sal_salary_calculation_attempt` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `attempt_no` int NOT NULL,
  `trigger_type` varchar(20) NOT NULL COMMENT 'MANUAL/AUTO',
  `status` varchar(20) NOT NULL COMMENT 'RUNNING/SUCCEEDED/FAILED',
  `failure_type` varchar(30) DEFAULT NULL COMMENT 'TECHNICAL/BUSINESS',
  `error_code` varchar(64) DEFAULT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `handling_remark` varchar(500) DEFAULT NULL,
  `started_time` datetime NOT NULL,
  `finished_time` datetime DEFAULT NULL,
  `operator_id` bigint DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_attempt_no` (`batch_id`,`attempt_no`),
  KEY `idx_sal_attempt_status` (`batch_id`,`status`,`started_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='算薪尝试记录';

CREATE TABLE `sal_salary_detail` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `item_code` varchar(50) NOT NULL,
  `item_name` varchar(100) NOT NULL,
  `amount` decimal(12,2) NOT NULL,
  `source_type` varchar(30) NOT NULL COMMENT 'FIXED/FORMULA/MANUAL/ATTENDANCE/TAX',
  `formula_snapshot` varchar(1000) DEFAULT NULL,
  `remark` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_employee_item` (`batch_id`,`employee_id`,`item_code`),
  KEY `idx_sal_detail_employee` (`employee_id`,`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资明细';

CREATE TABLE `sal_salary_item` (
  `id` bigint NOT NULL,
  `account_id` bigint NOT NULL,
  `item_code` varchar(50) NOT NULL,
  `item_name` varchar(100) NOT NULL,
  `item_type` varchar(30) NOT NULL COMMENT 'EARNING/DEDUCTION/TAX/NET',
  `formula_expression` varchar(1000) DEFAULT NULL,
  `default_amount` decimal(12,2) DEFAULT NULL,
  `is_editable` tinyint NOT NULL DEFAULT '0',
  `sort_order` int NOT NULL,
  `status` varchar(20) NOT NULL DEFAULT 'ENABLED',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `system_item_type` varchar(30) GENERATED ALWAYS AS ((case when ((`item_type` in (_utf8mb4'TAX',_utf8mb4'NET')) and (`is_deleted` = 0)) then `item_type` else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account_item_code` (`account_id`,`item_code`),
  UNIQUE KEY `uk_account_system_item_type` (`account_id`,`system_item_type`),
  KEY `idx_sal_item_account_order` (`account_id`,`sort_order`,`status`,`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资项';

CREATE TABLE `sal_salary_profile_snapshot` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `account_id` bigint NOT NULL,
  `base_salary` decimal(12,2) NOT NULL,
  `position_allowance` decimal(12,2) NOT NULL DEFAULT '0.00',
  `performance_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `probation_ratio` decimal(5,4) NOT NULL DEFAULT '1.0000',
  `social_security_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `social_security_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `housing_fund_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `housing_fund_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `effective_start_date` date NOT NULL,
  `effective_end_date` date DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sal_profile_snapshot_batch_employee` (`batch_id`,`employee_id`),
  KEY `idx_sal_profile_snapshot_account` (`account_id`,`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='算薪使用的员工薪资档案取值快照';

CREATE TABLE `sal_tax_accumulation` (
  `id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `tax_year` int NOT NULL,
  `accumulated_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `accumulated_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `accumulated_special_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `accumulated_taxable_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `accumulated_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `accumulated_paid_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `version` int NOT NULL DEFAULT '0',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_tax_year` (`employee_id`,`tax_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='个税累计';

CREATE TABLE `sal_tax_accumulation_contribution` (
  `id` bigint NOT NULL,
  `batch_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `tax_year` int NOT NULL,
  `before_accumulated_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `before_accumulated_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `before_accumulated_special_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `before_accumulated_taxable_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `before_accumulated_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `before_accumulated_paid_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_special_deduction` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_taxable_income` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `after_accumulated_paid_tax` decimal(14,2) NOT NULL DEFAULT '0.00',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sal_tax_contribution_batch_employee` (`batch_id`,`employee_id`),
  KEY `idx_sal_tax_contribution_employee_year` (`employee_id`,`tax_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='薪资批次个税累计贡献快照';

CREATE TABLE `sys_config` (
  `id` bigint NOT NULL,
  `config_key` varchar(100) NOT NULL,
  `config_value` varchar(1000) NOT NULL,
  `config_name` varchar(100) NOT NULL,
  `config_group` varchar(64) NOT NULL,
  `value_type` varchar(32) NOT NULL,
  `editable` tinyint NOT NULL DEFAULT '1',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_dict_item` (
  `id` bigint NOT NULL,
  `dict_type_id` bigint NOT NULL,
  `item_label` varchar(100) NOT NULL,
  `item_value` varchar(100) NOT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `enabled` tinyint NOT NULL DEFAULT '1',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_item_type_value` (`dict_type_id`,`item_value`),
  KEY `idx_dict_item_type` (`dict_type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_dict_type` (
  `id` bigint NOT NULL,
  `dict_code` varchar(64) NOT NULL,
  `dict_name` varchar(100) NOT NULL,
  `enabled` tinyint NOT NULL DEFAULT '1',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_dict_type_code` (`dict_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_job` (
  `id` bigint NOT NULL,
  `job_code` varchar(100) NOT NULL,
  `job_name` varchar(100) NOT NULL,
  `cron_expression` varchar(100) NOT NULL,
  `bean_name` varchar(100) NOT NULL,
  `enabled` tinyint NOT NULL DEFAULT '1',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_job_code` (`job_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_job_log` (
  `id` bigint NOT NULL,
  `job_id` bigint NOT NULL,
  `job_code` varchar(100) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime DEFAULT NULL,
  `duration_ms` int DEFAULT NULL,
  `execute_status` varchar(16) NOT NULL,
  `error_message` varchar(1000) DEFAULT NULL,
  `trigger_type` varchar(32) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_job_log_job_time` (`job_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_login_log` (
  `id` bigint NOT NULL,
  `user_id` bigint DEFAULT NULL,
  `employee_no` varchar(32) NOT NULL,
  `login_ip` varchar(64) DEFAULT NULL,
  `user_agent` varchar(255) DEFAULT NULL,
  `login_result` varchar(32) NOT NULL,
  `fail_reason` varchar(255) DEFAULT NULL,
  `login_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_login_log_user_time` (`user_id`,`login_time`),
  KEY `idx_login_log_employee_no` (`employee_no`,`login_time`),
  KEY `idx_login_log_result` (`login_result`,`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志';

CREATE TABLE `sys_permission` (
  `id` bigint NOT NULL,
  `parent_id` bigint DEFAULT NULL,
  `permission_code` varchar(128) NOT NULL,
  `permission_name` varchar(64) NOT NULL,
  `permission_type` varchar(32) NOT NULL,
  `module_code` varchar(32) NOT NULL,
  `route_path` varchar(255) DEFAULT NULL,
  `api_url` varchar(255) DEFAULT NULL,
  `http_method` varchar(16) DEFAULT NULL,
  `component` varchar(128) DEFAULT NULL,
  `icon` varchar(64) DEFAULT NULL,
  `sort_order` int NOT NULL DEFAULT '0',
  `status` tinyint NOT NULL DEFAULT '1',
  `hidden` tinyint NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_code` (`permission_code`),
  KEY `idx_permission_parent` (`parent_id`),
  KEY `idx_permission_module_type` (`module_code`,`permission_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Menu, button and API permission resources';

CREATE TABLE `sys_role` (
  `id` bigint NOT NULL,
  `role_code` varchar(64) NOT NULL,
  `role_name` varchar(64) NOT NULL,
  `data_scope` varchar(32) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1',
  `built_in` tinyint NOT NULL DEFAULT '1',
  `sort_order` int NOT NULL DEFAULT '0',
  `permission_version` int NOT NULL DEFAULT '1',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='System built-in roles';

CREATE TABLE `sys_role_field_permission` (
  `id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  `module_code` varchar(32) NOT NULL,
  `field_code` varchar(128) NOT NULL,
  `field_name` varchar(64) NOT NULL,
  `permission_action` varchar(32) NOT NULL,
  `mask_type` varchar(32) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_field_permission` (`role_id`,`module_code`,`field_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Role field-level policies';

CREATE TABLE `sys_role_permission` (
  `id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  `permission_id` bigint NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_permission` (`role_id`,`permission_id`),
  KEY `idx_role_permission_permission` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Role permission bindings';

CREATE TABLE `sys_user` (
  `id` bigint NOT NULL,
  `employee_no` varchar(32) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `real_name` varchar(64) NOT NULL,
  `employee_id` bigint DEFAULT NULL,
  `email` varchar(128) DEFAULT NULL,
  `mobile` varchar(32) DEFAULT NULL,
  `status` varchar(32) NOT NULL DEFAULT 'ACTIVE',
  `first_login` tinyint NOT NULL DEFAULT '1',
  `failed_login_count` int NOT NULL DEFAULT '0',
  `locked_until` datetime DEFAULT NULL,
  `last_login_time` datetime DEFAULT NULL,
  `last_login_ip` varchar(64) DEFAULT NULL,
  `token_version` int NOT NULL DEFAULT '1',
  `password_update_time` datetime DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_employee_no` (`employee_no`),
  KEY `idx_sys_user_employee_id` (`employee_id`),
  KEY `idx_sys_user_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统账号';

CREATE TABLE `sys_user_preference` (
  `id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `dashboard_layout` json DEFAULT NULL,
  `notify_preferences` json DEFAULT NULL,
  `theme` varchar(32) DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_preference_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint DEFAULT NULL,
  `updater_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_user_role_role` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='User role bindings';

CREATE TABLE `system_audit_log` (
  `id` bigint NOT NULL,
  `operator_user_id` bigint NOT NULL,
  `operator_name` varchar(100) DEFAULT NULL,
  `module` varchar(64) NOT NULL,
  `operation` varchar(100) NOT NULL,
  `business_type` varchar(64) DEFAULT NULL,
  `business_id` bigint DEFAULT NULL,
  `request_id` varchar(64) DEFAULT NULL,
  `request_method` varchar(16) DEFAULT NULL,
  `request_uri` varchar(500) DEFAULT NULL,
  `client_ip` varchar(64) DEFAULT NULL,
  `user_agent` varchar(500) DEFAULT NULL,
  `old_value` json DEFAULT NULL,
  `new_value` json DEFAULT NULL,
  `operation_status` varchar(16) NOT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_audit_operator_time` (`operator_user_id`,`create_time`),
  KEY `idx_audit_business` (`business_type`,`business_id`),
  KEY `idx_audit_request` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `transfer_effect_execution` (
  `id` bigint NOT NULL,
  `process_id` bigint NOT NULL,
  `step_type` varchar(32) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `attempt_count` int NOT NULL DEFAULT '0',
  `result_json` json DEFAULT NULL,
  `error_code` varchar(32) DEFAULT NULL,
  `error_message` varchar(256) DEFAULT NULL,
  `next_retry_time` datetime DEFAULT NULL,
  `completed_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_effect_step` (`process_id`,`step_type`),
  UNIQUE KEY `uk_transfer_effect_request` (`request_id`),
  KEY `idx_transfer_effect_retry` (`status`,`next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Transfer effect steps';

CREATE TABLE `transfer_event_outbox` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `event_type` varchar(64) NOT NULL,
  `aggregate_id` varchar(64) NOT NULL,
  `payload` json NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `published_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_outbox_event` (`event_id`),
  KEY `idx_transfer_outbox_dispatch` (`status`,`next_retry_time`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Transfer event outbox';

CREATE TABLE `transfer_export_task` (
  `id` bigint NOT NULL,
  `task_id` varchar(64) NOT NULL,
  `status` varchar(16) NOT NULL,
  `operator_id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `query_json` json NOT NULL,
  `total_count` int NOT NULL DEFAULT '0',
  `attachment_id` bigint DEFAULT NULL,
  `file_name` varchar(128) DEFAULT NULL,
  `error_code` varchar(32) DEFAULT NULL,
  `error_message` varchar(256) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_export_task` (`task_id`),
  UNIQUE KEY `uk_transfer_export_request` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Transfer export task';

CREATE TABLE `transfer_no_sequence` (
  `id` bigint NOT NULL,
  `sequence_type` varchar(8) NOT NULL,
  `business_date` date NOT NULL,
  `current_seq` int NOT NULL DEFAULT '0',
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_sequence` (`sequence_type`,`business_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Transfer document number sequence';

CREATE TABLE `transfer_onboarding` (
  `id` bigint NOT NULL,
  `process_id` bigint NOT NULL,
  `name` varchar(32) NOT NULL,
  `gender` tinyint NOT NULL,
  `phone` varchar(20) NOT NULL,
  `email` varchar(128) NOT NULL,
  `id_card` varchar(256) NOT NULL,
  `expected_hire_date` date NOT NULL,
  `department_id` bigint NOT NULL,
  `position_id` bigint NOT NULL,
  `job_level` varchar(8) DEFAULT NULL,
  `hire_type` tinyint NOT NULL,
  `probation_months` int NOT NULL DEFAULT '3',
  `probation_ratio` decimal(5,4) NOT NULL DEFAULT '0.8000',
  `direct_report_id` bigint DEFAULT NULL,
  `contract_type` tinyint NOT NULL,
  `contract_expire_date` date DEFAULT NULL,
  `salary_account_id` bigint NOT NULL,
  `base_salary` decimal(12,2) NOT NULL,
  `position_allowance` decimal(12,2) NOT NULL DEFAULT '0.00',
  `performance_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `social_security_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `social_security_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `housing_fund_base` decimal(12,2) NOT NULL DEFAULT '0.00',
  `housing_fund_rate` decimal(7,6) NOT NULL DEFAULT '0.000000',
  `bank_account` varchar(256) DEFAULT NULL,
  `bank_name` varchar(128) DEFAULT NULL,
  `work_location` varchar(128) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_onboarding_process` (`process_id`),
  KEY `idx_transfer_onboarding_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Onboarding form';

CREATE TABLE `transfer_operation_record` (
  `id` bigint NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `operation_type` varchar(32) NOT NULL,
  `aggregate_id` bigint DEFAULT NULL,
  `status` varchar(16) NOT NULL,
  `result_json` json DEFAULT NULL,
  `error_code` varchar(32) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_operation_request` (`request_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Transfer command idempotency';

CREATE TABLE `transfer_process` (
  `id` bigint NOT NULL,
  `process_no` varchar(32) NOT NULL,
  `employee_id` bigint DEFAULT NULL,
  `transfer_type` varchar(32) NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0',
  `effect_status` varchar(16) NOT NULL DEFAULT 'NOT_STARTED',
  `effect_error_code` varchar(32) DEFAULT NULL,
  `effect_error_message` varchar(256) DEFAULT NULL,
  `organization_version` varchar(64) DEFAULT NULL,
  `apply_reason` varchar(512) DEFAULT NULL,
  `applicant_id` bigint NOT NULL,
  `process_instance_id` bigint DEFAULT NULL,
  `effective_date` date DEFAULT NULL,
  `actual_effective_date` datetime DEFAULT NULL,
  `reject_reason` varchar(512) DEFAULT NULL,
  `close_reason` varchar(512) DEFAULT NULL,
  `closed_time` datetime DEFAULT NULL,
  `version` int NOT NULL DEFAULT '0',
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_process_no` (`process_no`),
  KEY `idx_transfer_employee` (`employee_id`),
  KEY `idx_transfer_type_status` (`transfer_type`,`status`),
  KEY `idx_transfer_instance` (`process_instance_id`),
  KEY `idx_transfer_effective` (`transfer_type`,`status`,`effect_status`,`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Employee transfer process';

CREATE TABLE `transfer_regularization` (
  `id` bigint NOT NULL,
  `process_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `probation_start_date` date NOT NULL,
  `probation_end_date` date NOT NULL,
  `performance_evaluation` varchar(1024) NOT NULL,
  `result_type` tinyint NOT NULL,
  `extended_probation_end` date DEFAULT NULL,
  `salary_adjustment` decimal(12,2) DEFAULT NULL,
  `new_base_salary` decimal(12,2) DEFAULT NULL,
  `resignation_date` date DEFAULT NULL,
  `handover_person_id` bigint DEFAULT NULL,
  `handover_note` varchar(512) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_regularization_process` (`process_id`),
  KEY `idx_transfer_regularization_employee` (`employee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Regularization form';

CREATE TABLE `transfer_resignation` (
  `id` bigint NOT NULL,
  `process_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `resign_date` date NOT NULL,
  `resign_reason` varchar(64) NOT NULL,
  `resign_type` varchar(32) NOT NULL,
  `detail_reason` varchar(512) DEFAULT NULL,
  `handover_person_id` bigint NOT NULL,
  `handover_note` varchar(512) DEFAULT NULL,
  `effective_department_id` bigint DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_resignation_process` (`process_id`),
  KEY `idx_transfer_resignation_employee` (`employee_id`),
  KEY `idx_transfer_resignation_month` (`resign_date`,`effective_department_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Resignation form';

CREATE TABLE `transfer_transfer` (
  `id` bigint NOT NULL,
  `process_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `old_dept_id` bigint NOT NULL,
  `new_dept_id` bigint NOT NULL,
  `old_position_id` bigint NOT NULL,
  `new_position_id` bigint DEFAULT NULL,
  `old_job_level` varchar(8) DEFAULT NULL,
  `new_job_level` varchar(8) DEFAULT NULL,
  `old_report_id` bigint DEFAULT NULL,
  `new_report_id` bigint DEFAULT NULL,
  `expected_relation_version` int NOT NULL,
  `salary_adjustment` decimal(12,2) DEFAULT NULL,
  `transfer_reason` varchar(512) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_transfer_process` (`process_id`),
  KEY `idx_transfer_transfer_employee` (`employee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Job transfer form';

CREATE TABLE `organization_node_relation` (
  `id` bigint NOT NULL,
  `parent_node_id` bigint DEFAULT NULL,
  `child_node_id` bigint NOT NULL,
  `relation_type` varchar(20) NOT NULL DEFAULT 'PRIMARY',
  `sort_order` int NOT NULL DEFAULT '0',
  `node_level` tinyint NOT NULL,
  `department_level` tinyint DEFAULT NULL,
  `node_path` varchar(1024) NOT NULL,
  `effective_start_time` datetime NOT NULL,
  `effective_end_time` datetime DEFAULT NULL,
  `current_flag` tinyint NOT NULL DEFAULT '1',
  `current_child_key` bigint GENERATED ALWAYS AS ((case when (`current_flag` = 1) then `child_node_id` else NULL end)) STORED,
  `version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `creator_id` bigint NOT NULL,
  `updater_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_relation_current_child` (`current_child_key`,`relation_type`),
  KEY `idx_org_relation_parent_current_sort` (`parent_node_id`,`current_flag`,`sort_order`,`id`),
  KEY `idx_org_relation_child_effective` (`child_node_id`,`effective_start_time`,`effective_end_time`),
  KEY `idx_org_relation_node_path` (`node_path`(255)),
  CONSTRAINT `fk_org_relation_child` FOREIGN KEY (`child_node_id`) REFERENCES `organization_node` (`id`),
  CONSTRAINT `fk_org_relation_parent` FOREIGN KEY (`parent_node_id`) REFERENCES `organization_node` (`id`),
  CONSTRAINT `ck_org_relation_time` CHECK (((`effective_end_time` is null) or (`effective_end_time` >= `effective_start_time`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='组织节点当前及历史关系表';

CREATE TABLE `process_callback_event` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `instance_id` bigint NOT NULL,
  `business_module` varchar(64) NOT NULL,
  `business_id` bigint NOT NULL,
  `result` varchar(32) NOT NULL,
  `callback_key` varchar(128) NOT NULL,
  `payload_json` json NOT NULL,
  `payload_hash` char(64) NOT NULL,
  `delivery_status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `retry_count` int NOT NULL DEFAULT '0',
  `next_retry_time` datetime DEFAULT NULL,
  `last_error_code` varchar(64) DEFAULT NULL,
  `last_error` varchar(500) DEFAULT NULL,
  `consumer_name` varchar(64) DEFAULT NULL,
  `consumer_status` varchar(32) DEFAULT NULL,
  `ack_request_id` varchar(64) DEFAULT NULL,
  `acknowledged_at` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_callback_event_id` (`event_id`),
  UNIQUE KEY `uk_callback_ack_request` (`ack_request_id`),
  KEY `idx_callback_retry` (`delivery_status`,`next_retry_time`),
  KEY `idx_callback_instance` (`instance_id`),
  CONSTRAINT `fk_callback_event_instance` FOREIGN KEY (`instance_id`) REFERENCES `process_instance` (`id`),
  CONSTRAINT `ck_callback_delivery_status` CHECK ((`delivery_status` in (_utf8mb4'PENDING',_utf8mb4'SUCCESS',_utf8mb4'RETRYING',_utf8mb4'DEAD',_utf8mb4'FAILED'))),
  CONSTRAINT `ck_callback_result` CHECK ((`result` in (_utf8mb4'APPROVED',_utf8mb4'REJECTED',_utf8mb4'CANCELLED',_utf8mb4'TERMINATED')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval completion callback outbox';

CREATE TABLE `process_task` (
  `id` bigint NOT NULL,
  `instance_id` bigint NOT NULL,
  `node_key` varchar(32) NOT NULL,
  `node_name` varchar(64) NOT NULL,
  `assignee_user_id` bigint DEFAULT NULL,
  `assignee_employee_id` bigint DEFAULT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `version` int NOT NULL DEFAULT '0',
  `due_time` datetime DEFAULT NULL,
  `timeout_strategy` varchar(16) NOT NULL DEFAULT 'URGE',
  `timeout_handled_at` datetime DEFAULT NULL,
  `handled_at` datetime DEFAULT NULL,
  `comment` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_task_instance_node` (`instance_id`,`node_key`),
  KEY `idx_process_task_assignee` (`assignee_user_id`,`status`,`create_time`),
  KEY `idx_process_task_timeout` (`status`,`due_time`,`id`),
  CONSTRAINT `fk_process_task_instance` FOREIGN KEY (`instance_id`) REFERENCES `process_instance` (`id`),
  CONSTRAINT `ck_process_task_status` CHECK ((`status` in (_utf8mb4'PENDING',_utf8mb4'APPROVED',_utf8mb4'REJECTED',_utf8mb4'CANCELLED',_utf8mb4'ESCALATED'))),
  CONSTRAINT `ck_process_task_assignee_pair` CHECK (((`assignee_user_id` is null) and (`assignee_employee_id` is null)) or ((`assignee_user_id` is not null) and (`assignee_employee_id` is not null)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval tasks';

CREATE TABLE `process_callback_retry_audit` (
  `id` bigint NOT NULL,
  `event_id` varchar(64) NOT NULL,
  `request_id` varchar(64) NOT NULL,
  `retry_from_status` varchar(20) NOT NULL,
  `reason` varchar(500) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_callback_retry_request` (`request_id`),
  KEY `idx_callback_retry_event` (`event_id`,`create_time`),
  CONSTRAINT `fk_callback_retry_event` FOREIGN KEY (`event_id`) REFERENCES `process_callback_event` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval callback manual retry audit';

CREATE TABLE `process_history` (
  `id` bigint NOT NULL,
  `instance_id` bigint NOT NULL,
  `task_id` bigint DEFAULT NULL,
  `action` varchar(16) NOT NULL,
  `operator_user_id` bigint NOT NULL,
  `operator_employee_id` bigint DEFAULT NULL,
  `operator_name` varchar(64) NOT NULL,
  `comment` varchar(500) DEFAULT NULL,
  `request_id` varchar(64) NOT NULL,
  `from_status` varchar(16) DEFAULT NULL,
  `to_status` varchar(16) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_history_request` (`request_id`),
  KEY `idx_process_history_instance` (`instance_id`,`create_time`),
  KEY `idx_process_history_task_action_time` (`task_id`,`action`,`create_time`),
  CONSTRAINT `fk_process_history_instance` FOREIGN KEY (`instance_id`) REFERENCES `process_instance` (`id`),
  CONSTRAINT `fk_process_history_task` FOREIGN KEY (`task_id`) REFERENCES `process_task` (`id`),
  CONSTRAINT `ck_process_history_action` CHECK ((`action` in (_utf8mb4'SUBMIT',_utf8mb4'APPROVE',_utf8mb4'REJECT',_utf8mb4'CANCEL',_utf8mb4'URGE',_utf8mb4'ESCALATE',_utf8mb4'TIMEOUT_ESCALATE')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Approval operation history and idempotency records';

CREATE TABLE `process_task_candidate` (
  `id` bigint NOT NULL,
  `task_id` bigint NOT NULL,
  `candidate_user_id` bigint NOT NULL,
  `candidate_employee_id` bigint NOT NULL,
  `role_code` varchar(32) NOT NULL,
  `scope_type` varchar(32) NOT NULL,
  `scope_data_version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_task_candidate_user` (`task_id`,`candidate_user_id`),
  KEY `idx_process_task_candidate_user` (`candidate_user_id`,`task_id`),
  CONSTRAINT `fk_process_task_candidate_task` FOREIGN KEY (`task_id`) REFERENCES `process_task` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Role-based approval task candidates';

-- Minimal organization reference data.
INSERT IGNORE INTO department
    (id, name, code, parent_id, dept_path, level, manager_id, sort_order, description, creator_id, updater_id)
VALUES
    (310000000000000001, '总公司', '01', NULL, '/310000000000000001/', 1, NULL, 10, '公司组织根节点', 0, 0),
    (310000000000000002, '研发中心', '02', 310000000000000001, '/310000000000000001/310000000000000002/', 2, NULL, 10, NULL, 0, 0),
    (310000000000000003, '前端组', '03', 310000000000000002, '/310000000000000001/310000000000000002/310000000000000003/', 3, NULL, 10, NULL, 0, 0),
    (310000000000000004, '后端组', '04', 310000000000000002, '/310000000000000001/310000000000000002/310000000000000004/', 3, NULL, 20, NULL, 0, 0),
    (310000000000000005, '人力资源部', '05', 310000000000000001, '/310000000000000001/310000000000000005/', 2, NULL, 20, NULL, 0, 0),
    (310000000000000006, '财务部', '06', 310000000000000001, '/310000000000000001/310000000000000006/', 2, NULL, 30, NULL, 0, 0);

INSERT IGNORE INTO organization_node
    (id, node_type, business_id, status, creator_id, updater_id)
VALUES
    (311000000000000001, 'DEPARTMENT', 310000000000000001, 'ACTIVE', 0, 0),
    (311000000000000002, 'DEPARTMENT', 310000000000000002, 'ACTIVE', 0, 0),
    (311000000000000003, 'DEPARTMENT', 310000000000000003, 'ACTIVE', 0, 0),
    (311000000000000004, 'DEPARTMENT', 310000000000000004, 'ACTIVE', 0, 0),
    (311000000000000005, 'DEPARTMENT', 310000000000000005, 'ACTIVE', 0, 0),
    (311000000000000006, 'DEPARTMENT', 310000000000000006, 'ACTIVE', 0, 0);

INSERT IGNORE INTO organization_node_relation
    (id, parent_node_id, child_node_id, relation_type, sort_order, node_level, department_level, node_path,
     effective_start_time, current_flag, creator_id, updater_id)
VALUES
    (312000000000000001, NULL, 311000000000000001, 'PRIMARY', 10, 1, 1, '/311000000000000001/', '2026-01-01 00:00:00', 1, 0, 0),
    (312000000000000002, 311000000000000001, 311000000000000002, 'PRIMARY', 10, 2, 2, '/311000000000000001/311000000000000002/', '2026-01-01 00:00:00', 1, 0, 0),
    (312000000000000003, 311000000000000002, 311000000000000003, 'PRIMARY', 10, 3, 3, '/311000000000000001/311000000000000002/311000000000000003/', '2026-01-01 00:00:00', 1, 0, 0),
    (312000000000000004, 311000000000000002, 311000000000000004, 'PRIMARY', 20, 3, 3, '/311000000000000001/311000000000000002/311000000000000004/', '2026-01-01 00:00:00', 1, 0, 0),
    (312000000000000005, 311000000000000001, 311000000000000005, 'PRIMARY', 20, 2, 2, '/311000000000000001/311000000000000005/', '2026-01-01 00:00:00', 1, 0, 0),
    (312000000000000006, 311000000000000001, 311000000000000006, 'PRIMARY', 30, 2, 2, '/311000000000000001/311000000000000006/', '2026-01-01 00:00:00', 1, 0, 0);

INSERT IGNORE INTO position
    (id, name, sequence, department_id, parent_position_id, level_range, default_probation, description, creator_id, updater_id)
VALUES
    (313000000000000001, '管理岗位', 'M', NULL, NULL, 'M1-M5', 3, '全公司通用管理序列岗位', 0, 0),
    (313000000000000002, '专业岗位', 'P', NULL, NULL, 'P1-P10', 3, '全公司通用专业序列岗位', 0, 0),
    (313000000000000003, '支持岗位', 'S', NULL, NULL, 'S1-S5', 3, '全公司通用支持序列岗位', 0, 0);

-- Required organization revision singleton.
INSERT INTO `organization_revision` VALUES (1,1,'2026-07-17 20:29:31','2026-07-17 20:29:31',0,0);

-- Frozen authorization and menu contract data.
INSERT INTO `sys_role` VALUES (320000000000000001,'SYSTEM_ADMIN','系统管理员','ALL_PLATFORM','系统配置、角色权限和账号维护',1,1,10,4,0,'2026-07-17 20:29:35','2026-07-17 20:30:45',NULL,0),(320000000000000002,'HR_SPECIALIST','HR专员','ALL_EMPLOYEE','员工、组织、考勤和人事流程管理',1,1,20,4,0,'2026-07-17 20:29:35','2026-07-17 20:30:42',NULL,0),(320000000000000003,'FINANCE_SPECIALIST','财务专员','SALARY_RELATED','薪资核算与薪资报表管理',1,1,30,3,0,'2026-07-17 20:29:35','2026-07-17 20:30:45',NULL,0),(320000000000000004,'DEPARTMENT_MANAGER','部门主管','DEPT_AND_CHILD','本部门及下级数据与审批',1,1,40,3,0,'2026-07-17 20:29:35','2026-07-17 20:30:39',NULL,0),(320000000000000005,'CEO','总经理/老板','ALL_EMPLOYEE','全局业务只读与关键审批终审',1,1,50,4,0,'2026-07-17 20:29:35','2026-07-17 20:30:45',NULL,0),(320000000000000006,'EMPLOYEE','普通员工','SELF','本人信息、流程、考勤和薪资',1,1,60,4,0,'2026-07-17 20:29:35','2026-07-17 20:30:45',NULL,0);

INSERT INTO `sys_permission` VALUES (321000000000000001,NULL,'menu:dashboard','工作台','MENU','DASHBOARD','/dashboard',NULL,NULL,'dashboard/DashboardPage',NULL,10,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000002,NULL,'menu:approval','审批中心','MENU','PROCESS','/approvals',NULL,NULL,'approval/ApprovalLayout',NULL,20,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000003,NULL,'menu:system','系统管理','MENU','SYSTEM','/system',NULL,NULL,'system/SystemLayout',NULL,90,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000004,321000000000000003,'menu:system:roles','角色权限','MENU','SYSTEM','/system/roles',NULL,NULL,'permission/RoleListPage',NULL,10,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000005,NULL,'auth:user:current','读取当前用户','API','AUTH',NULL,'/api/auth/current-user','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000006,NULL,'auth:logout','退出登录','API','AUTH',NULL,'/api/auth/logout','POST',NULL,NULL,20,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000007,NULL,'sys:role:list','查看角色','API','SYSTEM',NULL,'/api/sys/roles/**','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000008,NULL,'sys:role:permission','配置角色权限','API','SYSTEM',NULL,'/api/sys/roles/*/permissions','PUT',NULL,NULL,20,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000009,NULL,'sys:user:role','分配用户角色','API','SYSTEM',NULL,'/api/sys/users/*/roles','PUT',NULL,NULL,30,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000010,NULL,'sys:permission:list','查看权限树','API','SYSTEM',NULL,'/api/sys/permissions/tree','GET',NULL,NULL,40,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000011,NULL,'sys:field-permission:update','配置字段权限','API','SYSTEM',NULL,'/api/sys/roles/*/field-permissions','PUT',NULL,NULL,50,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000012,NULL,'process:task:list','查看审批任务','API','PROCESS',NULL,'/api/process/**','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:58',NULL,NULL),(321000000000000013,NULL,'process:task:approve','审批通过','BUTTON','PROCESS',NULL,NULL,NULL,NULL,NULL,20,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000014,NULL,'process:task:reject','审批驳回','BUTTON','PROCESS',NULL,NULL,NULL,NULL,NULL,30,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000015,NULL,'process:task:urge','催办审批','BUTTON','PROCESS',NULL,NULL,NULL,NULL,NULL,40,1,0,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',NULL,NULL),(321000000000000016,NULL,'sys:user:account','维护用户账号','API','SYSTEM',NULL,'/api/sys/users/**',NULL,NULL,NULL,35,1,0,0,'2026-07-17 20:29:56','2026-07-17 20:30:16',NULL,NULL),(321000000000000017,NULL,'process:outbox:manage','管理审批可靠投递','API','PROCESS',NULL,'/api/process/outbox-events/**',NULL,NULL,NULL,50,1,0,0,'2026-07-17 20:30:02','2026-07-17 20:30:16',NULL,NULL),(321000000000000018,NULL,'process:instance:cancel','撤回审批流程','API','PROCESS',NULL,'/api/process/instances/*/cancel','POST',NULL,NULL,13,1,0,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',NULL,NULL),(321000000000000100,NULL,'emp:detail:view','查看员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/**','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000101,NULL,'emp:detail:edit','编辑员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/**','PUT',NULL,NULL,20,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000102,NULL,'emp:sensitive:view','查看员工敏感字段','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,NULL,30,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000103,NULL,'emp:sensitive:edit','编辑员工敏感字段','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,NULL,40,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000104,NULL,'emp:detail:import','导入员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/import/**','POST',NULL,NULL,50,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000105,NULL,'emp:detail:export','导出员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/export/**','POST',NULL,NULL,60,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000106,NULL,'emp:no:generate','生成员工工号','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,NULL,70,1,0,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',NULL,NULL),(321000000000000200,NULL,'emp-flow:onboarding:create','发起入职流程','API','EMP_FLOW',NULL,'/api/v1/transfers/onboarding','POST',NULL,NULL,10,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000201,NULL,'emp-flow:regularization:create','发起转正流程','API','EMP_FLOW',NULL,'/api/v1/transfers/regularization','POST',NULL,NULL,20,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000202,NULL,'emp-flow:job-transfer:create','发起调岗流程','API','EMP_FLOW',NULL,'/api/v1/transfers/transfer','POST',NULL,NULL,30,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000203,NULL,'emp-flow:resignation:create','发起正式离职','API','EMP_FLOW',NULL,'/api/v1/transfers/resignation','POST',NULL,NULL,40,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000204,NULL,'emp-flow:resignation-intent:create','提交离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents','POST',NULL,NULL,50,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000205,NULL,'emp-flow:resignation-intent:view-self','查看本人离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/my','GET',NULL,NULL,60,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000206,NULL,'emp-flow:resignation-intent:cancel','撤销本人离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/cancel','POST',NULL,NULL,70,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000207,NULL,'emp-flow:resignation-intent:view','查看离职意向列表','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/pending','GET',NULL,NULL,80,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000208,NULL,'emp-flow:resignation-intent:handle','处理离职意向','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/reject','POST',NULL,NULL,90,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:30:24',NULL,NULL),(321000000000000209,NULL,'emp-flow:resignation-intent:convert','转换正式离职','API','EMP_FLOW',NULL,'/api/v1/resignation-intents/*/convert','POST',NULL,NULL,100,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000210,NULL,'emp-flow:transfer:view','查看异动流程','API','EMP_FLOW',NULL,'/api/v1/transfers','GET',NULL,NULL,110,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000211,NULL,'emp-flow:transfer-detail:view','查看异动详情','API','EMP_FLOW',NULL,'/api/v1/transfers/*','GET',NULL,NULL,120,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000212,NULL,'emp-flow:transfer:withdraw','撤回异动流程','API','EMP_FLOW',NULL,'/api/v1/transfers/*/withdraw','POST',NULL,NULL,130,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000213,NULL,'emp-flow:transfer:confirm','确认员工入职','API','EMP_FLOW',NULL,'/api/v1/transfers/*/confirm-onboard','POST',NULL,NULL,140,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000214,NULL,'emp-flow:transfer:approve','审批异动流程','BUTTON','EMP_FLOW',NULL,NULL,NULL,NULL,NULL,150,1,0,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',NULL,NULL),(321000000000000215,NULL,'process:instance:start','内部发起审批流程','API','PROCESS',NULL,NULL,NULL,NULL,NULL,11,1,0,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',NULL,NULL),(321000000000000216,NULL,'process:instance:view','查看审批实例','API','PROCESS',NULL,'/api/process/instances/**','GET',NULL,NULL,12,1,0,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',NULL,NULL),(321000000000000300,NULL,'att:group:manage','管理考勤组','API','ATTENDANCE',NULL,'/api/attendance/groups/**',NULL,NULL,NULL,10,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000301,NULL,'att:record:checkin','员工打卡','API','ATTENDANCE',NULL,'/api/attendance/check-ins','POST',NULL,NULL,20,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000302,NULL,'att:record:view','查看考勤记录','API','ATTENDANCE',NULL,'/api/attendance/**','GET',NULL,NULL,30,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000303,NULL,'att:leave:apply','发起请假申请','API','ATTENDANCE',NULL,'/api/attendance/leaves/**',NULL,NULL,NULL,40,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000304,NULL,'att:overtime:apply','发起加班申请','API','ATTENDANCE',NULL,'/api/attendance/overtimes','POST',NULL,NULL,50,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000305,NULL,'att:repair:apply','发起补卡申请','API','ATTENDANCE',NULL,'/api/attendance/repairs','POST',NULL,NULL,60,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000306,NULL,'att:summary:review','复核考勤汇总','API','ATTENDANCE',NULL,'/api/attendance/summaries/**',NULL,NULL,NULL,70,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000307,NULL,'report:hr:view','查看 HR 概览','API','REPORT',NULL,'/api/reports/dashboard/hr','GET',NULL,NULL,80,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000308,NULL,'report:dept:view','查看部门仪表盘','API','REPORT',NULL,'/api/reports/dashboard/department','GET',NULL,NULL,90,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000309,NULL,'report:personal:view','查看个人仪表盘','API','REPORT',NULL,'/api/reports/dashboard/personal','GET',NULL,NULL,100,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000310,NULL,'report:decision:view','查看全局决策仪表盘','API','REPORT',NULL,'/api/reports/dashboard/decision','GET',NULL,NULL,110,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000311,NULL,'report:attendance:export','导出考勤报表','API','REPORT',NULL,'/api/reports/exports','POST',NULL,NULL,120,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000312,NULL,'report:salary:export','导出薪资报表','API','REPORT',NULL,'/api/reports/exports','POST',NULL,NULL,130,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000313,NULL,'report:data-quality:view','查看数据质量问题','API','REPORT',NULL,'/api/reports/data-quality/**',NULL,NULL,NULL,140,1,0,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',NULL,NULL),(321000000000000400,NULL,'profile:me:view','查看个人中心','API','PROFILE',NULL,'/api/profile/me/**','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000401,NULL,'profile:me:update','更新本人资料','API','PROFILE',NULL,'/api/profile/me/**','PUT',NULL,NULL,20,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000402,NULL,'profile:attendance:view','查看本人考勤','API','PROFILE',NULL,'/api/profile/me/attendance','GET',NULL,NULL,30,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000403,NULL,'profile:leave:view','查看本人请假','API','PROFILE',NULL,'/api/profile/me/leaves','GET',NULL,NULL,40,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000404,NULL,'profile:payslip:view','查看本人工资条','API','PROFILE',NULL,'/api/profile/me/payslips/**','GET',NULL,NULL,50,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000405,NULL,'profile:security:manage','管理本人账号安全','API','PROFILE',NULL,'/api/profile/me/security/**',NULL,NULL,NULL,60,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000406,NULL,'notify:message:view','查看本人消息','API','NOTIFICATION',NULL,'/api/notifications/messages/**','GET',NULL,NULL,70,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000407,NULL,'notify:message:read','标记本人消息已读','API','NOTIFICATION',NULL,'/api/notifications/messages/**','POST',NULL,NULL,80,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000408,NULL,'notify:template:manage','管理通知模板','API','NOTIFICATION',NULL,'/api/admin/notifications/templates/**',NULL,NULL,NULL,90,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000409,NULL,'notify:log:view','查看通知发送日志','API','NOTIFICATION',NULL,'/api/admin/notifications/send-logs/**',NULL,NULL,NULL,100,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000410,NULL,'file:upload','上传及绑定附件','API','FILE',NULL,'/api/files/**','POST',NULL,NULL,110,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000411,NULL,'file:download','下载附件','API','FILE',NULL,'/api/files/**','GET',NULL,NULL,120,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000412,NULL,'file:preview','预览附件','API','FILE',NULL,'/api/files/**/preview-url','GET',NULL,NULL,130,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000413,NULL,'file:delete','删除附件','API','FILE',NULL,'/api/files/**','DELETE',NULL,NULL,140,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000414,NULL,'file:admin:view','查看附件管理元数据','API','FILE',NULL,'/api/admin/files/**','GET',NULL,NULL,150,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000415,NULL,'ai:assistant:use','使用智能助手','API','AI',NULL,'/api/v1/ai/**',NULL,NULL,NULL,160,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000416,NULL,'ai:assistant:todo:view','查看智能待办','API','AI',NULL,'/api/v1/ai/todos','POST',NULL,NULL,170,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000417,NULL,'ai:assistant:draft:create','创建智能操作草稿','API','AI',NULL,'/api/v1/ai/action-drafts','POST',NULL,NULL,180,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000418,NULL,'ai:assistant:log:view','查看智能调用日志','API','AI',NULL,'/api/v1/ai/admin/call-logs','GET',NULL,NULL,190,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000419,NULL,'sys:param:manage','管理系统参数','API','SYSTEM',NULL,'/api/admin/system/configs/**',NULL,NULL,NULL,200,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000420,NULL,'sys:dict:manage','管理系统字典','API','SYSTEM',NULL,'/api/admin/system/dicts/**',NULL,NULL,NULL,210,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000421,NULL,'sys:audit:view','查看系统审计日志','API','SYSTEM',NULL,'/api/admin/system/audit-logs','GET',NULL,NULL,220,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000422,NULL,'sys:login-log:view','查看系统登录日志','API','SYSTEM',NULL,'/api/admin/system/login-logs','GET',NULL,NULL,230,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000423,NULL,'sys:job:manage','管理系统任务','API','SYSTEM',NULL,'/api/admin/system/jobs/**',NULL,NULL,NULL,240,1,0,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',NULL,NULL),(321000000000000500,NULL,'org:tree:view','查看组织架构','API','ORGANIZATION',NULL,'/api/v1/organization/**','GET',NULL,NULL,10,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000501,NULL,'org:dept:view','查看部门','API','ORGANIZATION',NULL,'/api/v1/departments/**','GET',NULL,NULL,20,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000502,NULL,'org:dept:manage','管理部门','API','ORGANIZATION',NULL,'/api/v1/departments/**',NULL,NULL,NULL,30,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000503,NULL,'org:department:move','移动部门','API','ORGANIZATION',NULL,'/api/v1/departments/*/move','POST',NULL,NULL,40,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000504,NULL,'org:dept:merge','合并部门','API','ORGANIZATION',NULL,'/api/v1/departments/*/merge','POST',NULL,NULL,50,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000505,NULL,'org:node:sort','调整组织排序','API','ORGANIZATION',NULL,'/api/v1/organization/nodes/sort','PUT',NULL,NULL,60,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000506,NULL,'org:position:view','查看职位','API','ORGANIZATION',NULL,'/api/v1/positions/**','GET',NULL,NULL,70,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000507,NULL,'org:position:manage','管理职位','API','ORGANIZATION',NULL,'/api/v1/positions/**',NULL,NULL,NULL,80,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000508,NULL,'org:employee:transfer','查看组织员工异动','API','ORGANIZATION',NULL,'/api/v1/organization/employees/*/transfer','GET',NULL,NULL,90,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000509,NULL,'org:menu:view','访问组织管理','BUTTON','ORGANIZATION',NULL,NULL,NULL,NULL,NULL,5,1,0,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(321000000000000520,NULL,'salary:account:manage','管理薪资账套','API','SALARY',NULL,'/api/salary/accounts/**',NULL,NULL,NULL,10,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000521,NULL,'salary:item:manage','管理薪资项','API','SALARY',NULL,'/api/salary/items/**',NULL,NULL,NULL,20,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000522,NULL,'salary:batch:create','创建薪资批次','API','SALARY',NULL,'/api/salary/batches','POST',NULL,NULL,30,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000523,NULL,'salary:batch:calculate','计算薪资批次','API','SALARY',NULL,'/api/salary/batches/*/calculate','POST',NULL,NULL,40,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000524,NULL,'salary:batch:submit','提交薪资审批','API','SALARY',NULL,'/api/salary/batches/*/submit','POST',NULL,NULL,50,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000525,NULL,'salary:batch:audit','审核薪资批次','API','SALARY',NULL,'/api/salary/batches/*','GET',NULL,NULL,60,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000526,NULL,'salary:payslip:view','查看本人工资条','API','SALARY',NULL,'/api/salary/payslips/**','GET',NULL,NULL,70,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000527,NULL,'salary:payslip:publish','发放工资条','API','SALARY',NULL,'/api/salary/batches/*/publish','POST',NULL,NULL,80,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000600,NULL,'menu:organization','组织与成员','MENU','ORGANIZATION','/organization',NULL,NULL,'organization/OrganizationPage','TeamOutlined',20,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000601,NULL,'menu:hr-flows','人事流程','MENU','EMP_FLOW','/hr/flows',NULL,NULL,'transfer/FlowListPage','FileTextOutlined',30,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000602,NULL,'menu:hr-resignation-intents','待处理离职意向','MENU','EMP_FLOW','/hr/resignation-intents',NULL,NULL,'transfer/ResignationIntentPage',NULL,31,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000603,NULL,'menu:my-resignation-intents','我的离职意向','MENU','EMP_FLOW','/me/resignation-intents',NULL,NULL,'transfer/MyResignationIntentPage',NULL,32,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000604,NULL,'menu:attendance','时间与考勤','MENU','ATTENDANCE','/attendance',NULL,NULL,'attendance/AttendancePage','CalendarOutlined',40,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000605,NULL,'menu:salary','薪酬管理','MENU','SALARY','/salary',NULL,NULL,'salary/SalaryPage','DollarOutlined',50,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000606,NULL,'menu:reports','数据洞察','MENU','REPORT','/reports',NULL,NULL,'report/ReportPage','BarChartOutlined',60,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL),(321000000000000607,NULL,'menu:profile','个人中心','MENU','PROFILE','/profile',NULL,NULL,'profile/ProfilePage','UserOutlined',70,1,0,0,'2026-07-17 20:30:24','2026-07-17 20:30:24',NULL,NULL);

INSERT INTO `sys_role_field_permission` VALUES (353000000000000001,320000000000000002,'employee.detail','bankAccount','bankAccount','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000002,320000000000000002,'employee.detail','bankName','bankName','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000003,320000000000000002,'employee.detail','baseSalary','baseSalary','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000004,320000000000000002,'employee.detail','birthday','birthday','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000005,320000000000000002,'employee.detail','contractExpireDate','contractExpireDate','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000006,320000000000000002,'employee.detail','contractType','contractType','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000007,320000000000000002,'employee.detail','currentAddress','currentAddress','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000008,320000000000000002,'employee.detail','departmentId','departmentId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000009,320000000000000002,'employee.detail','directReportId','directReportId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000010,320000000000000002,'employee.detail','email','email','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000011,320000000000000002,'employee.detail','emergencyContact','emergencyContact','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000012,320000000000000002,'employee.detail','emergencyPhone','emergencyPhone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000013,320000000000000002,'employee.detail','employeeNo','employeeNo','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000014,320000000000000002,'employee.detail','gender','gender','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000015,320000000000000002,'employee.detail','idCard','idCard','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000016,320000000000000002,'employee.detail','jobLevel','jobLevel','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000017,320000000000000002,'employee.detail','name','name','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000018,320000000000000002,'employee.detail','performanceBase','performanceBase','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000019,320000000000000002,'employee.detail','phone','phone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000020,320000000000000002,'employee.detail','positionAllowance','positionAllowance','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000021,320000000000000002,'employee.detail','positionId','positionId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000022,320000000000000002,'employee.detail','probationRatio','probationRatio','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000023,320000000000000002,'employee.detail','registeredAddress','registeredAddress','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000024,320000000000000002,'employee.detail','salaryAccountId','salaryAccountId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(353000000000000025,320000000000000002,'employee.detail','workLocation','workLocation','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000001,320000000000000006,'employee.detail.self','bankAccount','bankAccount','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000002,320000000000000006,'employee.detail.self','bankName','bankName','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000003,320000000000000006,'employee.detail.self','baseSalary','baseSalary','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000004,320000000000000006,'employee.detail.self','birthday','birthday','EDITABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:18',NULL,NULL),(354000000000000005,320000000000000006,'employee.detail.self','contractExpireDate','contractExpireDate','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000006,320000000000000006,'employee.detail.self','contractType','contractType','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000007,320000000000000006,'employee.detail.self','currentAddress','currentAddress','EDITABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:18',NULL,NULL),(354000000000000008,320000000000000006,'employee.detail.self','departmentId','departmentId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000009,320000000000000006,'employee.detail.self','directReportId','directReportId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000010,320000000000000006,'employee.detail.self','email','email','EDITABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:18',NULL,NULL),(354000000000000011,320000000000000006,'employee.detail.self','emergencyContact','emergencyContact','EDITABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:18',NULL,NULL),(354000000000000012,320000000000000006,'employee.detail.self','emergencyPhone','emergencyPhone','EDITABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:18',NULL,NULL),(354000000000000013,320000000000000006,'employee.detail.self','employeeNo','employeeNo','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000014,320000000000000006,'employee.detail.self','gender','gender','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000015,320000000000000006,'employee.detail.self','idCard','idCard','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000016,320000000000000006,'employee.detail.self','jobLevel','jobLevel','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000017,320000000000000006,'employee.detail.self','name','name','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000018,320000000000000006,'employee.detail.self','performanceBase','performanceBase','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000019,320000000000000006,'employee.detail.self','phone','phone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000020,320000000000000006,'employee.detail.self','positionAllowance','positionAllowance','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000021,320000000000000006,'employee.detail.self','positionId','positionId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000022,320000000000000006,'employee.detail.self','probationRatio','probationRatio','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000023,320000000000000006,'employee.detail.self','registeredAddress','registeredAddress','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000024,320000000000000006,'employee.detail.self','salaryAccountId','salaryAccountId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(354000000000000025,320000000000000006,'employee.detail.self','workLocation','workLocation','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000001,320000000000000004,'employee.detail','departmentId','departmentId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000002,320000000000000004,'employee.detail','directReportId','directReportId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000003,320000000000000004,'employee.detail','email','email','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000004,320000000000000004,'employee.detail','employeeNo','employeeNo','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000005,320000000000000004,'employee.detail','gender','gender','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000006,320000000000000004,'employee.detail','jobLevel','jobLevel','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000007,320000000000000004,'employee.detail','name','name','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000008,320000000000000004,'employee.detail','phone','phone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000009,320000000000000004,'employee.detail','positionId','positionId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000010,320000000000000004,'employee.detail','workLocation','workLocation','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000011,320000000000000005,'employee.detail','departmentId','departmentId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000012,320000000000000005,'employee.detail','directReportId','directReportId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000013,320000000000000005,'employee.detail','email','email','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000014,320000000000000005,'employee.detail','employeeNo','employeeNo','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000015,320000000000000005,'employee.detail','gender','gender','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000016,320000000000000005,'employee.detail','jobLevel','jobLevel','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000017,320000000000000005,'employee.detail','name','name','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000018,320000000000000005,'employee.detail','phone','phone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000019,320000000000000005,'employee.detail','positionId','positionId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(355000000000000020,320000000000000005,'employee.detail','workLocation','workLocation','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000001,320000000000000001,'employee.detail','birthday','birthday','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000002,320000000000000001,'employee.detail','contractExpireDate','contractExpireDate','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000003,320000000000000001,'employee.detail','contractType','contractType','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000004,320000000000000001,'employee.detail','currentAddress','currentAddress','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000005,320000000000000001,'employee.detail','departmentId','departmentId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000006,320000000000000001,'employee.detail','directReportId','directReportId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000007,320000000000000001,'employee.detail','email','email','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000008,320000000000000001,'employee.detail','emergencyContact','emergencyContact','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000009,320000000000000001,'employee.detail','emergencyPhone','emergencyPhone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000010,320000000000000001,'employee.detail','employeeNo','employeeNo','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000011,320000000000000001,'employee.detail','gender','gender','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000012,320000000000000001,'employee.detail','idCard','idCard','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000013,320000000000000001,'employee.detail','jobLevel','jobLevel','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000014,320000000000000001,'employee.detail','name','name','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000015,320000000000000001,'employee.detail','phone','phone','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000016,320000000000000001,'employee.detail','positionId','positionId','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000017,320000000000000001,'employee.detail','probationRatio','probationRatio','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000018,320000000000000001,'employee.detail','registeredAddress','registeredAddress','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL),(356000000000000019,320000000000000001,'employee.detail','workLocation','workLocation','READABLE',NULL,0,'2026-07-17 20:30:13','2026-07-17 20:30:13',NULL,NULL);

INSERT INTO `sys_role_permission` VALUES (331000000000000001,320000000000000001,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000002,320000000000000001,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000003,320000000000000001,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000004,320000000000000002,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000005,320000000000000002,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000006,320000000000000002,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000007,320000000000000003,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000008,320000000000000003,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000009,320000000000000003,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000010,320000000000000004,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000011,320000000000000004,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000012,320000000000000004,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000013,320000000000000005,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000014,320000000000000005,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000015,320000000000000005,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000016,320000000000000006,321000000000000001,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000017,320000000000000006,321000000000000005,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(331000000000000018,320000000000000006,321000000000000006,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000001,320000000000000001,321000000000000003,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000002,320000000000000001,321000000000000004,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000003,320000000000000001,321000000000000007,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000004,320000000000000001,321000000000000008,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000005,320000000000000001,321000000000000009,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000006,320000000000000001,321000000000000010,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000007,320000000000000001,321000000000000011,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(332000000000000016,320000000000000001,321000000000000016,0,'2026-07-17 20:29:56','2026-07-17 20:29:56',0,0),(333000000000000001,320000000000000002,321000000000000002,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000002,320000000000000002,321000000000000012,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000003,320000000000000002,321000000000000013,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000004,320000000000000002,321000000000000014,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000005,320000000000000002,321000000000000015,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000006,320000000000000004,321000000000000002,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000007,320000000000000004,321000000000000012,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000008,320000000000000004,321000000000000013,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000009,320000000000000004,321000000000000014,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(333000000000000010,320000000000000004,321000000000000015,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(334000000000000001,320000000000000006,321000000000000002,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(334000000000000002,320000000000000006,321000000000000012,0,'2026-07-17 20:29:35','2026-07-17 20:29:35',0,0),(335000000000000001,320000000000000002,321000000000000100,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000002,320000000000000002,321000000000000101,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000003,320000000000000002,321000000000000102,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000004,320000000000000002,321000000000000103,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000005,320000000000000002,321000000000000104,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000006,320000000000000002,321000000000000105,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(335000000000000007,320000000000000002,321000000000000106,0,'2026-07-17 20:29:40','2026-07-17 20:30:39',0,0),(336000000000000001,320000000000000001,321000000000000100,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',0,0),(336000000000000002,320000000000000004,321000000000000100,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',0,0),(336000000000000003,320000000000000005,321000000000000100,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',0,0),(336000000000000004,320000000000000006,321000000000000100,0,'2026-07-17 20:29:40','2026-07-17 20:29:40',0,0),(337000000000000001,320000000000000002,321000000000000200,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000002,320000000000000002,321000000000000201,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000003,320000000000000002,321000000000000202,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000004,320000000000000002,321000000000000203,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000005,320000000000000002,321000000000000204,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000006,320000000000000002,321000000000000205,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000007,320000000000000002,321000000000000206,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000008,320000000000000002,321000000000000207,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000009,320000000000000002,321000000000000208,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000010,320000000000000002,321000000000000209,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000011,320000000000000002,321000000000000210,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000012,320000000000000002,321000000000000211,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000013,320000000000000002,321000000000000212,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000014,320000000000000002,321000000000000213,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(337000000000000015,320000000000000002,321000000000000214,0,'2026-07-17 20:29:48','2026-07-17 20:30:39',0,0),(338000000000000001,320000000000000004,321000000000000210,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(338000000000000002,320000000000000004,321000000000000211,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(338000000000000003,320000000000000004,321000000000000214,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(338000000000000004,320000000000000005,321000000000000210,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(338000000000000005,320000000000000005,321000000000000211,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(338000000000000006,320000000000000005,321000000000000214,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(339000000000000001,320000000000000006,321000000000000204,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(339000000000000002,320000000000000006,321000000000000205,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(339000000000000003,320000000000000006,321000000000000206,0,'2026-07-17 20:29:48','2026-07-17 20:29:48',0,0),(340000000000000001,320000000000000006,321000000000000015,0,'2026-07-17 20:30:00','2026-07-17 20:30:00',0,0),(340000000000000002,320000000000000001,321000000000000017,0,'2026-07-17 20:30:02','2026-07-17 20:30:02',0,0),(352000000000000001,320000000000000001,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(352000000000000002,320000000000000002,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(352000000000000003,320000000000000003,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(352000000000000004,320000000000000004,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(352000000000000005,320000000000000005,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(352000000000000006,320000000000000006,321000000000000018,0,'2026-07-17 20:30:12','2026-07-17 20:30:12',0,0),(356000000000000001,320000000000000002,321000000000000300,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000002,320000000000000002,321000000000000302,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000003,320000000000000002,321000000000000306,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000004,320000000000000002,321000000000000307,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000005,320000000000000002,321000000000000311,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000006,320000000000000002,321000000000000313,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000007,320000000000000003,321000000000000312,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000008,320000000000000003,321000000000000313,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000009,320000000000000004,321000000000000302,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000010,320000000000000004,321000000000000308,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000011,320000000000000005,321000000000000302,1,'2026-07-17 20:30:17','2026-07-17 20:30:45',0,0),(356000000000000012,320000000000000005,321000000000000310,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000013,320000000000000006,321000000000000301,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000014,320000000000000006,321000000000000302,1,'2026-07-17 20:30:17','2026-07-17 20:30:45',0,0),(356000000000000015,320000000000000006,321000000000000303,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000016,320000000000000006,321000000000000304,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000017,320000000000000006,321000000000000305,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(356000000000000018,320000000000000006,321000000000000309,0,'2026-07-17 20:30:17','2026-07-17 20:30:17',0,0),(357000000000000001,320000000000000001,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(357000000000000002,320000000000000002,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(357000000000000003,320000000000000003,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(357000000000000004,320000000000000004,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(357000000000000005,320000000000000005,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(357000000000000006,320000000000000006,321000000000000216,0,'2026-07-17 20:30:16','2026-07-17 20:30:16',0,0),(358000000000000001,320000000000000001,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000002,320000000000000001,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000003,320000000000000001,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000004,320000000000000001,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000005,320000000000000001,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000006,320000000000000001,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000007,320000000000000001,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000008,320000000000000001,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000009,320000000000000001,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000010,320000000000000001,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000011,320000000000000001,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000012,320000000000000001,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000013,320000000000000001,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000014,320000000000000001,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000015,320000000000000001,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000016,320000000000000002,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000017,320000000000000002,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000018,320000000000000002,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000019,320000000000000002,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000020,320000000000000002,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000021,320000000000000002,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000022,320000000000000002,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000023,320000000000000002,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000024,320000000000000002,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000025,320000000000000002,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000026,320000000000000002,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000027,320000000000000002,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000028,320000000000000002,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000029,320000000000000002,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000030,320000000000000002,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000031,320000000000000003,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000032,320000000000000003,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000033,320000000000000003,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000034,320000000000000003,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000035,320000000000000003,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000036,320000000000000003,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000037,320000000000000003,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000038,320000000000000003,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000039,320000000000000003,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000040,320000000000000003,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000041,320000000000000003,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000042,320000000000000003,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000043,320000000000000003,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000044,320000000000000003,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000045,320000000000000003,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000046,320000000000000004,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000047,320000000000000004,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000048,320000000000000004,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000049,320000000000000004,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000050,320000000000000004,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000051,320000000000000004,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000052,320000000000000004,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000053,320000000000000004,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000054,320000000000000004,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000055,320000000000000004,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000056,320000000000000004,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000057,320000000000000004,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000058,320000000000000004,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000059,320000000000000004,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000060,320000000000000004,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000061,320000000000000005,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000062,320000000000000005,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000063,320000000000000005,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000064,320000000000000005,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000065,320000000000000005,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000066,320000000000000005,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000067,320000000000000005,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000068,320000000000000005,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000069,320000000000000005,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000070,320000000000000005,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000071,320000000000000005,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000072,320000000000000005,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000073,320000000000000005,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000074,320000000000000005,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000075,320000000000000005,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000076,320000000000000006,321000000000000400,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000077,320000000000000006,321000000000000401,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000078,320000000000000006,321000000000000402,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000079,320000000000000006,321000000000000403,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000080,320000000000000006,321000000000000404,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000081,320000000000000006,321000000000000405,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000082,320000000000000006,321000000000000406,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000083,320000000000000006,321000000000000407,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000084,320000000000000006,321000000000000410,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000085,320000000000000006,321000000000000411,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000086,320000000000000006,321000000000000412,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000087,320000000000000006,321000000000000413,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000088,320000000000000006,321000000000000415,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000089,320000000000000006,321000000000000416,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(358000000000000090,320000000000000006,321000000000000417,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000001,320000000000000001,321000000000000408,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000002,320000000000000001,321000000000000409,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000003,320000000000000001,321000000000000414,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000004,320000000000000001,321000000000000418,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000005,320000000000000001,321000000000000419,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000006,320000000000000001,321000000000000420,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000007,320000000000000001,321000000000000421,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000008,320000000000000001,321000000000000422,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(359000000000000009,320000000000000001,321000000000000423,0,'2026-07-17 20:30:21','2026-07-17 20:30:21',0,0),(360000000000000001,320000000000000001,321000000000000002,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000002,320000000000000001,321000000000000012,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000003,320000000000000001,321000000000000015,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000004,320000000000000001,321000000000000204,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000005,320000000000000001,321000000000000205,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000006,320000000000000001,321000000000000206,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000007,320000000000000001,321000000000000301,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000008,320000000000000001,321000000000000302,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000009,320000000000000001,321000000000000303,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000010,320000000000000001,321000000000000304,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000011,320000000000000001,321000000000000305,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000012,320000000000000001,321000000000000309,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000013,320000000000000001,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000014,320000000000000001,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000015,320000000000000001,321000000000000604,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000016,320000000000000001,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000017,320000000000000002,321000000000000301,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000018,320000000000000002,321000000000000303,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000019,320000000000000002,321000000000000304,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000020,320000000000000002,321000000000000305,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000021,320000000000000002,321000000000000309,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000022,320000000000000002,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000023,320000000000000002,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:39',0,0),(360000000000000024,320000000000000002,321000000000000604,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000025,320000000000000002,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000026,320000000000000003,321000000000000002,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000027,320000000000000003,321000000000000012,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000028,320000000000000003,321000000000000015,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000029,320000000000000003,321000000000000204,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000030,320000000000000003,321000000000000205,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000031,320000000000000003,321000000000000206,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000032,320000000000000003,321000000000000301,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000033,320000000000000003,321000000000000302,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000034,320000000000000003,321000000000000303,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000035,320000000000000003,321000000000000304,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000036,320000000000000003,321000000000000305,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000037,320000000000000003,321000000000000309,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000038,320000000000000003,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000039,320000000000000003,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000040,320000000000000003,321000000000000604,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000041,320000000000000003,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000042,320000000000000004,321000000000000204,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000043,320000000000000004,321000000000000205,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000044,320000000000000004,321000000000000206,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000045,320000000000000004,321000000000000301,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000046,320000000000000004,321000000000000303,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000047,320000000000000004,321000000000000304,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000048,320000000000000004,321000000000000305,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000049,320000000000000004,321000000000000309,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000050,320000000000000004,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000051,320000000000000004,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000052,320000000000000004,321000000000000604,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000053,320000000000000004,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000054,320000000000000005,321000000000000002,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000055,320000000000000005,321000000000000012,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000056,320000000000000005,321000000000000015,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000057,320000000000000005,321000000000000204,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000058,320000000000000005,321000000000000205,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000059,320000000000000005,321000000000000206,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000060,320000000000000005,321000000000000301,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000061,320000000000000005,321000000000000303,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000062,320000000000000005,321000000000000304,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000063,320000000000000005,321000000000000305,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000064,320000000000000005,321000000000000309,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000065,320000000000000005,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000066,320000000000000005,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000067,320000000000000005,321000000000000604,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000068,320000000000000005,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000069,320000000000000006,321000000000000526,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000070,320000000000000006,321000000000000603,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(360000000000000071,320000000000000006,321000000000000604,1,'2026-07-17 20:30:25','2026-07-17 20:30:45',0,0),(360000000000000072,320000000000000006,321000000000000607,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000001,320000000000000002,321000000000000600,0,'2026-07-17 20:30:25','2026-07-17 20:30:39',0,0),(361000000000000002,320000000000000002,321000000000000601,0,'2026-07-17 20:30:25','2026-07-17 20:30:39',0,0),(361000000000000003,320000000000000002,321000000000000602,0,'2026-07-17 20:30:25','2026-07-17 20:30:39',0,0),(361000000000000004,320000000000000002,321000000000000606,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000005,320000000000000003,321000000000000605,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000006,320000000000000003,321000000000000606,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000007,320000000000000004,321000000000000600,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000008,320000000000000004,321000000000000601,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000009,320000000000000004,321000000000000606,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000010,320000000000000005,321000000000000600,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000011,320000000000000005,321000000000000601,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000012,320000000000000005,321000000000000605,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(361000000000000013,320000000000000005,321000000000000606,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000001,320000000000000002,321000000000000500,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000002,320000000000000002,321000000000000501,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000003,320000000000000002,321000000000000502,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000004,320000000000000002,321000000000000503,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000005,320000000000000002,321000000000000504,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000006,320000000000000002,321000000000000505,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000007,320000000000000002,321000000000000506,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000008,320000000000000002,321000000000000507,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000009,320000000000000002,321000000000000508,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000010,320000000000000004,321000000000000500,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000011,320000000000000004,321000000000000501,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000012,320000000000000004,321000000000000506,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000013,320000000000000004,321000000000000508,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000014,320000000000000005,321000000000000500,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000015,320000000000000005,321000000000000501,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000016,320000000000000005,321000000000000506,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(362000000000000017,320000000000000005,321000000000000508,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000001,320000000000000003,321000000000000520,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000002,320000000000000003,321000000000000521,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000003,320000000000000003,321000000000000522,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000004,320000000000000003,321000000000000523,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000005,320000000000000003,321000000000000524,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000006,320000000000000003,321000000000000525,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000007,320000000000000003,321000000000000527,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(363000000000000008,320000000000000005,321000000000000525,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000001,320000000000000001,321000000000000013,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000002,320000000000000001,321000000000000014,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000003,320000000000000003,321000000000000013,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000004,320000000000000003,321000000000000014,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000005,320000000000000005,321000000000000013,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(364000000000000006,320000000000000005,321000000000000014,0,'2026-07-17 20:30:25','2026-07-17 20:30:25',0,0),(365000000000000001,320000000000000002,321000000000000308,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000002,320000000000000002,321000000000000310,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000003,320000000000000002,321000000000000312,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000004,320000000000000002,321000000000000520,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000005,320000000000000002,321000000000000521,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000006,320000000000000002,321000000000000522,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000007,320000000000000002,321000000000000523,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000008,320000000000000002,321000000000000524,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000009,320000000000000002,321000000000000525,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000010,320000000000000002,321000000000000527,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(365000000000000011,320000000000000002,321000000000000605,0,'2026-07-17 20:30:42','2026-07-17 20:30:42',0,0),(392000000000000001,320000000000000001,321000000000000500,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000002,320000000000000001,321000000000000501,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000003,320000000000000001,321000000000000502,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000004,320000000000000001,321000000000000503,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000005,320000000000000001,321000000000000504,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000006,320000000000000001,321000000000000506,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000007,320000000000000001,321000000000000507,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000008,320000000000000001,321000000000000509,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(392000000000000009,320000000000000001,321000000000000600,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(393000000000000023,320000000000000002,321000000000000509,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(393000000000000028,320000000000000004,321000000000000509,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0),(393000000000000029,320000000000000005,321000000000000509,0,'2026-07-17 20:30:39','2026-07-17 20:30:39',0,0);

-- Frozen notification template contract data.
INSERT INTO `notification_template` VALUES (325000000000000001,'PROCESS_URGE','审批催办提醒','IN_APP','审批催办：{{title}}','{{applicantName}} 已第 {{urgeCount}} 次催办该审批，请及时处理。','{\"required\": [\"title\", \"applicantName\", \"urgeCount\", \"processType\"]}',1,'2026-07-17 20:30:03','2026-07-17 20:30:04',0,0,0),(325000000000000002,'PROCESS_ESCALATED','审批超时升级提醒','IN_APP','审批超时提醒：{{title}}','该审批任务已于 {{dueTime}} 到期，并在 {{escalatedAt}} 标记为超时，请及时处理。','{\"required\": [\"title\", \"dueTime\", \"escalatedAt\", \"processType\"]}',1,'2026-07-17 20:30:03','2026-07-17 20:30:04',0,0,0),(325000000000000003,'ONBOARD_WELCOME','入职欢迎通知','ALL','欢迎加入 Flowora','{{employeeName}}，欢迎加入 Flowora。您的工号为 {{employeeNo}}。','{\"required\": [\"employeeName\", \"employeeNo\"]}',1,'2026-07-17 20:30:19','2026-07-17 20:30:19',0,0,0),(325000000000000004,'SALARY_BATCH_FAILED','薪资核算失败通知','IN_APP','薪资核算任务待处理','薪资批次 {{batchId}} 当前状态为 {{status}}，请进入薪资核算页面处理。','{\"required\": [\"batchId\", \"status\"]}',1,'2026-07-17 20:30:19','2026-07-17 20:30:19',0,0,0),(325000000000000005,'REPORT_EXPORT_DONE','报表导出完成通知','IN_APP','报表导出已完成','报表导出任务 {{taskId}} 已完成，当前状态为 {{status}}，请前往任务详情下载。','{\"required\": [\"taskId\", \"status\"]}',1,'2026-07-17 20:30:19','2026-07-17 20:30:19',0,0,0),(325000000000000006,'REPORT_EXPORT_FAILED','报表导出失败通知','IN_APP','报表导出未完成','报表导出任务 {{taskId}} 未完成，当前状态为 {{status}}，请前往任务详情处理。','{\"required\": [\"taskId\", \"status\"]}',1,'2026-07-17 20:30:20','2026-07-17 20:30:20',0,0,0),(325000000000000007,'REPORT_DATA_QUALITY_ALERT','报表数据质量告警','IN_APP','报表数据质量异常','{{summaryMonth}} 的 {{dataDomain}} 数据域发现 {{issueCount}} 个关键异常，请前往报表质量页面处理。','{\"required\": [\"summaryMonth\", \"dataDomain\", \"issueCount\"]}',1,'2026-07-17 20:30:20','2026-07-17 20:30:20',0,0,0),(325000000000000008,'PAYSLIP_PUBLISHED','工资条发布通知','IN_APP','工资条已发布','{{salaryMonth}} 工资条已发布，请前往个人中心查看。','{\"required\": [\"salaryMonth\"]}',1,'2026-07-17 20:30:22','2026-07-17 20:30:22',0,0,0),(325000000000000009,'ONBOARD_CONFIRM','入职确认通知','IN_APP','员工入职已确认','{{employeeName}}（工号 {{employeeNo}}）已完成入职确认。','{\"required\": [\"employeeName\", \"employeeNo\"]}',1,'2026-07-17 20:30:23','2026-07-17 20:30:23',0,0,0),(325000000000000010,'REGULARIZATION_REMINDER','转正准备提醒','IN_APP','员工即将到达转正评估日','{{employeeName}} 的试用期将在 {{probationEndDate}} 结束，请及时准备转正评估。','{\"required\": [\"employeeName\", \"probationEndDate\"]}',1,'2026-07-17 20:30:23','2026-07-17 20:30:23',0,0,0),(325000000000000011,'TRANSFER_NOTIFY','调岗生效通知','IN_APP','员工调岗已生效','{{employeeName}} 的调岗已于 {{effectiveDate}} 生效。','{\"required\": [\"employeeName\", \"effectiveDate\"]}',1,'2026-07-17 20:30:23','2026-07-17 20:30:23',0,0,0);
