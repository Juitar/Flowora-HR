# 权限中心 API（阶段 3 P0）

所有接口使用 `Result<T>`，业务 ID 在 JSON 中以字符串返回。除登录白名单外，请求必须携带 `Authorization: Bearer <accessToken>`。

## 权限上下文

- `GET /api/sys/permissions/current`：当前用户完整权限上下文。
- `GET /api/sys/permissions/current-menu`：当前用户菜单树。

权限上下文包含 `roleCodes`、`permissionCodes`、`dataScope`、`permissionVersion` 和 `menus`。用户没有角色时返回空权限、空菜单和 `dataScope=NONE`，不会降级为全量权限。

## 内置角色

- `GET /api/sys/roles`，权限：`sys:role:list`。
- `GET /api/sys/roles/{id}`，权限：`sys:role:list`。

角色固定为：

- `SYSTEM_ADMIN`
- `HR_SPECIALIST`
- `FINANCE_SPECIALIST`
- `DEPARTMENT_MANAGER`
- `CEO`
- `EMPLOYEE`

不提供新增、删除、停用、改名和复制角色的接口。

### 空库测试管理员初始化

测试库没有账号时可临时设置：

```properties
AUTH_BOOTSTRAP_ADMIN_ENABLED=true
AUTH_BOOTSTRAP_ADMIN_EMPLOYEE_NO=admin
AUTH_BOOTSTRAP_ADMIN_REAL_NAME=系统管理员
AUTH_BOOTSTRAP_ADMIN_PASSWORD=<强密码>
```

应用在 Flyway 完成后创建或绑定 `SYSTEM_ADMIN`。密码必须为 8～128 位并同时包含大写字母、小写字母和数字。首次成功启动后立即将 `AUTH_BOOTSTRAP_ADMIN_ENABLED` 改回 `false`；生产环境禁止使用该引导开关。

## 权限资源

- `GET /api/sys/permissions/tree`，权限：`sys:permission:list`。

树节点类型为 `MENU`、`BUTTON` 或 `API`。前端菜单必须使用当前菜单接口，不能把权限实体直接作为路由模型。

## 分配角色权限

`PUT /api/sys/roles/{id}/permissions`，权限：`sys:role:permission`。

```json
{
  "permissionIds": ["321000000000000001"],
  "version": 1,
  "requestId": "01J..."
}
```

`version` 是角色的 `permissionVersion`。版本不一致返回 HTTP 409；保存成功后角色版本加一，并递增所有关联用户的 `sys_user.token_version`，旧 Access Token 在下一次请求失效。

## 给用户分配角色

`PUT /api/sys/users/{id}/roles`，权限：`sys:user:role`。

```json
{
  "roleIds": ["320000000000000006"],
  "version": 1,
  "requestId": "01J..."
}
```

只接受六类内置角色。`version` 当前使用用户的 `tokenVersion`；保存成功后递增该版本并使旧 Token 失效。

## 数据范围

P0 返回角色合并后的数据范围编码：`ALL_PLATFORM`、`ALL_EMPLOYEE`、`SALARY_RELATED`、`DEPT_AND_CHILD`、`DEPT_ONLY`、`SELF`。部门 ID 展开依赖组织模块的正式 Application Service，将在数据范围阶段接入；在未接入前，不允许业务模块把未知范围降级为全量。

## 字段权限枚举

字段权限动作统一为 `HIDDEN`、`MASKED`、`READABLE`、`EDITABLE`。迁移已建立 `sys_role_field_permission`，字段策略配置和跨模块判定服务在后续增强阶段实现。

## 错误码

| 业务码 | HTTP | 说明 |
| --- | ---: | --- |
| `202001` | 403 | 无功能权限 |
| `202010` | 400 | 非六类角色 |
| `202011` | 409 | 内置角色不可变更基础属性 |
| `202404` | 404 | 用户、角色或权限资源不存在 |
| `202409` | 409 | 权限版本冲突 |
