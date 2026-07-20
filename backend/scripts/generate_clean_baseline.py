from __future__ import annotations

import re
from pathlib import Path


BASELINE_VERSION = "20260720111719"
ROOT = Path(__file__).resolve().parents[2]
MIGRATIONS = ROOT / "backend/src/main/resources/db/migration"
SOURCE_BASELINE = MIGRATIONS / "B20260717110000__flowora_hr_baseline.sql"
ORGANIZATION_SEED = MIGRATIONS / "V20260714142412__organization_seed_base_data.sql"
PROCESS_TASK_CANDIDATE_MIGRATION = (
    MIGRATIONS / "V20260718224528__process_add_role_task_candidates.sql"
)
TARGET_BASELINE = MIGRATIONS / f"B{BASELINE_VERSION}__flowora_hr_clean_baseline.sql"

SOURCE_TABLE_COUNT = 95
TARGET_TABLE_COUNT = 96

PROCESS_TASK_CANDIDATE_DDL = """CREATE TABLE `process_task_candidate` (
  `id` bigint NOT NULL,
  `task_id` bigint NOT NULL,
  `candidate_user_id` bigint NOT NULL,
  `candidate_employee_id` bigint NOT NULL,
  `role_code` varchar(32) NOT NULL,
  `scope_type` varchar(32) NOT NULL,
  `scope_data_version` int NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_process_task_candidate_user` (`task_id`,`candidate_user_id`),
  KEY `idx_process_task_candidate_user` (`candidate_user_id`,`task_id`),
  CONSTRAINT `fk_process_task_candidate_task` FOREIGN KEY (`task_id`) REFERENCES `process_task` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Role-based approval task candidates';"""

CONTRACT_SEED_TABLES = (
    "sys_role",
    "sys_permission",
    "sys_role_field_permission",
    "sys_role_permission",
)


def extract_insert(sql: str, table: str) -> str:
    marker = f"INSERT INTO `{table}` VALUES "
    start = sql.find(marker)
    if start < 0:
        raise RuntimeError(f"Missing seed table: {table}")

    quote = False
    escape = False
    index = start + len(marker)
    while index < len(sql):
        char = sql[index]
        if quote:
            if escape:
                escape = False
            elif char == "\\":
                escape = True
            elif char == "'":
                quote = False
        else:
            if char == "'":
                quote = True
            elif char == ";":
                return sql[start : index + 1]
        index += 1
    raise RuntimeError(f"Unterminated INSERT for table: {table}")


def final_schema_statements(sql: str) -> list[str]:
    pattern = re.compile(r"CREATE TABLE `([^`]+)` \(.*?\n\) ENGINE=.*?;", re.DOTALL)
    statements = [(match.group(1), match.group(0)) for match in pattern.finditer(sql)]
    if len(statements) != SOURCE_TABLE_COUNT:
        raise RuntimeError(f"Expected {SOURCE_TABLE_COUNT} source tables, found {len(statements)}")

    finalized: list[tuple[str, str]] = []
    for table, statement in statements:
        if table == "department":
            statement = statement.replace("`code` varchar(8) NOT NULL", "`code` char(2) NOT NULL")
            anchor = "  CONSTRAINT `ck_department_level` CHECK ((`level` between 1 and 5))\n)"
            replacement = (
                "  CONSTRAINT `ck_department_level` CHECK ((`level` between 1 and 5)),\n"
                "  CONSTRAINT `ck_department_code_two_digits` "
                "CHECK ((`code` regexp _utf8mb4'^[0-9]{2}$'))\n)"
            )
            if anchor not in statement:
                raise RuntimeError("Department constraint anchor not found")
            statement = statement.replace(anchor, replacement)
        if table in {"employee_no_sequence", "employee_no_reuse_pool", "employee_no_reservation"}:
            statement = statement.replace("`dept_code` varchar(4) NOT NULL", "`dept_code` char(2) NOT NULL")
        if table == "process_task":
            statement = statement.replace(
                "`assignee_user_id` bigint NOT NULL",
                "`assignee_user_id` bigint DEFAULT NULL",
            )
            statement = statement.replace(
                "`assignee_employee_id` bigint NOT NULL",
                "`assignee_employee_id` bigint DEFAULT NULL",
            )
            anchor = (
                "  CONSTRAINT `ck_process_task_status` CHECK ((`status` in "
                "(_utf8mb4'PENDING',_utf8mb4'APPROVED',_utf8mb4'REJECTED',"
                "_utf8mb4'CANCELLED',_utf8mb4'ESCALATED')))\n)"
            )
            replacement = (
                anchor[:-2]
                + ",\n  CONSTRAINT `ck_process_task_assignee_pair` CHECK "
                "(((`assignee_user_id` is null) and (`assignee_employee_id` is null)) "
                "or ((`assignee_user_id` is not null) and (`assignee_employee_id` is not null)))\n)"
            )
            if anchor not in statement:
                raise RuntimeError("Process task constraint anchor not found")
            statement = statement.replace(anchor, replacement)
        finalized.append((table, statement))

    finalized.append(("process_task_candidate", PROCESS_TASK_CANDIDATE_DDL))
    if len(finalized) != TARGET_TABLE_COUNT:
        raise RuntimeError(f"Expected {TARGET_TABLE_COUNT} target tables, found {len(finalized)}")

    table_names = {table for table, _ in finalized}
    dependencies = {
        table: {
            referenced
            for referenced in re.findall(r"REFERENCES `([^`]+)`", statement)
            if referenced in table_names and referenced != table
        }
        for table, statement in finalized
    }
    statement_by_table = dict(finalized)
    ordered: list[str] = []
    emitted: set[str] = set()
    while len(emitted) < len(finalized):
        ready = [
            table
            for table, _ in finalized
            if table not in emitted and dependencies[table].issubset(emitted)
        ]
        if not ready:
            unresolved = {table: sorted(dependencies[table] - emitted) for table in table_names - emitted}
            raise RuntimeError(f"Cyclic or unresolved foreign-key dependencies: {unresolved}")
        for table in ready:
            ordered.append(statement_by_table[table])
            emitted.add(table)
    return ordered


