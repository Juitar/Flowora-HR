# Flowora HR 协作与审查约束

本文件约束仓库中的编码代理与自动审查代理。后端任务还必须阅读
[`docs/BACKEND_AGENTS.md`](docs/BACKEND_AGENTS.md)，前端任务还必须阅读
[`docs/FRONTEND_AGENTS.md`](docs/FRONTEND_AGENTS.md)。若规则冲突，以当前任务、模块详细设计和已确认的团队约定为准。

## 模块边界与责任

- 后端是模块化单体：`Controller -> Service -> ServiceImpl -> Mapper -> MySQL`。
- 业务代码归属 `backend/src/main/java/com/flowora/hr/modules/<module>`；模块之间只通过公开的 Service、Facade、DTO 或事件协作，禁止 HTTP 自调用及跨模块直连 Mapper、Entity 或表。
- 审查与修复应限制在当前 PR 的模块。发现其他模块或公共契约问题时，留下可执行评论并等待对应负责人确认，不顺手大范围重构。
- Entity 只用于持久化；HTTP 请求使用 DTO，响应使用 VO/视图模型。

## 数据库与 Flyway：最高优先级

- `backend/src/main/resources/db/migration/V*.sql` 是版本化迁移。**绝不修改、删除、重命名已经提交或可能已应用的历史迁移。**
- 共享数据库的结构变更只通过 `db-migrations` 分支提交新的、唯一版本的
  `VyyyyMMddHHmmss__<module>_<action>_<object>.sql`。不使用 GitHub Action；由约定环境启动后端执行 Flyway。
- 发现表结构、字段、索引或约束问题时：审查必须说明影响，并标记“需要 `db-migrations` 新迁移”；不得在功能 PR 中自动改历史 SQL 或手工改云端数据库。
- 若数据库结构正确而 Java 映射错误，优先修复 Entity 的 `@TableField`、DTO/VO、Mapper 或查询；不要通过改表迁就错误的代码。
- 新迁移成功执行并同步到业务分支前，不部署依赖新字段的业务代码。

## Copilot 审查与自动修复边界

- 优先报告可复现的 P0/P1 问题：鉴权/数据归属、Entity-表字段不一致、逻辑删除过滤、幂等、异步流终态、空值与重试补偿、敏感数据和审计。
- 可自动修复：仅影响当前模块的 Java/测试问题，且不改变数据库、公开 API、权限语义、跨模块契约、依赖或配置；修复必须附带或更新回归测试。
- 只能评论、不得自动修复：所有 SQL/迁移、表结构、公开 API 字段或路径、权限标识、跨模块调用、`pom.xml` 依赖、运行时配置、密钥和 `.env`。
- 对数据库评论使用明确结论：`需要 db-migrations 新迁移；不要修改现有 V*.sql。`
- 不因格式偏好提出低价值评论；评论应说明触发条件、影响与最小修复方向。

## 安全与验证

- 不提交 `.env`、数据库连接串、Token、模型密钥、证书或生产数据。
- 所有受保护接口在后端校验权限与数据归属；前端隐藏菜单不能替代鉴权。
- 未显式启用 MyBatis-Plus 逻辑删除时，查询和批量更新必须显式处理 `is_deleted = 0`。
- 使用 Java 21。后端代码改动至少执行 `mvn test`；涉及依赖、打包或装配时执行 `mvn package`。
- Git 提交使用中文 Conventional Commit，例如 `fix(通知): 过滤已删除的发送日志`。
