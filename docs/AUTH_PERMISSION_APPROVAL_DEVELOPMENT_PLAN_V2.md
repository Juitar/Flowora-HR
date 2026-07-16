# 认证、权限与审批模块开发执行计划 V2

> 版本日期：2026-07-16
>
> 适用范围：认证模块 A、权限模块 A、审批模块、PersonC 前后端联调
>
> 基线分支：以最新 `dev` 为准；数据库迁移以 `db-migrations` 为唯一登记分支
>
> 核心目标：稳定向 PersonC 提供当前登录用户身份、角色、权限与菜单，补齐 HR 的考勤、薪资、报表入口和能力，同时完成审批阶段 9 的剩余闭环。

## 1. 强制边界

### 1.1 不实现审批委托

V2 明确不实现审批委托、转交、转让、改派或代办：

- 不新增委托表或委托迁移。
- 不新增委托 DTO、Service、Controller、事件或权限码。
- 不改变任务审批人归属。
- 前端不提供委托入口、按钮、二级页签或占位提示。
- 超时升级仍只提醒原审批人，不承担改派职责。

验收时必须检查前后端和迁移中不存在新增的委托能力；普通的任务路由、HR 查看权限和历史审批人访问不能被描述为委托。

### 1.2 模块边界

- 认证权限模块 A 负责当前用户身份、角色、权限、菜单、权限版本和 Token 失效语义。
- 组织模块 B 负责组织树、部门层级、员工归属和数据范围投影。
- PersonC 通过公开 Service/Facade/DTO 或前端当前用户契约消费身份与权限，不访问认证、权限或组织 Mapper、Entity 和表。
- PersonC 后端继续使用 `@PreAuthorize` 及本模块数据归属校验，不能把前端隐藏作为最终鉴权。
- 前端只根据服务端返回的权限集合和菜单控制可见性，不硬编码“HR 一定有某权限”。

### 1.3 权限码命名

需求中出现的 `sal:*`、`rpt:*` 作为薪资和报表的业务简称理解。仓库已经冻结并在 Controller、迁移和前端契约中使用：

- 考勤：`att:*`
- 薪资：`salary:*`
- 报表：`report:*`

V2 不新增 `sal:*` 或 `rpt:*` 别名，不批量改名，不让同一能力存在两套权限码。若团队要求改名，必须作为单独的公开权限契约变更重新评审。

## 2. 最新进度基线

### 2.1 已完成

- 登录、验证码、JWT、Refresh Token 一次性轮换、登出黑名单、强制改密和会话恢复。
- `GET /api/auth/current-user` 返回用户、角色、权限、数据范围、权限版本和菜单树。
- `GET /api/sys/permissions/current` 和 `GET /api/sys/permissions/current-menu` 提供独立权限查询契约。
- 雪花业务 ID 在认证和权限 HTTP 边界以字符串返回。
- JWT 认证过滤器把当前权限集合装配为 Spring Security authorities。
- 前端 `useAuthStore` 保存 `roles`、`permissions`、`menus`、`dataScope` 和 `permissionVersion`，刷新页面后通过当前用户接口恢复。
- 一级导航已经根据服务端菜单树隐藏无权入口。
- 考勤、薪资和报表 Controller 已使用 `@PreAuthorize` 执行最终功能鉴权。
- 权限变更会递增角色 `permission_version` 和关联账号 `token_version`，使旧 Token 失效。
- 审批催办、超时升级、Outbox 领取、重试、`DEAD`、人工重投、运维页面和统计能力已完成。
- 审批通知消费者已合入 `dev`，使用事件 ID 幂等调用通知公开 Service。
- 文件模块已提供失败关闭的 `BusinessResourceAccessPolicy` 组合授权基础设施。
- `V20260716110000__permission_seed_route_menus_and_role_inheritance.sql` 已合入 `dev`、登记到 `db-migrations`，并在共享库成功执行。

### 2.2 尚未完成

