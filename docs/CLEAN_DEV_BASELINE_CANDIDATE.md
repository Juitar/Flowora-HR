# Flowora HR Clean Development Baseline Candidate

## Status

- Candidate branch: `chore/clean-dev-baseline-candidate`
- Frozen source: `dev-juitar@8e532bac8a0d357e264cb925e349ee2111c93695`
- Candidate version: `20260718000700`
- Target database: `flowora_hr_dev_clean`
- Database execution: completed against `flowora_hr_dev_clean`
- Flyway state: current version `20260718000700`, baseline success `1`
- Runtime verification: completed against the user-controlled backend on port `8080`

The candidate was reviewed locally, used to initialize the clean shared database, and is ready to enter the formal migration branch. It has not modified any historical B/V migration.

## Files And Sources

`B20260718000700__flowora_hr_clean_baseline.sql` contains:

- 95 table definitions extracted from the DDL portion of `B20260717110000__flowora_hr_baseline.sql`.
- The final `department.code CHAR(2)` constraint from `V20260717173000__organization_normalize_department_codes.sql`.
- The final `dept_code CHAR(2)` definitions from `V20260717173001__employee_rekey_test_employee_numbers.sql`.
- Six roles, permissions, menus, field policies, role-permission bindings, and notification templates from the frozen contract snapshot.
- Six base departments, six department organization nodes and relations, three positions, and the required organization revision singleton.

The candidate deliberately excludes all users, employees, attendance, salary, approval, transfer, attachment, notification message/log, audit, and report records. Dictionary tables are intentionally empty because the frozen source has no authoritative dictionary seed.

`generate_clean_baseline.py` reproduces the candidate from the frozen sources. `audit_clean_baseline.py` enforces the table count, Entity coverage, seed allowlist, expected seed counts, final schema deltas, and absence of destructive or snapshot-mutation statements.

`Initialize-CleanDevDatabase.ps1` is an operational bootstrap tool. Its default mode is audit-only. Execute mode requires the exact database confirmation name, creates only `flowora_hr_dev_clean`, runs Flyway 11.7.2 with JDK 21, and then creates one environment-specific employee identity in a transaction. It never creates the administrator; the application-owned `AUTH_BOOTSTRAP_ADMIN_*` initializer remains responsible for that account.

## Review And Execution Order

1. Re-run the generator and verify it produces no diff.
2. Run the static audit and review every allowed seed table.
3. Integrate the approved candidate into the formal migration chain.
4. Correct the local environment so `SPRING_FLYWAY_TARGET` is a standalone key. It must not appear in the JDBC query string.
5. Run the initializer without `-Execute`; confirm the audit-only report contains no secret values.
6. After a separate database execution approval, run with `-Execute` and the exact confirmation name.
7. Let the tool run Flyway `info`, `migrate`, `validate`, and final `info`; do not use `repair`.
8. Let the tool create the minimal employee identity and update only the local `DB_URL` database name and standalone Flyway target.
9. Start the backend with the administrator bootstrap environment enabled and perform login/menu checks.

## Verification Commands

From the repository root:

```powershell
python backend/scripts/generate_clean_baseline.py
python backend/scripts/audit_clean_baseline.py

& backend/scripts/Initialize-CleanDevDatabase.ps1
```

The static audit must report:

```text
tables=95
entity_tables=94
forbidden_seed_tables=0
drop_update_delete_replace=False
audit=PASS
```

The execute invocation requires environment-specific employee values and prompts for the password securely:

```powershell
& backend/scripts/Initialize-CleanDevDatabase.ps1 `
  -Execute `
  -ConfirmDatabaseName flowora_hr_dev_clean `
  -EmployeeNo <YYYY01NNN> `
  -EmployeeName <name> `
  -EmployeeEmail <email> `
  -EmployeeMobile <mobile> `
  -EmployeeHireDate <yyyy-MM-dd>
```

Do not run the execute command until the candidate has entered the formal migration chain and database execution has been separately approved.

## Execution Result

- `flowora_hr_dev_clean` contains 95 application tables plus `flyway_schema_history`.
- Flyway applied only `B20260718000700__flowora_hr_clean_baseline.sql`; all earlier B/V files are below baseline.
- Flyway 11.7.2 reports current version `20260718000700`, validates 63 resolved migrations, and reports no migration necessary.
- Baseline seeds, one minimal employee identity, and the bootstrap administrator are present. The only runtime records are two normal login-log rows created by the verification requests.
- Local `DB_URL` points only to `flowora_hr_dev_clean`; `SPRING_FLYWAY_TARGET=20260718000700` is a separate key.
- No `repair` was run and neither `flowora_hr` nor `flowora_hr_recovered` was modified.

## Runtime Result

The user-controlled backend startup created the `admin` account and its `SYSTEM_ADMIN` binding. Administrator and employee logins both succeeded; their current-user and menu endpoints returned the expected role and menu trees. The employee profile endpoint works and returns empty attendance and payslip data. Detailed evidence is recorded in `CLEAN_DEV_DATABASE_DELIVERY.md`.
