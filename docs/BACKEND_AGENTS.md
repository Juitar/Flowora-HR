# Flowora HR 后端开发规范

> 本文件约束 Codex、Claude Code、Cursor 等 AI 编程代理在 `backend/` 中的开发行为。开始任何后端任务前，必须先阅读本文件、相关模块系分和现有实现。

## 1. 工程基线与规则优先级

当前工程采用 Java 21、Spring Boot 3.5、Spring Security、MyBatis-Plus、MySQL、Redis、Flyway、MinIO 与 Maven。后端运行在 `localhost:8080`；前端开发环境把 `/api` 代理到该地址。

规则按以下优先级执行：

1. 当前任务的明确要求
2. `HRMS-Docks/定稿文档/后端` 中对应的模块详细系分
3. 后端总说明书
4. 本文件与 `backend/README.md`
5. 当前已存在的代码和配置

高优先级规则与低优先级规则冲突时，以高优先级为准。设计文档与已运行的公共接口、表结构或前端契约冲突时，先报告冲突并等待确认；不得自行改写契约或臆造业务规则。

## 2. 现有基础设施必须复用

- 对外响应统一使用 `common.result.Result<T>`：成功使用 `Result.success(data)`，成功业务码为 `0`；业务错误抛出 `BusinessException`，由 `GlobalExceptionHandler` 统一转换。
- 复用 `common.config.SecurityConfig` 提供的 Spring Security 入口；前端菜单隐藏不能替代后端鉴权。
- Mapper 采用显式注册：每个 MyBatis-Plus Mapper 接口必须标注 `@Mapper`。不要新增覆盖整个 `modules` 根包的宽泛 `@MapperScan`，避免把其他接口错误注册为 Mapper。
- 配置来自 `application.yml` 与 `backend/.env`。密钥、连接串和云端配置只保留在本地环境或部署平台，不得提交。
- 表结构和初始化数据只能通过 `src/main/resources/db/migration` 下新增的 Flyway 迁移变更；不得修改已应用的迁移、运行时改表或手工执行未记录的 DDL。

## 3. 新模块组织方式

新业务采用**模块优先、模块内分层**；不要新建全局 `controller`、`service`、`mapper` 的平行业务目录。推荐结构：

```text
com.flowora.hr
├─ common/                         # 跨模块通用能力，不放业务规则
├─ modules/
│  ├─ employee/
│  │  ├─ controller/               # HTTP、校验、Result<T>
│  │  ├─ service/                  # 业务接口与应用服务
│  │  │  └─ impl/                  # 事务与业务编排
│  │  ├─ dto/                      # 请求 DTO、内部命令 DTO
│  │  ├─ vo/                       # 前端响应模型
│  │  ├─ entity/                   # 本模块持久化实体
│  │  ├─ mapper/                   # MyBatis-Plus Mapper
│  │  └─ event/                    # 领域事件、消费者（需要时）
│  ├─ auth/                        # 认证、账号与会话
│  └─ system/                      # 参数、字典、审计、任务和健康检查
└─ FloworaHrApplication.java
```

现有后端骨架已经按该结构对齐。后续新增业务代码必须进入对应 `modules.<domain>`；不得重新建立顶层业务 `controller`、`service`、`entity` 或 `mapper` 包。

## 4. 分层、模块边界与数据访问

- 调用链保持为 `Controller → Service → ServiceImpl → Mapper → MySQL`。Controller 不得直接调用 Mapper；事务仅定义在业务 Service/Application Service。
- Entity 一张业务表一个持久化实体；Entity 不得作为 HTTP 请求或响应模型。请求使用 DTO，响应使用 VO。
- 简单 CRUD 使用 MyBatis-Plus；复杂查询写入 `resources/mapper/**/*.xml`，并保持 SQL 与所属模块清晰对应。
- 每个模块只拥有自己的表、Entity、Mapper 和业务写入逻辑。禁止跨模块直接读写对方表、Mapper、Entity 或 `service.impl`。
- 跨模块只能调用对方明确导出的 Service/Facade 与 DTO，或通过领域事件协作。设计文档中的 internal 路径是契约标识，不是单体内 HTTP 路由；禁止 Controller 或 HTTP 客户端自调用。
- 个人中心仅聚合其他模块能力；文件、通知、审计、报表导出等横向能力按其所属模块复用，不复制实现。

