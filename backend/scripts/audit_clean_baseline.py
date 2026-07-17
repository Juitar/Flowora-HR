from __future__ import annotations

import re
import sys
from collections import Counter
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
BASELINE = ROOT / "backend/src/main/resources/db/migration/B20260718000700__flowora_hr_clean_baseline.sql"
JAVA_ROOT = ROOT / "backend/src/main/java"

EXPECTED_SEED_ROWS = {
    "department": 6,
    "organization_node": 6,
    "organization_node_relation": 6,
    "position": 3,
    "organization_revision": 1,
    "sys_role": 6,
    "sys_permission": 106,
    "sys_role_field_permission": 89,
    "sys_role_permission": 343,
    "notification_template": 11,
}

FORBIDDEN_SEED_TABLES = {
    "employee",
    "employee_change_log",
    "employee_contract",
    "employee_personal_info",
    "employee_salary_info",
    "employee_work_history",
    "employee_work_info",
    "file_attachment",
    "notification_message",
    "notification_send_log",
    "process_history",
    "process_instance",
    "process_task",
    "rpt_dept_monthly_summary",
    "rpt_metric_snapshot",
    "sal_payslip",
    "sal_salary_batch",
    "sal_salary_batch_member",
    "sal_salary_detail",
    "sys_dict_item",
    "sys_dict_type",
    "sys_login_log",
    "sys_user",
    "sys_user_role",
    "system_audit_log",
    "transfer_onboarding",
    "transfer_process",
    "transfer_regularization",
    "transfer_resignation",
    "transfer_transfer",
}


def statements(sql: str, keyword: str) -> list[str]:
    result: list[str] = []
    pattern = re.compile(rf"(?im)^\s*{keyword}\b")
    for match in pattern.finditer(sql):
        quote = False
        escape = False
        index = match.start()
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
                    result.append(sql[match.start() : index + 1])
                    break
            index += 1
    return result


def insert_target(statement: str) -> str:
    match = re.match(r"(?is)^\s*INSERT(?:\s+IGNORE)?\s+INTO\s+`?([a-z0-9_]+)`?", statement)
    if not match:
        raise AssertionError("Unable to parse INSERT target")
    return match.group(1).lower()


def values_row_count(statement: str) -> int:
    match = re.search(r"(?is)\bVALUES\b", statement)
    if not match:
        raise AssertionError("Only VALUES-based seeds are allowed in the clean baseline")
    value_sql = statement[match.end() :]
    depth = 0
    rows = 0
    quote = False
    escape = False
    for char in value_sql:
        if quote:
            if escape:
                escape = False
            elif char == "\\":
                escape = True
            elif char == "'":
                quote = False
            continue
        if char == "'":
            quote = True
        elif char == "(":
            if depth == 0:
                rows += 1
            depth += 1
        elif char == ")":
            depth -= 1
    if depth != 0 or quote:
        raise AssertionError("Unbalanced INSERT statement")
    return rows


def entity_tables() -> set[str]:
    result: set[str] = set()
    pattern = re.compile(r'@TableName\("([^"]+)"\)')
    for path in JAVA_ROOT.rglob("*.java"):
        result.update(pattern.findall(path.read_text(encoding="utf-8")))
    return result


def main() -> int:
    sql = BASELINE.read_text(encoding="utf-8")
    errors: list[str] = []

    table_names = set(re.findall(r"(?im)^CREATE TABLE `([^`]+)`", sql))
    if len(table_names) != 95:
        errors.append(f"expected 95 tables, found {len(table_names)}")

    entities = entity_tables()
    missing_entity_tables = entities - table_names
    if missing_entity_tables:
        errors.append(f"entity tables missing from baseline: {sorted(missing_entity_tables)}")

    emitted_tables: set[str] = set()
    create_pattern = re.compile(r"(?s)CREATE TABLE `([^`]+)` \(.*?\n\) ENGINE=.*?;")
    for match in create_pattern.finditer(sql):
        table = match.group(1)
        dependencies = {
            referenced
            for referenced in re.findall(r"REFERENCES `([^`]+)`", match.group(0))
            if referenced != table
        }
        missing_dependencies = dependencies - emitted_tables
        if missing_dependencies:
            errors.append(f"{table} is created before referenced tables: {sorted(missing_dependencies)}")
        emitted_tables.add(table)

    insert_statements = statements(sql, "INSERT")
    row_counts: Counter[str] = Counter()
    for statement in insert_statements:
        target = insert_target(statement)
        row_counts[target] += values_row_count(statement)

    unexpected_targets = set(row_counts) - set(EXPECTED_SEED_ROWS)
    if unexpected_targets:
        errors.append(f"unexpected seed tables: {sorted(unexpected_targets)}")
    forbidden_targets = set(row_counts) & FORBIDDEN_SEED_TABLES
    if forbidden_targets:
        errors.append(f"forbidden seed tables: {sorted(forbidden_targets)}")
    for table, expected in EXPECTED_SEED_ROWS.items():
        actual = row_counts.get(table, 0)
        if actual != expected:
            errors.append(f"{table}: expected {expected} seed rows, found {actual}")

    if re.search(r"(?im)^\s*(DROP\s+TABLE|UPDATE|DELETE|REPLACE)\b", sql):
        errors.append("destructive or snapshot-mutation statement found")

    required_fragments = (
        "`code` char(2) NOT NULL",
        "CONSTRAINT `ck_department_code_two_digits`",
        "CREATE TABLE `employee_no_sequence`",
        "CREATE TABLE `employee_no_reuse_pool`",
        "CREATE TABLE `employee_no_reservation`",
    )
    for fragment in required_fragments:
        if fragment not in sql:
            errors.append(f"missing final schema fragment: {fragment}")

    for table in ("employee_no_sequence", "employee_no_reuse_pool", "employee_no_reservation"):
        block = re.search(rf"(?s)CREATE TABLE `{table}` \(.*?\n\) ENGINE=.*?;", sql)
        if not block or "`dept_code` char(2) NOT NULL" not in block.group(0):
            errors.append(f"{table}.dept_code is not CHAR(2)")

    print(f"baseline={BASELINE.name}")
    print(f"tables={len(table_names)}")
    print(f"entity_tables={len(entities)}")
    print("seed_rows=" + ",".join(f"{table}:{row_counts.get(table, 0)}" for table in EXPECTED_SEED_ROWS))
    print(f"forbidden_seed_tables={len(set(row_counts) & FORBIDDEN_SEED_TABLES)}")
    print(f"drop_update_delete_replace={bool(re.search(r'(?im)^\s*(DROP\s+TABLE|UPDATE|DELETE|REPLACE)\b', sql))}")

    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        return 1
    print("audit=PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
