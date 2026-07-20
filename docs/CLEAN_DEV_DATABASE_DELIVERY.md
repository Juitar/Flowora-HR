# Flowora HR Clean Development Database Delivery

## Scope

- Frozen source: `dev-juitar@8e532bac8a0d357e264cb925e349ee2111c93695`
- Database: `flowora_hr_dev_clean`
- Baseline for future clean initialization: `B20260720111719__flowora_hr_clean_baseline.sql`
- Flyway: Maven plugin `11.7.2`, JDK 21
- Historical B/V files changed: none
- Flyway repair: not used
- Old databases read or written during initialization: none

## Delivered Files

- `backend/src/main/resources/db/migration/B20260720111719__flowora_hr_clean_baseline.sql`
- `backend/scripts/generate_clean_baseline.py`
- `backend/scripts/audit_clean_baseline.py`
- `backend/scripts/Initialize-CleanDevDatabase.ps1`
- `docs/CLEAN_DEV_BASELINE_CANDIDATE.md`
- `docs/CLEAN_DEV_DATABASE_DELIVERY.md`

## Structure And Seed Sources

The baseline contains 96 table definitions: 95 extracted from the DDL portion of `B20260717110000__flowora_hr_baseline.sql`, plus `process_task_candidate`. It applies the final two-digit department-code and employee-number schema from `V20260717173000__organization_normalize_department_codes.sql` and `V20260717173001__employee_rekey_test_employee_numbers.sql`, and the schema-only task-candidate delta from `V20260718224528__process_add_role_task_candidates.sql`.

The 2026-07-20 candidate has passed deterministic generation and static audit but has not been applied to a database. The database, Flyway, identity and runtime evidence below records the historical `B20260718000700` execution only and must not be treated as execution evidence for the superseding baseline.

`B20260720111719` is only for future empty-schema initialization. Existing schemas continue through the immutable ordinary `V*` chain, including `V20260718224528`; they must not execute the new baseline as an upgrade.

Authorization, menus, field policies, role bindings, and notification templates come from the frozen baseline contract. Base organization data is limited to six departments, their organization nodes and relations, three positions, and one organization revision. Dictionary tables intentionally remain empty.

## Historical Database Evidence: B20260718000700

Exact database counts after initialization:

| Item | Count |
| --- | ---: |
| Application tables | 95 |
| Flyway history tables | 1 |
| Departments | 6 |
| Base department organization nodes | 6 |
| Base department organization relations | 6 |
| Positions | 3 |
| Organization revisions | 1 |
| Roles | 6 |
| Permissions | 106 |
| Menu permissions | 12 |
| Role field permissions | 89 |
| Role permissions | 343 |
| Notification templates | 11 |
| Dictionary types/items | 0 / 0 |

The only non-empty application tables immediately after initialization were the approved seed tables plus the minimal identity tables: one employee, one personal profile, one work profile, one employee organization node/relation, one account, one `EMPLOYEE` role binding, and one employee-number sequence.

An exact `COUNT(*)` was executed for all 96 tables including Flyway history. Before runtime verification, 79 tables were empty. After the two real login checks, 78 tables remain empty and `sys_login_log` contains exactly two records created by those checks. No old data was imported: approval/process, attendance, salary and payslip, attachment, notification message/send log, system audit, report snapshot, AI session/message/log, and personnel-change process tables all remain zero.

## Historical Flyway Evidence: B20260718000700

`flyway_schema_history` contains one successful row:

| Version | Type | Script | Success |
| --- | --- | --- | ---: |
| `20260718000700` | `SQL_BASELINE` | `B20260718000700__flowora_hr_clean_baseline.sql` | 1 |

Flyway 11.7.2 reported:

```text
Current version of schema `flowora_hr_dev_clean`: 20260718000700
Schema `flowora_hr_dev_clean` is up to date. No migration necessary.
Successfully validated 63 migrations.
```

MySQL 8.4 is newer than Flyway 11.7.2's latest tested MySQL version (8.1), so Flyway emits an upgrade recommendation. Migration, validation, and repeat no-op migration all completed successfully.

## Historical Identity And Authorization Evidence: B20260718000700

The minimal employee number is `202601001`. Its account, employee/profile/work records, organization binding, `EMPLOYEE` role binding, and sequence each exist exactly once. The stored BCrypt hash has the expected format and was verified against the runtime-supplied unified initial password without printing or persisting plaintext.

Static RBAC joins prove:

- `SYSTEM_ADMIN`: 64 active permissions; menus include dashboard, system management, and role management.
- `EMPLOYEE`: 35 active permissions; menus include dashboard and personal center.

The administrator is intentionally created by `BootstrapAdminInitializer`, not by SQL. After the user-controlled startup, one `admin` account and one active `SYSTEM_ADMIN` binding exist. Local `AUTH_BOOTSTRAP_ADMIN_*` values are enabled and configured.

## Historical Local Configuration: B20260718000700

The ignored local `backend/.env` points `DB_URL` to `flowora_hr_dev_clean`. `SPRING_FLYWAY_TARGET=20260718000700` is a standalone key and is not embedded in the JDBC query string. Database administrator credentials were removed after database creation; no secret is tracked by Git.

Password-free JDBC example:

```text
jdbc:mysql://<host>:3306/flowora_hr_dev_clean?<existing-non-secret-options>
```

## Historical Runtime Verification: B20260718000700

The user started the backend on port `8080`; no service process was started or stopped by this delivery work.

1. Bootstrap created one `admin` account and its active `SYSTEM_ADMIN` binding.
2. Administrator login, `/api/auth/current-user`, and `/api/sys/permissions/current-menu` all succeeded. The returned menu tree includes dashboard and system management.
3. Employee `202601001` login, current-user, and current-menu endpoints all succeeded. The returned menu tree includes dashboard and personal center.
4. `/api/profile/me` returned the employee's account, personal, and work information. `/api/profile/me/attendance?month=2026-07` returned zero records, and `/api/profile/me/payslips?year=2026` returned an empty list.

The runtime checks used the existing service only. They created two normal login-log rows; they did not create business or audit records.
