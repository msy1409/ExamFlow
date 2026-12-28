#!/usr/bin/env python3
"""Validate the authoritative OpenAPI file and compare it with controller mappings."""

from __future__ import annotations

import re
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[1]
CONTRACT = ROOT / "contracts" / "openapi.yaml"
CONTROLLERS = ROOT / "backend" / "src" / "main" / "java" / "com" / "examflow" / "controller"
HTTP_METHODS = {"get", "post", "put", "delete", "patch"}


def fail(message: str) -> None:
    print(f"ERROR: {message}", file=sys.stderr)
    raise SystemExit(1)


def resolve_pointer(document: dict, pointer: str) -> object:
    if not pointer.startswith("#/"):
        fail(f"Only local references are permitted: {pointer}")
    current: object = document
    for raw_part in pointer[2:].split("/"):
        part = raw_part.replace("~1", "/").replace("~0", "~")
        if not isinstance(current, dict) or part not in current:
            fail(f"Unresolved OpenAPI reference: {pointer}")
        current = current[part]
    return current


def walk(value: object) -> None:
    if isinstance(value, dict):
        if "$ref" in value:
            resolve_pointer(DOCUMENT, str(value["$ref"]))
        for child in value.values():
            walk(child)
    elif isinstance(value, list):
        for child in value:
            walk(child)


def controller_operations() -> set[tuple[str, str]]:
    found: set[tuple[str, str]] = set()
    annotation_pattern = re.compile(
        r"@(?P<kind>Get|Post|Put|Delete|Patch)Mapping\s*(?:\((?P<args>[^)]*)\))?"
    )
    string_pattern = re.compile(r'"(?P<value>[^"]+)"')
    for path in CONTROLLERS.glob("*Controller.java"):
        source = path.read_text(encoding="utf-8")
        class_match = re.search(
            r"@RequestMapping\s*\(\s*\"(?P<base>[^\"]+)\"\s*\)\s*(?:@\w+(?:\([^)]*\))?\s*)*public\s+class",
            source,
        )
        if not class_match:
            fail(f"Cannot determine RequestMapping base path in {path.name}")
        base = class_match.group("base")
        for match in annotation_pattern.finditer(source):
            args = match.group("args") or ""
            relative_match = string_pattern.search(args)
            relative = relative_match.group("value") if relative_match else ""
            combined = f"{base.rstrip('/')}/{relative.lstrip('/')}" if relative else base
            if not combined.startswith("/"):
                combined = "/" + combined
            found.add((match.group("kind").lower(), combined.replace("//", "/")))
    return found


if not CONTRACT.exists():
    fail("contracts/openapi.yaml is missing")

DOCUMENT = yaml.safe_load(CONTRACT.read_text(encoding="utf-8"))
if not isinstance(DOCUMENT, dict):
    fail("OpenAPI root must be an object")
if not str(DOCUMENT.get("openapi", "")).startswith("3."):
    fail("openapi must be a 3.x version")
for key in ("info", "paths", "components"):
    if key not in DOCUMENT:
        fail(f"Missing root field: {key}")

walk(DOCUMENT)
contract_operations: set[tuple[str, str]] = set()
for path, path_item in DOCUMENT["paths"].items():
    if not isinstance(path_item, dict):
        fail(f"Path item must be an object: {path}")
    for method, operation in path_item.items():
        if method.lower() not in HTTP_METHODS:
            continue
        if not isinstance(operation, dict) or not operation.get("responses"):
            fail(f"Operation lacks responses: {method.upper()} {path}")
        contract_operations.add((method.lower(), path))

backend_operations = controller_operations()
missing_in_contract = sorted(backend_operations - contract_operations)
unknown_in_contract = sorted(
    (item for item in contract_operations - backend_operations if item[1].startswith("/api/"))
)
if missing_in_contract:
    fail(f"Controller operations missing from OpenAPI: {missing_in_contract}")
if unknown_in_contract:
    fail(f"OpenAPI API operations without controller mapping: {unknown_in_contract}")

print(
    f"OpenAPI OK: {len(contract_operations)} operations, "
    f"{len(DOCUMENT.get('components', {}).get('schemas', {}))} schemas, "
    f"{len(backend_operations)} controller mappings matched"
)

