# 未登记 Flyway 草案

本目录中的 SQL 不在 Spring Boot 的 `classpath:db/migration` 扫描路径内，不会被应用自动执行。

当前没有存放在本目录的 `PENDING__` SQL 草案，也没有尚未登记的审批正式候选迁移。

已完成登记：

- `PENDING__auth_add_account_management_permission.sql` → `V20260715101608__auth_add_account_management_permission.sql`
- `PENDING__process_create_approval_tables.sql` → `V20260715101609__process_create_approval_tables.sql`
- `PENDING__process_add_urge_outbox.sql` → `V20260715113419__process_add_urge_outbox.sql`
- `V20260715143030__process_add_timeout_escalation.sql`
- `V20260715152603__process_add_outbox_delivery.sql`

账号管理与审批基础迁移已进入 `db-migrations`，并在共享测试库以 Flyway rank 19、20 成功执行。催办迁移已通过提交 `1fd332e` 登记，并以 Flyway rank 22 成功执行。超时升级迁移已通过提交 `c9f9913` 登记、通过 PR #8 合入 `dev`，并以 Flyway rank 23 成功执行。可靠投递迁移已通过提交 `f69a6f1` 登记、通过 PR #9 合入 `dev`，并以 Flyway rank 24 成功执行；新列、`PROCESSING` 约束、租约索引和系统管理员权限授权均已核对。

正式登记前必须：

1. 同步目标分支并重新扫描 `backend/src/main/resources/db/migration` 的最大版本和重复版本。
2. 在团队迁移登记渠道声明模块、目标表、权限资源 ID、计划执行时间和负责人。
3. 重新核对权限 ID、约束名、索引名及目标表是否已被其他模块占用。
4. 为每份草案分配登记时刻的唯一时间戳版本名，并移动到正式迁移目录。
5. 将迁移和依赖它的代码作为同一组提交推送，再按排他窗口执行。

禁止直接把 `PENDING__` 文件复制到共享数据库执行，也禁止在登记前启动会扫描到其正式版本的后端实例。
