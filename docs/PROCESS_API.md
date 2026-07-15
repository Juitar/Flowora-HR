# 审批中心 API（单级直属上级审批）

> 所有接口均需要 Access Token；业务 ID 在 JSON 中使用十进制字符串。当前版本不实现审批委托、转交、转让或改派。

## 发起流程

`POST /api/process/instances`，需要 `process:task:list` 权限。审批人由员工模块根据当前员工的直属上级解析，客户端不能指定审批人。

```json
{
  "processType": "ATTENDANCE_CORRECTION",
  "businessKey": "attendance:123",
  "title": "补卡申请",
  "businessSummary": "2026-07-15 上班忘记打卡",
  "requestId": "客户端生成的 UUID"
}
```

首个闭环仅接受 `ATTENDANCE_CORRECTION`（补卡审批）。`processType + businessKey` 唯一，避免同一业务单重复发起；`requestId` 全局唯一，用于写操作幂等，并绑定首次请求的操作人、操作类型和目标，不能跨命令复用。

## 查询

- `GET /api/process/definitions`：流程类型、节点顺序和当前可用性。
- `GET /api/process/tasks/my-pending?page=1&pageSize=20`：我的待办。
- `GET /api/process/tasks/my-completed?page=1&pageSize=20`：我的已处理。
- `GET /api/process/instances/my?page=1&pageSize=20`：我的申请。
- `GET /api/process/instances/{id}`：流程详情、当前任务和审批历史。

列表支持 `processType`、`keyword` 查询参数；已处理和我的申请还支持 `status`。筛选和分页均由服务端执行。

服务端根据当前用户、流程状态、任务状态和权限计算 `allowedActions`。前端据此显示按钮，写操作时后端仍会重新鉴权。

## 审批、撤回与催办

- `POST /api/process/tasks/{id}/approve`：需要 `process:task:approve`。
- `POST /api/process/tasks/{id}/reject`：需要 `process:task:reject`，驳回原因不能为空。
- `POST /api/process/instances/{id}/cancel`：仅运行中的流程发起人可撤回。
- `POST /api/process/tasks/{id}/urge`：需要 `process:task:urge`，仅运行中流程的发起人可催办当前待处理任务。

审批请求体：

```json
{ "version": 0, "requestId": "UUID", "comment": "同意" }
```

撤回请求体：

```json
{ "version": 0, "requestId": "UUID", "reason": "申请内容有误" }
```

催办请求体：

```json
{ "requestId": "UUID", "comment": "请尽快处理" }
```

催办不会修改任务版本或审批状态。默认每个任务最多催办 3 次，两次至少间隔 30 分钟；部署环境可通过 `PROCESS_URGE_MAX_TIMES` 和 `PROCESS_URGE_MIN_INTERVAL_SECONDS` 调整。详情中的 `currentTask.urgePolicy` 返回 `usedTimes`、`maxTimes`、`lastUrgedAt` 和 `nextUrgeAt`，冷却中或达到上限时服务端不会返回 `URGE` 操作。

催办历史和 `PROCESS_TASK_URGED` Outbox 事件在同一本地事务中写入。当前成功响应表示催办已可靠记录并等待投递，不表示通知已送达；通知模块后续通过导出服务消费 Outbox，不允许审批模块直接写通知表。

任务和流程实例均使用乐观锁。发生并发冲突时返回 HTTP 409、业务码 `206041`，`data` 包含最新的 `status`、`version` 和 `allowedActions`。

## 超时升级

新任务默认以创建时间后 48 小时作为 `dueTime`。部署环境可通过 `PROCESS_TIMEOUT_HOURS` 调整时限，并通过 `PROCESS_TIMEOUT_ENABLED`、`PROCESS_TIMEOUT_INITIAL_DELAY_MS`、`PROCESS_TIMEOUT_SCAN_INTERVAL_MS` 和 `PROCESS_TIMEOUT_BATCH_SIZE` 控制扫描开关、启动延迟、扫描间隔与单批数量。

扫描器只选择运行中流程的到期待办任务，并用任务版本和状态执行原子更新。成功后任务由 `PENDING` 变为 `ESCALATED`，版本递增；流程实例仍为 `RUNNING`，任务仍属于原审批人并继续出现在“我的待办”中。原审批人仍可通过或驳回，申请人仍可撤回；升级后不再允许重复催办，也不实现委托、转交或重新指派。

原子更新的唯一成功者会在同一事务中写入 `ESCALATE` 历史和 `PROCESS_TASK_ESCALATED` Outbox 事件。多实例同时扫描同一任务时，其他实例无副作用退出。Outbox 的 `PENDING` 仅表示事件已可靠记录，不表示通知已送达。

## Outbox 可靠投递运维

以下接口需要 `process:outbox:manage` 权限，迁移默认只授予系统管理员：

- `GET /api/process/outbox-events`：分页查询审批 Outbox 运维元数据，支持 `status` 和精确 `eventType` 筛选。
- `POST /api/process/outbox-events/{id}/retry`：人工重投 `FAILED` 或 `DEAD` 事件。

查询响应只返回事件标识、聚合标识、事件类型、状态、重试次数、下次重试时间、错误类型和人工重投审计信息，不返回 `payloadJson`、租约令牌或锁定截止时间。人工重投会将事件恢复为 `PENDING`、清零自动重试次数并记录操作者、时间和累计人工重投次数；`PENDING`、`PROCESSING` 和 `PUBLISHED` 事件不能人工重投。

投递器只扫描已注册消费者所声明的事件类型。审批通知模板迁移 `V20260715180000__notification_seed_process_templates.sql` 已执行，通知适配器仍受 `PROCESS_NOTIFICATION_ENABLED` 控制并默认关闭；部署适配代码前，现有事件继续保持 `PENDING`。启用后，单条事件通过租约和随机锁令牌原子进入 `PROCESSING`；通知中心按 `eventId` 确认受理后进入 `PUBLISHED`，失败后按指数退避进入 `FAILED`，达到上限进入 `DEAD`。租约过期事件可被其他实例重新领取，因此消费者必须按 `eventId` 幂等。

部署环境可通过 `PROCESS_OUTBOX_DELIVERY_ENABLED`、`PROCESS_OUTBOX_INITIAL_DELAY_MS`、`PROCESS_OUTBOX_SCAN_INTERVAL_MS`、`PROCESS_OUTBOX_BATCH_SIZE`、`PROCESS_OUTBOX_MAX_ATTEMPTS`、`PROCESS_OUTBOX_BASE_RETRY_SECONDS`、`PROCESS_OUTBOX_MAX_RETRY_SECONDS` 和 `PROCESS_OUTBOX_LEASE_SECONDS` 配置投递策略。

## 主要错误码

| 业务码 | HTTP | 含义 |
| --- | ---: | --- |
| `206001` | 404 | 流程不存在 |
| `206002` | 404 | 任务不存在 |
| `206003` | 400 | 当前流程类型尚未开放 |
| `206010` | 409 | 未找到可用直属上级审批账号 |
| `206011` | 503 | 流程所需审批人解析器或业务回调尚未接入 |
| `206020` | 409 | 业务单已发起流程 |
| `206030` | 403 | 无权查看或操作流程 |
| `206031` | 429 | 催办间隔未满足 |
| `206032` | 429 | 当前任务催办次数已达上限 |
| `206041` | 409 | 状态或版本冲突 |
| `206042` | 409 | `requestId` 已被另一条审批命令占用 |
| `206050` | 404 | 审批投递事件不存在 |
| `206051` | 409 | 当前投递状态不允许人工重投 |
| `206052` | 400 | Outbox 查询筛选条件不合法 |
