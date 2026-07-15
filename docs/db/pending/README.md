# 未登记 Flyway 草案

本目录不在 Spring Boot 的 `classpath:db/migration` 扫描路径内，文件不会被应用自动执行。

当前候选迁移：

- `PENDING__notification_seed_process_templates.sql`：为审批催办和超时升级创建两条站内信模板。

登记前必须先同步最新 `db-migrations`，重新检查正式版本号、模板主键和模板代码唯一性。迁移合入 `dev` 并在目标数据库成功执行后，才可设置 `PROCESS_NOTIFICATION_ENABLED=true`；登记前保持默认关闭，审批 Outbox 事件继续停留在 `PENDING`，不会消耗重试次数。
