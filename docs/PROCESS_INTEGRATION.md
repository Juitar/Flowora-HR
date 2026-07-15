# 审批模块低耦合集成契约

## 边界

审批模块负责流程定义、状态机、任务、历史、幂等、乐观锁和操作鉴权。它不直接引用未来的考勤、请假、员工变更或薪资实现，也不允许客户端指定审批人。

其他模块通过以下端口接入：

- `ApprovalActorResolver`：按 `ApproverSource` 解析审批人。
- `ProcessBusinessCallback`：最终审批通过时使业务单生效。
- `ProcessEventPublisher`：把催办等非核心副作用写入审批模块自己的 Outbox；通知模块不得反向访问审批 Mapper 或表。
- `ProcessOutboxConsumer`：通知等非核心模块声明可消费的事件类型，并按 `eventId` 幂等受理公开消息。

当前只有 `DIRECT_MANAGER` 解析器。HR、CEO、原部门主管和目标部门主管解析器需要由组织、员工或权限模块在其代码稳定后提供。

直属上级解析通过员工模块公开的 `EmployeeDirectoryService` 查询汇报关系；员工 Mapper 只访问员工模块拥有的表，再由认证模块公开的 `UserIdentityQueryService` 将员工标识解析为有效账号。审批模块查询操作人显示名称时也只使用该身份查询服务，不直接依赖认证 Entity、Mapper 或 `sys_user` 表。

## 流程可用性

`GET /api/process/definitions` 返回八种已确认流程定义、节点顺序及 `available`。只有全部节点解析器与必需业务回调均已注册的流程才能发起；缺少依赖时返回 503，不会用空实现伪造业务成功。

补卡流程保留阶段 6 的独立审批闭环，因此当前不强制业务回调。接入考勤模块时，应提供幂等回调并将该定义切换为强制回调。

## 审批人解析器

解析器实现 `ApprovalActorResolver` 并声明支持的来源。输入是只读的 `ProcessInstance` 和节点定义；实现方可用 `processType + businessKey` 查询自己拥有的业务单，解析目标部门等路由上下文。

解析失败必须返回空结果或抛出明确业务异常。审批模块默认禁止申请人审批自己的申请；相邻节点解析为同一审批人时会合并，避免同一人连续重复审批。

## 业务回调

业务模块实现 `ProcessBusinessCallback`：

- `supports(processType)` 声明负责的流程类型。
- `onApproved(instance, requestId)` 执行业务生效。

回调必须是本地 Spring Service、参与当前数据库事务，并以 `requestId` 实现幂等。当前阶段禁止在事务中直接调用远程 HTTP。未来跨服务通知由阶段 9 Outbox 承担。

回调失败会回滚任务、历史、下一节点和流程状态，不会出现“流程已通过但业务未生效”。

## 催办与通知边界

发起人催办时，审批模块在锁定当前任务后校验任务状态、催办次数和最小间隔，并在同一事务中写入 `URGE` 历史与 `PROCESS_TASK_URGED` Outbox 事件。Outbox 负载包含流程、任务、申请人、当前审批人、标题和催办次数，不包含密码、Token 或业务详情原文。

审批内核不直接依赖通知实现，也不把 Outbox 的 `PENDING` 状态伪装为通知已送达。独立集成层的 `ProcessNotificationOutboxConsumer` 只调用通知模块公开的 `NotificationApplicationService`，使用 Outbox `eventId` 作为通知 `requestId`，按接收人和模板幂等创建站内信；它不访问审批或通知 Mapper、Entity 和数据库表。

适配器消费 `PROCESS_TASK_URGED` 和 `PROCESS_TASK_ESCALATED`，校验信封与负载中的事件、任务标识一致后，将消息发送给当前任务审批人。只有通知服务返回同一 `requestId` 且状态为 `ACCEPTED` 时，Outbox 才能确认 `PUBLISHED`；解析失败、模板缺失或通知未受理都会进入既有重试流程。