- HR 未获得 `menu:salary`，登录后看不到薪资管理一级菜单。
- HR 只有本人工资条权限，没有薪资账套、薪资项、批次和发布能力。
- HR 报表权限未覆盖部门视图、薪资成本和决策视图。
- 考勤、薪资、报表二级导航多数固定渲染，没有按权限集合过滤。
- 薪资和报表写操作按钮多数没有前端权限可见性控制。
- `/attendance/*`、`/salary/*` 和 `/reports` 的前端直接路由未统一使用菜单/权限守卫。
- 审批附件没有注册审批业务资源授权策略，审批页面附件区域仍是待接入状态。
- 通知接口已有 JWT、`notify:*` 和接收人归属校验，但前端通知铃铛仍是占位入口。
- 审批通知消费者默认关闭，尚无启用后的真实消息送达验收记录。
- 原 V1 计划的阶段 9 状态已滞后，需要在上述能力验收后回写。

## 3. HR 权限核对结果

共享库中 `HR_SPECIALIST` 当前实际权限如下。

### 3.1 考勤

| 能力 | 稳定权限码 | 当前状态 |
| --- | --- | --- |
| 考勤一级菜单 | `menu:attendance` | 已有 |
| 考勤组、日历和排班管理 | `att:group:manage` | 已有 |
| 打卡记录查看 | `att:record:view` | 已有 |
| 月报生成、复核及重算 | `att:summary:review` | 已有 |
| 请假、加班、补卡本人入口 | `att:leave:apply`、`att:overtime:apply`、`att:repair:apply` | 已有 |

考勤基础权限满足本轮要求。前端仍需按 `att:group:manage`、`att:record:view` 和 `att:summary:review` 分别过滤二级页签及按钮。

### 3.2 薪资

| 能力 | 稳定权限码 | 当前状态 | V2 目标 |
| --- | --- | --- | --- |
| 薪资一级菜单 | `menu:salary` | 缺失 | 授予 HR |
| 薪资账套管理 | `salary:account:manage` | 缺失 | 授予 HR |
| 薪资项管理 | `salary:item:manage` | 缺失 | 授予 HR |
| 创建与查询批次 | `salary:batch:create`，查询接口接受批次相关权限之一 | 缺失 | 授予 HR |
| 计算批次 | `salary:batch:calculate` | 缺失 | 授予 HR |
| 提交审批 | `salary:batch:submit` | 缺失 | 授予 HR |
| 查询和复核批次 | `salary:batch:audit` | 缺失 | 授予 HR |
| 发布工资条 | `salary:payslip:publish` | 缺失 | 授予 HR |
| 查看本人工资条 | `salary:payslip:view` | 已有 | 保留 |

当前 HR 看不到薪资菜单的直接原因是 `V20260716110000` 只把 `menu:salary` 分配给财务和 CEO。该迁移已执行，禁止修改；需要 `db-migrations` 新迁移，不要修改现有 `V*.sql`。

### 3.3 报表

| 能力 | 稳定权限码 | 当前状态 | V2 目标 |
| --- | --- | --- | --- |
| 报表一级菜单 | `menu:reports` | 已有 | 保留 |
| HR 概览 | `report:hr:view` | 已有 | 保留 |
| 部门报表 | `report:dept:view` | 缺失 | 授予 HR |
| 考勤报表及导出 | `report:attendance:export` | 已有 | 保留 |
| 薪资成本与薪资导出 | `report:salary:export` | 缺失 | 授予 HR |
| 决策视图 | `report:decision:view` | 缺失 | 授予 HR |
| 数据质量 | `report:data-quality:view` | 已有 | 保留 |
| 个人报表 | `report:personal:view` | 已有 | 保留 |

薪资成本接口当前接受 `report:decision:view` 或 `report:salary:export`。V2 同时授予两项，以满足 HR 对薪资成本和决策报表的要求；数据范围仍由后端和组织模块共同裁决。

## 4. PersonC 稳定权限契约

### 4.1 前端契约

PersonC 前端复用以下现有字段，不新增第二套权限接口：

```text
roles: string[]
permissions: string[]
menus: PermissionMenu[]
dataScope: string
permissionVersion: number
```

数据来源：

- 登录：`POST /api/auth/login`
- 会话恢复：`GET /api/auth/current-user`
- 独立核对：`GET /api/sys/permissions/current`

