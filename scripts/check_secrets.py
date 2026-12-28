#!/usr/bin/env python3
"""Fail on common credential leaks and accidentally tracked local secret files."""

from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FORBIDDEN_NAMES = {".env", ".env.local", ".env.production", "id_rsa", "id_ed25519"}
SKIP_PARTS = {".git", ".runtime", ".tools", "node_modules", "target", "dist", "test-results"}
PATTERNS = {
    "private key": re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
    "AWS access key": re.compile(r"AKIA[0-9A-Z]{16}"),
    "GitHub token": re.compile(r"gh[pousr]_[A-Za-z0-9]{30,}"),
    "hard-coded production JWT secret": re.compile(
        r"(?i)JWT_SECRET\s*[:=]\s*['\"]?(?!\$|replace-|ExamFlow-local-validation)[A-Za-z0-9_\-]{32,}"
    ),
}

findings: list[str] = []
tracked = subprocess.run(
    ["git", "ls-files", "-co", "--exclude-standard"],
    cwd=ROOT,
    check=True,
    capture_output=True,
    text=True,
).stdout.splitlines()

for relative in tracked:
    path = ROOT / relative
    if not path.is_file() or any(part in SKIP_PARTS for part in path.parts):
        continue
    if path.name in FORBIDDEN_NAMES:
        findings.append(f"{relative}: forbidden secret-bearing filename")
        continue
    try:
        text = path.read_text(encoding="utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    for label, pattern in PATTERNS.items():
        if pattern.search(text):
            findings.append(f"{relative}: possible {label}")

if findings:
    print("\n".join(findings), file=sys.stderr)
    raise SystemExit(1)
print(f"Secret scan OK: {len(tracked)} project files inspected")

