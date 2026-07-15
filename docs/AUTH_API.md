# 认证与账号 API（P0）

> 基线：所有响应使用 `Result<T>`；业务错误同时返回对应 HTTP 状态。所有业务 ID 在 JSON 中使用十进制字符串。

## 1. 获取验证码

`GET /api/auth/captcha`，匿名访问。

成功数据：

```json
{
  "captchaKey": "f0a7d9a0-0000-0000-0000-000000000000",
  "imageBase64": "data:image/png;base64,...",
  "expiresIn": 300
}
```

验证码保存在 Redis `auth:captcha:{captchaKey}`，校验时无论成功或失败均会消费，前端每次登录尝试后都应刷新。

## 2. 用户登录

`POST /api/auth/login`，匿名访问。

请求：

```json
{
  "employeeNo": "202601005",
  "password": "******",
  "captchaKey": "f0a7d9a0-0000-0000-0000-000000000000",
  "captchaCode": "A2BC"
}
```

成功数据：

```json
{
  "accessToken": "eyJ...",
  "expiresIn": 7200,
  "forceChangePassword": false,
  "userInfo": {
    "userId": "9007199254740993",
    "employeeNo": "202601005",
    "realName": "测试员工",
    "employeeId": "9007199254740995",
    "tokenVersion": 1
  },
  "permissions": []
}
```

阶段 3 起，登录响应从权限中心返回真实 `roles`、`permissions`、`dataScope`、`permissionVersion` 和 `menus`；没有角色的用户返回空权限，禁止降级扩大访问范围。

## 3. 当前用户

`GET /api/auth/current-user`，请求头必须包含 `Authorization: Bearer <accessToken>`。

返回当前用户摘要和真实权限上下文，包括角色、权限、数据范围、权限版本及菜单树。

## 4. 刷新访问令牌

`POST /api/auth/token/refresh`，匿名访问，但必须携带登录时由服务端写入的
`flowora_refresh_token` HttpOnly Cookie。

成功数据：

```json
{
  "accessToken": "eyJ...",
  "expiresIn": 7200
}
```

Refresh Token 为一次性随机令牌，服务端在 Redis 中以其 SHA-256 摘要作为键保存会话。
每次刷新都会删除旧会话并签发新的 Refresh Token；并发或重放旧令牌返回 401。
Access Token 仅由前端保存在内存，不写入 localStorage 或 sessionStorage。

## 5. 登出

`POST /api/auth/logout`，请求头必须包含 `Authorization: Bearer <accessToken>`。

服务端将 JWT 的 `jti` 写入 Redis `auth:blacklist:{jti}`，有效期等于 Access Token 剩余时间。重复登出按登录态已失效处理；前端无论服务端结果如何都应清理本地内存 Token。

登出同时吊销当前 Refresh Token，并清除 Cookie。

## 6. P0 错误码

| 业务码 | HTTP | 含义 |
| --- | ---: | --- |
| `201001`（文档号 `2-01-001`） | 400 | 验证码错误或已过期 |
| `201002`（文档号 `2-01-002`） | 401 | 工号或密码错误 |
| `201003`（文档号 `2-01-003`） | 423 | 账号已锁定 |
| `201004`（文档号 `2-01-004`） | 403 | 账号已禁用或状态异常 |
| `201005`（文档号 `2-01-005`） | 401 | Access Token 无效、过期或已吊销 |
| `201006`（文档号 `2-01-006`） | 401 | Refresh Token 无效、过期、已轮换或已撤销 |

## 7. 修改本人密码

`PUT /api/auth/password`，需要 Access Token。请求体包含 `currentPassword`、`newPassword`、
`confirmPassword`。新密码须为 8～128 位，并包含大小写字母和数字，且不能与当前密码相同。

成功后服务端清除 `first_login`、恢复账号为 `ACTIVE`、更新 BCrypt 密码、递增
`token_version`，吊销 Refresh Cookie；前端清空内存 Token 并要求重新登录。

## 8. 查询本人登录日志

`GET /api/auth/login-logs/my?page=1&pageSize=20`，仅按当前登录用户 ID 查询，返回
`total/page/pageSize/records`。记录包含登录时间、IP、User-Agent、结果和失败原因，
不返回密码、验证码或 Token。

## 9. 尚未进入 P0 的接口

- 手机绑定、解绑和工资条二次验证

这些能力按执行计划在账号安全增强阶段实现，当前不得由前端伪造成功结果。

## 10. 管理员账号维护

以下接口需要 `sys:user:account` 权限，默认仅系统管理员拥有：

- `GET /api/sys/users?page=1&pageSize=20&status=LOCKED&keyword=张`：按状态、工号或姓名分页查询账号。
- `PUT /api/sys/users/{id}/password`：重置密码，并要求目标用户下次登录强制改密。
- `POST /api/sys/users/{id}/disable`：禁用账号，禁止禁用当前登录账号。
- `POST /api/sys/users/{id}/enable`：启用被禁用账号。
- `POST /api/sys/users/{id}/unlock`：清除锁定状态、失败次数和锁定截止时间。

所有状态变更都会递增目标用户的 `tokenVersion`、吊销其 Refresh Token 并失效权限上下文。
前端 `/system/users` 提供真实列表、筛选、解锁、启停和重置密码入口，不展示或记录密码明文。
