INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000003, 'ONBOARD_WELCOME', '入职欢迎通知', 'ALL',
       '欢迎加入 Flowora',
       '{{employeeName}}，欢迎加入 Flowora。您的工号为 {{employeeNo}}。',
       '{"required":["employeeName","employeeNo"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'ONBOARD_WELCOME'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000004, 'SALARY_BATCH_FAILED', '薪资核算失败通知', 'IN_APP',
       '薪资核算任务待处理',
       '薪资批次 {{batchId}} 当前状态为 {{status}}，请进入薪资核算页面处理。',
       '{"required":["batchId","status"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'SALARY_BATCH_FAILED'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000005, 'REPORT_EXPORT_DONE', '报表导出完成通知', 'IN_APP',
       '报表导出已完成',
       '报表导出任务 {{taskId}} 已完成，当前状态为 {{status}}，请前往任务详情下载。',
       '{"required":["taskId","status"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'REPORT_EXPORT_DONE'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000006, 'REPORT_EXPORT_FAILED', '报表导出失败通知', 'IN_APP',
       '报表导出未完成',
       '报表导出任务 {{taskId}} 未完成，当前状态为 {{status}}，请前往任务详情处理。',
       '{"required":["taskId","status"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'REPORT_EXPORT_FAILED'
);

INSERT INTO notification_template
    (id, template_code, template_name, channel, title_template, content_template,
     variables_schema, enabled, creator_id, updater_id)
SELECT 325000000000000007, 'REPORT_DATA_QUALITY_ALERT', '报表数据质量告警', 'IN_APP',
       '报表数据质量异常',
       '{{summaryMonth}} 的 {{dataDomain}} 数据域发现 {{issueCount}} 个关键异常，请前往报表质量页面处理。',
       '{"required":["summaryMonth","dataDomain","issueCount"]}', 1, 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM notification_template WHERE template_code = 'REPORT_DATA_QUALITY_ALERT'
);
