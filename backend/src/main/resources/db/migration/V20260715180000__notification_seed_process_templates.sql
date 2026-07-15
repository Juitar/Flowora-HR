INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000001, 'PROCESS_TASK_URGED', '审批催办提醒', 'IN_APP',
       '审批催办：{{title}}',
       '{{applicantName}} 已第 {{urgeCount}} 次催办该审批，请及时处理。',
       '{"required":["title","applicantName","urgeCount","processType"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'PROCESS_TASK_URGED'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000002, 'PROCESS_TASK_ESCALATED', '审批超时升级提醒', 'IN_APP',
       '审批超时提醒：{{title}}',
       '该审批任务已于 {{dueTime}} 到期，并在 {{escalatedAt}} 标记为超时，请及时处理。',
       '{"required":["title","dueTime","escalatedAt","processType"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'PROCESS_TASK_ESCALATED'
);
