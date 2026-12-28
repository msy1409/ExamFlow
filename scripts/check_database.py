#!/usr/bin/env python3
"""Static migration checks; optional real MySQL execution happens in check-database.ps1."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MIGRATIONS = ROOT / "database" / "migrations"
pattern = re.compile(r"^V(?P<version>\d+(?:_\d+)*)__[a-z0-9_]+\.sql$")
versions: list[str] = []
errors: list[str] = []

files = sorted(MIGRATIONS.glob("*.sql"))
if not files:
    errors.append("No migration files found")
for path in files:
    match = pattern.match(path.name)
    if not match:
        errors.append(f"Invalid migration name: {path.name}")
        continue
    versions.append(match.group("version"))
    sql = path.read_text(encoding="utf-8")
    if not re.search(r"CREATE\s+TABLE", sql, re.IGNORECASE):
        errors.append(f"Migration has no CREATE TABLE statement: {path.name}")
    for statement in ("BEGIN", "COMMIT", "ROLLBACK"):
        if re.search(rf"^\s*{statement}\s*;", sql, re.MULTILINE | re.IGNORECASE):
            errors.append(f"Explicit transaction control is forbidden in Flyway migration: {path.name}")
if len(versions) != len(set(versions)):
    errors.append("Duplicate migration versions")
if versions != sorted(versions, key=lambda value: tuple(map(int, value.split("_")))):
    errors.append("Migration filenames are not in ascending version order")

seed = (ROOT / "database" / "seeds" / "demo-data.sql").read_text(encoding="utf-8")
if "INSERT IGNORE INTO users" not in seed:
    errors.append("Demo seed must be idempotent and explicitly target demo users")
if "CREATE TABLE" in seed.upper():
    errors.append("Seed file duplicates schema; migrations must be the only schema authority")

if errors:
    print("\n".join(errors), file=sys.stderr)
    raise SystemExit(1)
print(f"Database migration checks OK: {len(files)} migration(s), seed isolation verified")