## 5. API、校验与前端联调

- 保持现有 `/api` 前缀、HTTP 方法、字段语义及前端 Axios 契约；未经同步确认不得为前端视觉或便利性改动后端 API。
- Controller 负责参数绑定、`@Valid` 校验、鉴权入口和调用 Service；不承载复杂业务计算、SQL 或跨模块编排。
- 列表接口统一返回 `PageResult<T>` 语义：`total`、`page`、`pageSize`、`records`。分页参数、筛选条件和排序字段必须显式校验，排序字段仅允许后端白名单。
- 新增、修改或删除公开接口时，同时更新对应模块接口文档、权限标识、错误码和前端调用类型；接口尚未实现时不得伪造审批、薪资或权限结果。
- `requestId` 用于跨模块命令和可重试写操作的幂等；事件消费者按 `eventId` 幂等。重复调用必须返回首次处理结果或明确的幂等成功语义。

## 6. 事务、一致性与并发

- 单模块的原子业务写入在同一本地事务内完成；事务边界只包围必须一致的数据修改，不把远程/对象存储/通知等待放进长事务。
- 通知、审计、导出、AI 等非核心异步动作不得回滚已提交的主业务事务。需要可靠投递时使用事件记录/任务表、重试和原事件标识。
- 有并发覆盖风险的更新使用文档规定的版本令牌或乐观锁；读取到的版本必须由写请求回传校验。
- 跨模块业务按文档定义的生效日、状态机、审批回调和补偿规则实现；不能用跨表更新绕过流程。

## 7. 安全、隐私与审计

- 所有受保护接口在后端校验 RBAC、数据范围与字段权限；复用权限中心规则，不在模块中硬编码角色或部门范围。
- 对身份证、银行卡、薪资、合同、Token、密码、验证码等敏感数据执行最小返回和字段脱敏；禁止写入普通日志、异常消息、审计旧值/新值或测试固定数据。
- 登录、权限变更、敏感档案修改、工资条查看、导出与敏感附件下载等动作按模块文档记录审计。审计日志不记录密码、Token、验证码、文件原文或完整敏感值。
- 文件下载必须重新校验原业务对象权限；删除优先逻辑删除及异步清理策略，不绕过附件模块。

## 8. 配置、依赖与运行环境

- 不提交 `backend/.env`、真实 `application-cloud.yml`、私钥、证书、数据库备份或任何密钥。新增配置必须提供无敏感值的 `.example` 说明。
- 本地 Redis 与 MinIO 使用 `deploy/docker-compose.yml` 按需启动；数据库连接、Redis 和 MinIO 参数均从环境变量读取。
- 不为单个功能引入重复框架或大型依赖。新增依赖前先检查 Spring Boot 已管理能力和现有依赖；新增依赖、配置键或外部服务必须在交付说明中列出。

## 9. 每次任务的工作与验证流程

1. 检查相关模块系分、现有模块代码、Flyway 迁移、前端 API 类型、权限和配置。
2. 明确改动所属模块、表拥有者、公开接口、跨模块契约、事务边界和安全影响；存在高影响歧义时先提出问题。
3. 以最小改动实现，不重构无关模块，不删除或覆盖用户已有变更。
4. 至少执行 `mvn test`；涉及依赖、配置、Flyway 迁移、打包或运行时装配时，再执行 `mvn package`。
5. 交付时报告修改文件、接口/迁移/配置影响、实际测试命令与结果，以及未验证项和原因。

## 10. 明确禁止

- Controller 直连 Mapper、跨模块直连数据库表或 Mapper、模块间 HTTP 自调用。
- 为绕过权限、审批、状态机或生效日而直接更新核心业务表。
- 修改已应用 Flyway 迁移、提交环境密钥、将 Entity 直接暴露给前端。
- 伪造成功结果、吞掉异常、把鉴权仅放在前端、在日志中泄露敏感数据。
- 未经任务明确要求的大范围包重构、依赖替换或公共接口变更。
