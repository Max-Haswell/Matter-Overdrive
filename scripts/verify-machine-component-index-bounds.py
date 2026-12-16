#!/usr/bin/env python3
"""Validate safe indexed access to legacy machine components."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MACHINE = ROOT / "src/main/java/matteroverdrive/machines/MOTileEntityMachine.java"
WORKFLOW = ROOT / ".github/workflows/build-releases.yml"
BUILD = ROOT / "build.gradle"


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
        machine = strip_comments(MACHINE.read_text(encoding="utf-8"))
        build = strip_comments(BUILD.read_text(encoding="utf-8"))
        workflow = strip_comments(WORKFLOW.read_text(encoding="utf-8"))

        require(
            method_body(machine, "private boolean isValidComponentIndex(int index)"),
            ("return index >= 0 && index < components.size();",),
            "machine-component index bounds",
        )
        for signature, operation in (
            ("public IMachineComponent removeComponent(int index)", "components.remove(index)"),
            ("public IMachineComponent getComponent(int index)", "components.get(index)"),
        ):
            require(
                method_body(machine, signature),
                (f"isValidComponentIndex(index) ? {operation} : null",),
                f"safe machine-component access ({signature})",
            )

        require(
            build,
            (
                "'matteroverdrive/machines/MOTileEntityMachine.class'",
                "machineComponentClassText.contains('isValidComponentIndex')",
            ),
            "client/server JAR component-index guard",
        )
        require(
            workflow,
            ("scripts/verify-machine-component-index-bounds.py",),
            "release workflow component-index verifier",
        )

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: machine-component lookup/removal safely reject negative and out-of-range indices.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
