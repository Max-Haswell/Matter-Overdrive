#!/usr/bin/env python3
"""Validate bounds checks for client-side active-quest synchronization."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PROPERTIES = ROOT / "src/main/java/matteroverdrive/entity/player/MOExtendedProperties.java"
BUILD = ROOT / "build.gradle"
WORKFLOW = ROOT / ".github/workflows/build-releases.yml"


def strip_comments(source: str) -> str:
    return re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", source)


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"could not find method {signature!r}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"could not find method body for {signature!r}")

    depth = 0
    for index in range(opening, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1:index]

    raise ValueError(f"unclosed method body for {signature!r}")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        properties = strip_comments(PROPERTIES.read_text(encoding="utf-8"))
        build = strip_comments(BUILD.read_text(encoding="utf-8"))
        workflow = strip_comments(WORKFLOW.read_text(encoding="utf-8"))
        sync = method_body(properties, "public void updateQuestFromServer(int index, QuestStack questStack)")

        require(
            sync,
            (
                "index >= 0 && index < getQuestData().getActiveQuests().size()",
                "getActiveQuests().get(index)",
                "getActiveQuests().set(index, questStack)",
            ),
            "client active-quest update bounds",
        )
        require(
            build,
            (
                "'matteroverdrive/entity/player/MOExtendedProperties.class'",
                "questSyncClassText.contains('updateQuestFromServer')",
            ),
            "client/server quest synchronization JAR guard",
        )
        require(
            workflow,
            ("scripts/verify-quest-sync-index-bounds.py",),
            "release workflow quest synchronization verifier",
        )

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: client quest synchronization ignores negative and out-of-range active-quest indices.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
