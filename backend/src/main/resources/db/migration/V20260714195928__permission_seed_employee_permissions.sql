INSERT INTO sys_permission
 (id,parent_id,permission_code,permission_name,permission_type,module_code,route_path,api_url,http_method,component,sort_order)
VALUES
 (321000000000000100,NULL,'emp:detail:view','查看员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/**','GET',NULL,10),
 (321000000000000101,NULL,'emp:detail:edit','编辑员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/**','PUT',NULL,20),
 (321000000000000102,NULL,'emp:sensitive:view','查看员工敏感字段','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,30),
 (321000000000000103,NULL,'emp:sensitive:edit','编辑员工敏感字段','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,40),
 (321000000000000104,NULL,'emp:detail:import','导入员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/import/**','POST',NULL,50),
 (321000000000000105,NULL,'emp:detail:export','导出员工档案','API','EMPLOYEE',NULL,'/api/v1/employees/export/**','POST',NULL,60),
 (321000000000000106,NULL,'emp:no:generate','生成员工工号','BUTTON','EMPLOYEE',NULL,NULL,NULL,NULL,70);

INSERT INTO sys_role_permission(id,role_id,permission_id,creator_id,updater_id)
SELECT 335000000000000000 + ROW_NUMBER() OVER(ORDER BY r.id,p.id),r.id,p.id,0,0
FROM sys_role r JOIN sys_permission p ON p.permission_code IN ('emp:detail:view','emp:detail:edit','emp:sensitive:view','emp:sensitive:edit','emp:detail:import','emp:detail:export','emp:no:generate')
WHERE r.role_code='HR_SPECIALIST';

INSERT INTO sys_role_permission(id,role_id,permission_id,creator_id,updater_id)
SELECT 336000000000000000 + ROW_NUMBER() OVER(ORDER BY r.id,p.id),r.id,p.id,0,0
FROM sys_role r JOIN sys_permission p ON p.permission_code='emp:detail:view'
WHERE r.role_code IN ('SYSTEM_ADMIN','DEPARTMENT_MANAGER','CEO','EMPLOYEE');
