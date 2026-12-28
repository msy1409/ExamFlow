#!/usr/bin/env python3
"""Generate and optionally verify TypeScript models from the authoritative OpenAPI file."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path
import yaml

ROOT = Path(__file__).resolve().parents[1]
CONTRACT = ROOT / "contracts" / "openapi.yaml"
TARGET = ROOT / "frontend" / "src" / "types" / "openapi.generated.ts"


def ts_type(schema: dict) -> str:
    if "$ref" in schema:
        return str(schema["$ref"]).rsplit("/", 1)[-1]
    kind = schema.get("type")
    if kind == "string":
        return "string"
    if kind in {"integer", "number"}:
        return "number"
    if kind == "boolean":
        return "boolean"
    if kind == "array":
        return f"Array<{ts_type(schema.get('items', {}))}>"
    if kind == "object":
        additional = schema.get("additionalProperties")
        if additional is not None:
            value_type = "unknown" if additional == {} else ts_type(additional)
            return f"Record<string, {value_type}>"
        return "Record<string, unknown>"
    return "unknown"


def render(document: dict) -> str:
    schemas = document["components"]["schemas"]
    lines = [
        "/* This file is generated from contracts/openapi.yaml. Do not edit manually. */",
        "",
    ]
    for name in sorted(schemas):
        schema = schemas[name]
        if schema.get("type") != "object" or "properties" not in schema:
            lines.append(f"export type {name} = {ts_type(schema)}")
            lines.append("")
            continue
        required = set(schema.get("required", []))
        lines.append(f"export interface {name} {{")
        for property_name, property_schema in schema.get("properties", {}).items():
            optional = "" if property_name in required else "?"
            type_name = ts_type(property_schema)
            if property_name.startswith(tuple("0123456789")) or not property_name.isidentifier():
                escaped = property_name.replace("'", "\\'")
                lines.append(f"  '{escaped}'{optional}: {type_name}")
            else:
                lines.append(f"  {property_name}{optional}: {type_name}")
        lines.append("}")
        lines.append("")
    return "\n".join(lines).rstrip() + "\n"


parser = argparse.ArgumentParser()
parser.add_argument("--check", action="store_true")
args = parser.parse_args()
document = yaml.safe_load(CONTRACT.read_text(encoding="utf-8"))
content = render(document)
if args.check:
    if not TARGET.exists() or TARGET.read_text(encoding="utf-8") != content:
        print(
            "Generated TypeScript models differ from contracts/openapi.yaml. "
            "Run python scripts/generate_openapi_types.py",
            file=sys.stderr,
        )
        raise SystemExit(1)
    print(f"Generated TypeScript models are current: {len(document['components']['schemas'])} schemas")
else:
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    TARGET.write_text(content, encoding="utf-8", newline="\n")
    print(f"Wrote {TARGET.relative_to(ROOT)} with {len(document['components']['schemas'])} schemas")

