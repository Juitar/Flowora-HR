# Clean Development Test Accounts

`Seed-CleanDevTestAccounts.ps1` creates the smallest reusable role-fixture set for `flowora_hr_dev_clean`. It is an operational tool, not a Flyway migration and not part of the clean baseline.

## Accounts

| Role | Employee number | Department | Position |
| --- | --- | --- | --- |
| `CEO` | `202601002` | Head office (`01`) | Management |
| `DEPARTMENT_MANAGER` | `202602001` | R&D center (`02`) | Management |
| `HR_SPECIALIST` | `202605001` | HR (`05`) | Support |
| `FINANCE_SPECIALIST` | `202606001` | Finance (`06`) | Professional |

The existing `admin` (`SYSTEM_ADMIN`) and `202601001` (`EMPLOYEE`) accounts remain unchanged. All six accounts use the same password supplied at runtime; no password is stored by the tool.

## Safety Contract

- Defaults to audit-only and can only write after `-Execute` plus the exact target name `flowora_hr_dev_clean`.
- Refuses a JDBC URL for any other database or one with Flyway target embedded in its query string.
- Confirms Flyway baseline `20260718000700`, required roles, departments, positions, organization nodes, actual table columns, clean reserved IDs, employee numbers, sequence state, and R&D manager slot before any write.
- Uses named columns in every insert and writes all four employee closures in one transaction.
- Does not use `INSERT IGNORE`, `REPLACE`, or silent upserts. A duplicate or schema drift stops the operation.
- After the first execution, audit mode verifies the already-installed employee closures, role mappings, sequence values, and R&D manager binding. Execute mode refuses to write the fixture twice.
- Creates no approval, attendance, salary, attachment, notification, report, audit, or AI business data.

## Run

From the repository root, first audit:

```powershell
& backend/scripts/Seed-CleanDevTestAccounts.ps1
```

After reviewing the printed account list, execute once. The password prompt is secure and no secret is printed:

```powershell
& backend/scripts/Seed-CleanDevTestAccounts.ps1 `
  -Execute `
  -ConfirmDatabaseName flowora_hr_dev_clean
```

For automated local use, pass a `SecureString`; do not put the password in a committed script or command history.

Business scenarios should then be created through their module API or UI. This ensures each module's validation, state machine, permissions, and events are exercised rather than bypassed with ad hoc SQL.

## Current Development Database Result

The fixture has been executed once against `flowora_hr_dev_clean`. It created the four accounts above, their BCrypt password hashes, employee/profile/work records, organization relations, role bindings, employee-number sequences, and the R&D manager binding. It created no business documents; approval, attendance, salary, attachment, notification, audit, report, AI, and personnel-change data remain empty.