通知模板仍由通知模块拥有。迁移 `V20260715180000__notification_seed_process_templates.sql` 已进入 `dev`，并在目标数据库执行成功；`PROCESS_NOTIFICATION_ENABLED` 仍默认 `false`，因此部署通知适配代码前不会提前领取现有事件。通知适配代码部署完成并确认模板可用后，才可在对应环境将该开关设为 `true`。

## 超时升级边界

审批模块为新任务设置可配置的 `dueTime`，并以小批量定时扫描运行中流程的到期 `PENDING` 任务。扫描候选只是性能优化，最终以 `status + version + due_time` 条件更新作为并发裁决；只有原子更新成功的实例能在同一事务中写入 `ESCALATE` 历史和 `PROCESS_TASK_ESCALATED` Outbox，失败实例不产生重复副作用。

`ESCALATED` 是活跃任务状态，不是完成状态：流程保持 `RUNNING`，审批人与员工标识均不改变，原审批人仍可通过或驳回，申请人仍可撤回。该状态只表达超时升级提醒，不承担审批委托、转交、改派或自动审批职责；未来组织和通知模块只能消费公开事件或实现既有端口，不能直接修改审批任务归属。

超时事件负载只包含通知路由所需的流程、任务、申请人、原审批人、标题和时间字段，不包含业务摘要原文。通知适配器未启用时，Outbox 保持 `PENDING` 是预期状态，不影响审批主事务。

## Outbox 投递与重试边界

`ProcessOutboxConsumer.supportedEventTypes()` 必须显式声明事件类型，同一类型只能注册一个消费者；没有消费者的类型不会被扫描或消耗重试次数。消费者接收 `ProcessOutboxMessage`，其中包含事件标识、聚合标识、事件类型、JSON 负载和当前尝试次数。消费者不得反向访问审批 Mapper、Entity 或表，也不得依赖审批定时任务的线程上下文。

投递采用至少一次语义：候选查询不是并发裁决，最终由数据库中的状态、租约截止时间和随机锁令牌原子领取。成功受理后仅持有同一令牌的实例可以确认 `PUBLISHED`；失败记录异常类型并指数退避，达到配置上限后进入 `DEAD`。进程在消费成功后、确认前崩溃时，租约到期会产生重复投递，因此适配器必须按 `eventId` 幂等，不能依赖“只调用一次”。

运维接口只暴露非负载元数据。`process:outbox:manage` 默认只授予系统管理员；人工重投仅允许 `FAILED/DEAD`，恢复为 `PENDING` 并记录操作者、时间和次数。它不会修改审批流程、任务、审批人或业务单，也不能重投已确认的 `PUBLISHED` 事件。

现有 `ProcessBusinessCallback` 仍是最终通过事务中的本地同步回调。可靠通知 Outbox 不改变 `APPROVED` 的业务语义，也不把尚未确认的异步业务生效伪装成成功；若未来引入跨服务业务回调事件，需要另行确认中间状态、补偿与查询语义。

## 当前消费模块接入状态

考勤与薪资模块已经定义各自的发起网关、完成事件和回调确认接口，但其流程类型与业务元数据契约尚未与审批内核冻结一致。本次基础集成不提供只发起、不回调的半成品适配器，也不把消费模块 DTO 引入审批状态机。

后续适配应放在独立集成层：将消费侧发起命令转换为审批公开命令，并以本地同步 `ProcessBusinessCallback` 完成业务生效；如果改为异步回调，则必须先新增独立绑定/事件表，明确中间状态、幂等确认、补偿和查询语义。两种方式都不得让业务模块访问审批 Mapper、Entity 或数据库表。

## 多节点并发

中间节点通过时，审批模块会在同一事务中：

1. 乐观锁完成当前任务。
2. 递增流程实例版本，阻止并发撤回。
3. 解析并创建下一个不同审批人的任务。
4. 写入审批历史。

最后节点通过时先执行幂等业务回调，再将实例置为 `APPROVED`。任一步失败都会整体回滚。