前端要求：

- 一级菜单以 `menus` 为准。
- 二级页签和操作按钮以 `permissions` 为准。
- 直接访问无权路由显示明确 403，不显示空白页面，也不发起敏感数据请求。
- 权限集合为空时全部失败关闭，不退化为默认 HR 或默认管理员能力。
- 页面刷新、Access Token 刷新后权限集合保持一致。
- 权限版本变化导致旧 Token 失效后，前端清理会话并重新登录，不继续使用旧菜单缓存。

### 4.2 后端契约

PersonC 后端使用现有认证上下文：

- `AuthPrincipal`：Controller 的登录身份、角色和权限集合。
- `CurrentUserProvider` / `CurrentUser`：应用服务和横向集成的当前用户上下文。
- `PermissionApplicationService` 或已公开的数据范围服务：需要完整权限上下文时使用。
- `DataScopeApplicationService`：把功能权限与组织模块 B 的范围投影组合为最终数据范围。

PersonC 不得注入认证或权限 Mapper、Entity，不得查询 `sys_user`、`sys_role`、`sys_permission` 等表，也不得 HTTP 自调用认证接口。

### 4.3 A、B、PersonC 责任划分

| 责任方 | 负责 | 不负责 |
| --- | --- | --- |
| 认证权限模块 A | 用户 ID、员工 ID、角色、功能权限、菜单、权限版本、Token 失效和公共上下文 | 组织树计算、PersonC 业务数据查询 |
| 组织模块 B | 当前员工部门、部门层级、下级部门、有效员工归属和范围投影 | 登录、角色分配、前端菜单 |
| PersonC | 声明所需权限、消费公共上下文、后端 `@PreAuthorize`、本模块数据归属、前端可见性 | 复制 RBAC、直查认证权限表、推断组织范围 |

当组织投影不可用或身份不一致时，数据范围必须拒绝，不能降级为全量。

## 5. V2 实施阶段

### 阶段 V2-0：冻结契约和基线

任务：

1. 以最新 `dev` 和共享库权限结果生成 HR 权限快照。
2. 固定 `att:*`、`salary:*`、`report:*` 为稳定权限码。
3. 固定认证和权限 HTTP 响应字段，不新增 PersonC 专用重复 DTO。
4. 固定 A/B/PersonC 边界和失败关闭语义。
5. 建立“无审批委托”静态检查清单。

完成标准：代码、迁移、文档和 PersonC 使用相同的权限码与角色名称。

### 阶段 V2-1：补齐 HR 权限和菜单

任务：

1. 在 `db-migrations` 创建高于当前最大版本的权限迁移。
2. 只新增 HR 缺失的 `menu:salary`、薪资和报表角色关联，不重建已有权限资源。
3. 使用 `NOT EXISTS` 保证重复环境可安全执行。
4. 递增 `HR_SPECIALIST.permission_version`。
5. 递增关联 HR 账号 `token_version`，使旧 Token 失效。
6. 先合入 `db-migrations`，再 PR 到 `dev`，最后由约定环境启动后端执行 Flyway。

完成标准：

- Flyway 历史记录成功。
- HR 的权限上下文包含本计划薪资和报表目标权限。
- HR 菜单树包含 `/salary`。
- 普通员工和无关角色没有因迁移获得 HR 管理权限。
- 旧 HR Token 失效，重新登录后获得新权限和菜单。

### 阶段 V2-2：稳定向 PersonC 下发当前权限

任务：

1. 为登录、当前用户和权限上下文补 HR 完整权限集合回归测试。
2. 验证 `permissions`、`menus`、`roles` 和 `permissionVersion` 在三个响应中的一致性。
3. 验证 JWT authorities 与权限上下文一致。
4. 增加 PersonC 后端使用 `CurrentUserProvider` 的契约测试，不访问认证 Mapper。
5. 使用组织模块 B 的公开投影验证 HR、部门主管和普通员工的数据范围差异。

完成标准：PersonC 前后端只依赖公开契约即可得到当前身份和功能权限；组织范围缺失时明确拒绝。

