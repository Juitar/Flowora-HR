UPDATE notification_template AS legacy
LEFT JOIN notification_template AS canonical
    ON canonical.template_code = 'PROCESS_URGE'
SET legacy.template_code = 'PROCESS_URGE',
    legacy.template_name = '审批催办提醒',
    legacy.update_time = CURRENT_TIMESTAMP
WHERE legacy.template_code = 'PROCESS_TASK_URGED'
  AND canonical.id IS NULL;

UPDATE notification_template AS legacy
LEFT JOIN notification_template AS canonical
    ON canonical.template_code = 'PROCESS_ESCALATED'
SET legacy.template_code = 'PROCESS_ESCALATED',
    legacy.template_name = '审批超时升级提醒',
    legacy.update_time = CURRENT_TIMESTAMP
WHERE legacy.template_code = 'PROCESS_TASK_ESCALATED'
  AND canonical.id IS NULL;
