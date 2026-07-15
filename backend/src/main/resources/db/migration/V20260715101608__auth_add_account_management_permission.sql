INSERT INTO sys_permission
    (id, parent_id, permission_code, permission_name, permission_type, module_code,
     route_path, api_url, http_method, component, sort_order)
VALUES
    (321000000000000016, NULL, 'sys:user:account', '维护用户账号', 'API', 'SYSTEM',
     NULL, '/api/sys/users/**', NULL, NULL, 35);

INSERT INTO sys_role_permission
    (id, role_id, permission_id, creator_id, updater_id)
VALUES
    (332000000000000016, 320000000000000001, 321000000000000016, 0, 0);