### 阶段 V2-3：前端菜单、页签、路由和按钮权限化

任务：

1. 保留服务端菜单树驱动的一级导航。
2. 为 `/attendance/*`、`/salary/*`、`/reports` 增加统一路由守卫。
3. 考勤二级入口按以下权限显示：
   - 考勤组、日历、排班：`att:group:manage`
   - 打卡记录：`att:record:view`
   - 月报生成与复核：`att:summary:review`
4. 薪资二级入口按以下权限显示：
   - 账套：`salary:account:manage`
   - 薪资项：`salary:item:manage`
   - 批次：任一批次查询、计算、提交或复核权限
5. 报表视图按 `report:hr:view`、`report:dept:view`、`report:attendance:export`、`report:salary:export`、`report:decision:view` 分别显示。
6. 新建、计算、提交、发布、导出、忽略数据质量等按钮按后端相同权限隐藏；只有已具备权限但因业务状态不可操作时才使用禁用状态。
7. 无权限直接访问显示 403，并避免先请求后隐藏。
8. 不按角色编码硬编码 UI；全部使用当前用户权限集合。

完成标准：

- HR 登录后可见薪资一级菜单和允许的二级入口。
- 普通员工看不到薪资管理菜单、管理页签和写按钮。
- HR、部门主管、财务和 CEO 看到的报表视图与权限集合一致。
- 浏览器刷新后菜单、页签和按钮状态不闪现越权内容。
- 后端 `@PreAuthorize` 保持不变并继续作为最终校验。

### 阶段 V2-4：审批附件授权

前置条件：使用文件模块现有 `BusinessResourceAccessPolicy`，不修改文件 Mapper、Entity 或表。

任务：

1. 冻结审批附件 `businessType` 和业务 ID 语义。
2. 审批模块公开只读的流程附件访问判定 Service/Facade。
3. 在独立集成层注册审批业务资源访问策略。
4. 访问范围与审批详情一致：申请人、当前审批人、历史审批人及通过数据范围校验的角色可查看。
5. 只有符合业务规则的申请人可绑定暂存附件；无关用户不能通过猜测附件 ID 绑定或读取。
6. 审批详情接入真实附件列表、预览和下载状态。
7. 未接入前继续显示明确不可用状态，不伪造附件。

完成标准：申请人/审批人/HR/无关用户/已删除流程的正反向测试通过；下载仍由文件模块签名并审计。

### 阶段 V2-5：通知中心鉴权与审批通知真实送达验收

任务：

1. 保留通知接口的全局 JWT 认证，不把通知接口加入匿名白名单。
2. 前端通知铃铛、消息列表和已读操作分别使用 `notify:message:view`、`notify:message:read` 控制；无权限时不请求接口。
3. 通知模板和发送日志管理继续使用 `notify:template:manage`、`notify:log:view`，不因登录成功自动开放。
4. 验证消息列表、未读数量、单条已读和全部已读只作用于当前 `receiverUserId`。
5. 确认审批通知模板和待投递事件编码一致。
6. 在独立验收库或独立 schema 中启用 `PROCESS_NOTIFICATION_ENABLED=true`；不得在仍有历史 `PENDING` 事件的共享库中首次直接开启。
7. 验证催办和超时升级事件从 `PENDING` 到 `PROCESSING` 再到 `PUBLISHED`。
8. 验证通知消息接收人为当前审批人，`eventId` 作为通知幂等键。
9. 验证重复投递不产生重复站内信。
10. 验证模板缺失、通知拒绝和租约过期进入既有重试/`DEAD` 语义。
11. 验收后清理隔离数据并记录实际结果。

完成标准：计划文档不再把“Outbox 已记录”描述为“通知已送达”；只有通知中心返回 `ACCEPTED` 且 Outbox 成为 `PUBLISHED` 才算成功。

### 阶段 V2-6：联合回归与文档收口

任务：

