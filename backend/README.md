# 后端开发约定

完整的 Agent 协作规范见 [`../docs/BACKEND_AGENTS.md`](../docs/BACKEND_AGENTS.md)。后端统一采用**模块优先、模块内分层**。

调用链固定为 `Controller → Service → ServiceImpl → Mapper → MySQL`。新模块置于 `com.flowora.hr.modules.<domain>`，并在模块内按 `controller`、`service`、`service.impl`、`dto`、`vo`、`entity`、`mapper` 等职责分层。

- `controller`：HTTP 接口、参数校验和 `Result<T>` 响应；禁止直接调用 Mapper。
- `service` / `service.impl`：业务接口与实现；事务和跨模块编排只放在业务服务。
- `mapper`：MyBatis-Plus Mapper；复杂 SQL 置于 `resources/mapper`。
- `entity`：一张业务表对应一个持久化实体；不得直接作为 API 模型。
- `dto`：请求与服务入参；`vo`：返回给前端的视图模型。

模块间只能通过导出的 Service/Facade、DTO 或领域事件协作，禁止跨模块直接访问对方表、Mapper、Entity、实现类或 HTTP Controller。

每个 Mapper 接口显式标注 `@Mapper`，不使用覆盖整个 `modules` 根包的宽泛扫描。

## 本地联调启动清单

启动前确认本机 `.env` 已提供 MySQL、Redis、MinIO、认证和邮件所需变量；不得将其值提交到仓库。邮件使用
`MAIL_HOST`、`MAIL_PORT`、`MAIL_USERNAME`、`MAIL_PASSWORD`、`MAIL_FROM`、`MAIL_SMTP_SSL_ENABLE`、
`MAIL_SMTP_STARTTLS_ENABLE`、`MAIL_SMTP_STARTTLS_REQUIRED` 和可选的 `MAIL_TEST_CONNECTION`。

为避免覆盖现有开发实例，可使用 JDK 21 以独立端口启动：

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

启动后检查 `GET /actuator/health` 与 `GET /api/system/health`；文件联调还需要 MinIO 可用，邮件联调需要一个具有
`sys_user.email` 的真实接收人和对应的权限账号。
