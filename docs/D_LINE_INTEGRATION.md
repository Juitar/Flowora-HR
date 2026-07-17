# D 线四模块联调卡

## 运行前置

- 使用 JDK 21，后端从 `backend/.env` 读取 MySQL、Redis、MinIO、认证和邮件变量；不提交该文件或任何值。
- 独立实例启动：`mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`。
- 启动验收：`GET /actuator/health` 返回 `{"status":"UP"}`；`GET /api/system/health` 未登录返回认证错误，携带有效 Bearer Token 后才可读取。
- 需要普通员工、系统管理员和至少一个具有 `sys_user.email` 的接收人账号。验证码登录、权限和数据范围由认证模块负责。

## 个人中心

| 能力 | HTTP 契约 | 权限与验收 |
| --- | --- | --- |
| 本人档案与摘要 | `GET /api/profile/me`、`GET /api/profile/me/dashboard` | `profile:me:view`；只返回当前登录用户数据。 |
| 资料更新 | `PUT /api/profile/me/editable-info?version={version}` | `profile:me:update`；请求体仅使用已开放字段，旧版本必须返回真实冲突。 |
| 考勤、工资条、安全 | `GET /api/profile/me/attendance?month=YYYY-MM`、`GET /api/profile/me/payslips?year=YYYY`、`GET /api/profile/me/payslips/{id}`、`GET /api/profile/me/security/login-logs` | 工资条详情必须携带认证模块签发的 `X-Second-Factor-Ticket`，不得读取他人数据。 |
| 偏好 | `PUT /api/profile/me/preferences` | `profile:me:update`；保存后重新读取确认。 |

个人中心不创建考勤申请；“我的申请”固定跳转 `/approvals?tab=mine`。

## 通知消息

| 能力 | 契约 | 验收 |
| --- | --- | --- |
| 业务模块发送 | `NotificationApplicationService.send(NotificationSendCommand)` | 必填 `requestId`、`templateCode`、接收人、变量、`businessType`；重试复用同一 `requestId`。单体内禁止 HTTP 自调用。 |
| 用户消息 | `GET /api/notifications/messages`、未读数、单条/全部已读接口 | 仅当前用户，已读操作幂等。 |
| 模板与投递运维 | `/api/admin/notifications/templates`、`/api/admin/notifications/send-logs` | `notify:template:manage`、`notify:log:view`；失败日志才可重试。 |

邮件接收人严格来自 `receiverUserId -> sys_user.email`。状态为 `PENDING -> SENT`；无邮箱为 `SKIPPED`；SMTP/认证/网络失败为 `FAILED`，超过重试次数为 `DEAD`。

## 文件附件

| 能力 | HTTP 契约 | 必要字段与验收 |
| --- | --- | --- |
| 上传 | `POST /api/files/upload` | `X-Request-Id`、文件、可选 `businessType/businessId`、`visibility`；同一请求幂等。 |
| 绑定与列表 | `POST /api/files/{id}/bind`、`GET /api/files?businessType=&businessId=` | 已确认的业务对象才能绑定；调用方负责给出所属对象。 |
| 预览、下载、删除 | `/preview-url`、`/download-url`、`DELETE /api/files/{id}` | 签名 URL 不替代业务权限复核；越权请求必须拒绝。 |

单体内批量绑定使用 `FileIntegrationApplicationService.bindAttachments(BindAttachmentsCommand)`，其 `requestId` 由业务调用方生成并在重试时复用。

## 系统管理

系统管理验证参数、字典、审计/登录日志、任务及通知后台。管理员使用对应 `sys:*` 或 `notify:*` 权限；普通用户访问管理 API 和路由必须收到真实认证/403 结果。

通知后台路由：`/system/notifications/templates`、`/system/notifications/send-logs`。列表接口当前返回全量数组，前端筛选只能在已返回数据上执行，不得虚构分页或筛选参数。

## 当前证据与待验收

- 四模块定向后端测试通过；前端测试和构建作为页面交付门禁。
- 当前分支独立 `8081` 实例已启动且 Actuator 健康检查通过；以 `MAIL_TEST_CONNECTION=true` 启动的独立 `8082` 实例也已通过 SMTP 连通性验证，未发送测试邮件。
- 需在共享开发环境由具备角色账号的 A/B/C 调用方执行一次业务事件、文件绑定和个人中心聚合验收；未完成前不得标记为“已真实跨模块联调”。