1. 后端执行 `mvn test` 和 `mvn -DskipTests package`。
2. 前端执行现有的 lint、typecheck、测试和生产构建；不存在的命令明确记录。
3. 使用 HR、财务、部门主管、CEO、员工和无角色账号做权限矩阵验收。
4. 覆盖登录、刷新、旧 Token 失效、菜单、直接路由、二级页签、按钮和后端 403。
5. 覆盖 PersonC 对身份、角色、权限和组织数据范围的消费。
6. 覆盖审批附件和通知真实送达。
7. 更新 V1 当前状态、权限 API、认证 API 和 PersonC 集成说明。

完成标准：代码、共享库、文档和真实页面结果一致，不存在只在前端生效或只在迁移文件中存在的权限。

## 6. 详细验收矩阵

| 场景 | 前端预期 | 后端预期 |
| --- | --- | --- |
| HR 登录 | 显示考勤、薪资、报表菜单 | 当前用户响应包含目标权限 |
| HR 进入薪资账套 | 显示账套页和维护按钮 | `salary:account:manage` 通过 |
| HR 计算并提交批次 | 显示计算、提交操作 | 对应 `@PreAuthorize` 通过，数据范围正确 |
| HR 发布工资条 | 显示发布操作 | `salary:payslip:publish` 通过 |
| HR 查看全部报表视图 | 只显示已授权视图 | 每个接口按 `report:*` 独立校验 |
| 普通员工访问 `/salary` | 菜单隐藏，直接访问 403 | 薪资管理接口返回 403 |
| 部门主管访问薪资成本 | 入口隐藏 | 后端返回 403 |
| 权限迁移执行后使用旧 HR Token | 清理会话并引导重登 | Token 版本不一致，返回 401 |
| PersonC 查询组织范围 | 不自行计算范围 | A 提供身份权限，B 提供组织投影 |
| 无角色账号 | 无业务菜单和按钮 | 空权限、`dataScope=NONE` |
| 无关用户猜测审批附件 ID | 不展示入口 | 文件和审批授权拒绝 |
| 审批催办通知成功 | 可展示已送达结果或消息 | Outbox `PUBLISHED` 且通知幂等 |

## 7. 数据库与提交顺序

1. 任何 HR 角色权限修复都必须创建新的高版本迁移。
2. 需要 `db-migrations` 新迁移；不要修改现有 `V*.sql`。
3. 数据库迁移、后端契约、前端权限化、审批附件、通知验收和文档分别提交。
4. 推荐提交顺序：

```text
feat(权限): 补齐 HR 薪资与报表权限
test(权限): 增加 PersonC 当前权限上下文回归
fix(前端): 按权限过滤业务路由页签与按钮
feat(审批): 接入审批附件访问授权
test(审批): 验收审批通知真实送达
docs(权限): 更新 PersonC 联调与 V2 验收结果
```

5. 数据库提交先进入 `db-migrations`，再由 PR 合入 `dev`；依赖新权限的页面验收必须在迁移执行后进行。
6. 不提交 `.env`、数据库连接串、Token、真实账号密码或共享库业务数据。

## 8. 延后项

- 审批委托、转交、转让、改派：明确不做，不进入后续排期。
- 异步业务回调状态机：需要业务模块先确认中间状态、补偿、人工重试和查询语义。
- 新权限码前缀别名：不做；继续使用 `salary:*` 和 `report:*`。
- PersonC 自建权限缓存或复制角色表：不做；复用 A 的当前用户上下文和权限版本。

## 9. V2 总完成标准

- HR 登录后稳定看到薪资管理菜单。
- HR 具备计划列出的考勤、薪资和报表权限，且共享库结果与接口响应一致。
- PersonC 前后端稳定获得当前用户身份、角色、权限和权限版本。
- 一级菜单、直接路由、二级页签和操作按钮均遵守权限集合。
- 所有敏感接口继续由后端 `@PreAuthorize` 和数据归属校验兜底。
- 组织数据范围由 B 提供，A 只负责准确传递身份和权限，PersonC 不越过模块边界。
- 审批附件完成真实授权、预览和下载闭环。
- 审批通知完成启用后的真实送达与幂等验收。
- 前后端不存在审批委托入口或实现。
- V1、V2、API 文档、迁移、测试和真实页面状态一致。
