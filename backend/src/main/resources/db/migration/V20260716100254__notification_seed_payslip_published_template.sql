INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000008, 'PAYSLIP_PUBLISHED', '工资条发布通知', 'IN_APP',
       '工资条已发布',
       '{{salaryMonth}} 工资条已发布，请前往个人中心查看。',
       '{"required":["salaryMonth"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'PAYSLIP_PUBLISHED'
);
