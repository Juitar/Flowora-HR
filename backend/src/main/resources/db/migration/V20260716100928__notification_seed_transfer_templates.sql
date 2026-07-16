INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000009, 'ONBOARD_CONFIRM', '入职确认通知', 'IN_APP',
       '员工入职已确认',
       '{{employeeName}}（工号 {{employeeNo}}）已完成入职确认。',
       '{"required":["employeeName","employeeNo"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'ONBOARD_CONFIRM'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000010, 'REGULARIZATION_REMINDER', '转正准备提醒', 'IN_APP',
       '员工即将到达转正评估日',
       '{{employeeName}} 的试用期将在 {{probationEndDate}} 结束，请及时准备转正评估。',
       '{"required":["employeeName","probationEndDate"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'REGULARIZATION_REMINDER'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000011, 'TRANSFER_NOTIFY', '调岗生效通知', 'IN_APP',
       '员工调岗已生效',
       '{{employeeName}} 的调岗已于 {{effectiveDate}} 生效。',
       '{"required":["employeeName","effectiveDate"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'TRANSFER_NOTIFY'
);
