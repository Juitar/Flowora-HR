DELETE role_permission
FROM sys_role_permission role_permission
JOIN sys_permission permission ON permission.id = role_permission.permission_id
WHERE permission.permission_code = 'process:instance:start';

UPDATE sys_permission
SET permission_name = '内部发起审批流程',
    api_url = NULL,
    http_method = NULL,
    update_time = CURRENT_TIMESTAMP
WHERE permission_code = 'process:instance:start';
