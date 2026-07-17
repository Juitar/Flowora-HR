# AI 平台层联调卡

## 当前状态

状态：本机自动化和独立启动已验证，待共享环境真实员工账号、模型和业务数据验收。本人档案、月度考勤/假期、待办、工资条状态和通知未读已通过公开 Facade/Service 接入；其他候选能力仍不视为已完成工具。

## 前置条件

- Java 21、MySQL、Redis 正常；AI 默认关闭时不影响系统启动。
- 测试账号具备 `ai:assistant:use`；待办和草稿分别需要 `ai:assistant:todo:view`、`ai:assistant:draft:create`。
- 模型密钥仅通过本地或部署环境变量注入，不写入仓库。

## 接口与状态

- 能力与建议：`GET /api/v1/ai/capabilities`、`POST /api/v1/ai/page-suggestions`。
- 能力响应包含当前路由的白名单导航建议；非法路由回落工作台，前端跳转前再次校验路由白名单。
- 会话与消息：`POST/GET/PATCH /api/v1/ai/sessions`、消息查询、POST SSE、取消与重新生成。
- 流恢复：`POST /api/v1/ai/messages/{id}/stream/reconnect?afterSequence=`，也接受 `Last-Event-ID`。
- 待办、反馈、草稿：`POST /todos`、`POST /messages/{id}/feedback`、`GET/POST /action-drafts/**`、`POST /action-drafts/prefill/consume`。
- 规则优先识别请假、加班、补卡、资料修改和明确只读查询；低置信度或未知模型输出降级为普通问答。
- 草稿白名单：`PROFILE_EDIT -> /profile`，`LEAVE_DRAFT -> /me/attendance/leaves/new`，`OVERTIME_DRAFT -> /me/attendance/overtimes/new`，`REPAIR_DRAFT -> /me/attendance/repairs/new`。
- 消息终态：`SUCCESS / PARTIAL_SUCCESS / FAILED / BLOCKED / CANCELLED`；取消 202 只表示已接受。

## 安全边界

- 同一会话只允许一个生成任务；会话创建按用户和 `X-Request-Id` 幂等。
- SSE 按 `requestId:sequence` 去重；Redis 缓存 30 秒，缓存失效后回查单条消息。
- 草稿仅允许四类受限 JSON 与白名单模块；采用仅返回一次性预填令牌与路由，消费按用户、状态、TTL、权限和令牌摘要条件更新，绝不提交业务数据。
- 路由白名单为工作台、个人中心、审批、考勤、薪资、报表、组织和系统管理；目标页面继续执行原鉴权。
- 工具框架限制最多 2 轮、3 次调用、单次 3 秒、总计 6 秒；超限返回 `TOOL_BUDGET_EXCEEDED`，未注册、无权限或路由不匹配的工具返回 `BLOCKED`。

## 验收步骤

1. 重复创建会话确认只返回同一会话；同会话并发发送第二条应失败。
2. 中断 SSE 后携带最后序号恢复，确认内容不重复；超过窗口后以消息查询恢复终态。
3. 验证待办局部失败返回 warnings，不伪造空成功；无权限接口返回真实 403。
4. 重复反馈更新同一记录；过期或版本冲突草稿返回 409。
5. 草稿采用后只跳转目标页面；资料/请假/加班/补卡页消费一次性 token 并仅预填，业务提交仍由目标页面完成。

## 未完成项

- 各业务 `BusinessTool` 的输入 Schema、最小返回字段、脱敏、超时和错误码待模块负责人逐项确认。
- 共享环境模型真实输出、工具证据、预填令牌消费和三类考勤申请人工提交尚待验收。

## 变更记录

| 日期 | 变更说明 | 作者 |
| --- | --- | --- |
| 2026-07-17 | 新增 AI 平台层运行时、前端消费和联调边界 | 殷杰 |
| 2026-07-17 | 同步员工自助意图、本人只读工具和一次性草稿预填消费的联调边界 | 殷杰 |
