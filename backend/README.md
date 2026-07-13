# 后端 MVC 约定

调用链固定为 `Controller → Service → ServiceImpl → Mapper → MySQL`。

- `controller`：HTTP 接口、参数校验和 `Result<T>` 响应。
- `service` / `service.impl`：业务接口与实现；事务只能放在业务服务。
- `mapper`：MyBatis-Plus Mapper；复杂 SQL 置于 `resources/mapper`。
- `entity`：一张业务表对应一个持久化实体。
- `dto`：请求与服务入参；`vo`：返回给前端的视图模型。

后续新增类按业务名称置于上述各层的子包中，例如 `controller.employee`、`service.employee`、`dto.employee`。禁止 Controller 直接调用 Mapper。