def organization_seed(sql: str) -> str:
    for old, new in {"HQ": "01", "RD": "02", "FE": "03", "BE": "04", "HR": "05", "FIN": "06"}.items():
        sql = sql.replace(f"'{old}'", f"'{new}'")
    return sql.strip()


def validate_process_task_delta(sql: str) -> None:
    required_fragments = (
        "MODIFY COLUMN assignee_user_id BIGINT NULL",
        "MODIFY COLUMN assignee_employee_id BIGINT NULL",
        "ADD CONSTRAINT ck_process_task_assignee_pair CHECK",
        "CREATE TABLE process_task_candidate",
        "UNIQUE KEY uk_process_task_candidate_user (task_id, candidate_user_id)",
        "KEY idx_process_task_candidate_user (candidate_user_id, task_id)",
        "FOREIGN KEY (task_id) REFERENCES process_task (id)",
    )
    for fragment in required_fragments:
        if fragment not in sql:
            raise RuntimeError(f"Process task schema delta is missing: {fragment}")


def main() -> None:
    source = SOURCE_BASELINE.read_text(encoding="utf-8-sig").replace("\r\n", "\n")
    org_seed = ORGANIZATION_SEED.read_text(encoding="utf-8-sig").replace("\r\n", "\n")
    process_delta = PROCESS_TASK_CANDIDATE_MIGRATION.read_text(encoding="utf-8-sig").replace("\r\n", "\n")
    validate_process_task_delta(process_delta)

    header = """-- Flowora HR clean baseline candidate.
-- Frozen source: dev-juitar@8e532bac8a0d357e264cb925e349ee2111c93695.
-- Schema source: B20260717110000__flowora_hr_baseline.sql (DDL only).
-- Final schema deltas: V20260717173000, V20260717173001, and
-- V20260718224528 (structure only).
-- Contract seed source: the frozen baseline RBAC and notification snapshots.
-- Organization seed source: V20260714142412 with confirmed two-digit department codes.
-- Deliberately excluded: users, employees, attendance, salary, process, attachment,
-- notification message/log, audit, report, and all other business records.
-- This candidate must be reviewed and admitted to the formal migration chain
-- before it is used to initialize the shared development database.
-- Empty schemas only: existing schemas continue through V migrations and must
-- never execute this baseline as an upgrade script.

SET NAMES utf8mb4;
"""

    sections = [header, "\n\n".join(final_schema_statements(source))]
    sections.append("-- Minimal organization reference data.\n" + organization_seed(org_seed))
    sections.append("-- Required organization revision singleton.\n" + extract_insert(source, "organization_revision"))
    sections.append(
        "-- Frozen authorization and menu contract data.\n"
        + "\n\n".join(extract_insert(source, table) for table in CONTRACT_SEED_TABLES)
    )
    sections.append("-- Frozen notification template contract data.\n" + extract_insert(source, "notification_template"))
    TARGET_BASELINE.write_text("\n\n".join(sections).rstrip() + "\n", encoding="utf-8")
    print(TARGET_BASELINE)


if __name__ == "__main__":
    main()
