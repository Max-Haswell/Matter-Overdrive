#!/usr/bin/env python3
"""Check that English and Russian language files have matching keys and tokens."""

from __future__ import annotations

import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LANG_DIR = ROOT / "src/main/resources/assets/mo/lang"
TOKEN_RE = re.compile(r"%\d+\$[sdif]|%[sdif]|\$[A-Za-z0-9_]+|/n|\\\\n|§[0-9a-fk-or]|<br>")


def read_language(path: Path) -> dict[str, str]:
    entries: dict[str, str] = {}
    errors: list[str] = []
    for line_number, raw in enumerate(path.read_text(encoding="utf-8-sig").splitlines(), 1):
        stripped = raw.strip()
        if not stripped or stripped.startswith("#"):
            continue
        if "=" not in raw:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: missing '='")
            continue
        key, value = raw.split("=", 1)
        key = key.strip()
        if not key:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: empty key")
        elif key in entries:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: duplicate key {key}")
        elif not value.strip():
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: empty value for {key}")
        else:
            entries[key] = value
    if errors:
        raise ValueError("\n".join(errors))
    return entries


def main() -> int:
    try:
        english = read_language(LANG_DIR / "en_US.lang")
        russian = read_language(LANG_DIR / "ru_RU.lang")
    except (OSError, UnicodeError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1

    missing = sorted(english.keys() - russian.keys())
    extra = sorted(russian.keys() - english.keys())
    if missing or extra:
        if missing:
            print("Russian translations are missing: " + ", ".join(missing), file=sys.stderr)
        if extra:
            print("Russian file has unknown keys: " + ", ".join(extra), file=sys.stderr)
        return 1

    mismatches: list[str] = []
    for key in english:
        en_tokens = Counter(TOKEN_RE.findall(english[key]))
        ru_tokens = Counter(TOKEN_RE.findall(russian[key]))
        if en_tokens != ru_tokens:
            mismatches.append(
                f"{key}: EN={dict(en_tokens)} RU={dict(ru_tokens)}"
            )
    if mismatches:
        print("Placeholder/format-token mismatches:\n" + "\n".join(mismatches), file=sys.stderr)
        return 1

    print(f"PASS: {len(english)} matching English/Russian keys; no duplicate keys or format-token mismatches.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
