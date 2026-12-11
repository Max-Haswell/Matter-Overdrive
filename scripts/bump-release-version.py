#!/usr/bin/env python3
"""Increment project and public mod-release versions for the next release."""

from __future__ import annotations

import argparse
import re
from pathlib import Path

VERSION_LINE = re.compile(r'(?m)^version = "([^"\r\n]+)"$')
MOD_VERSION_LINE = re.compile(r'(?m)^ext\.modReleaseVersion = "([^"\r\n]+)"$')
TRAILING_NUMBER = re.compile(r"^(.*?)(\d+)$")


def increment(value: str, label: str) -> str:
    match = TRAILING_NUMBER.fullmatch(value)
    if match is None:
        raise ValueError(f"{label} must end in a number so it can be incremented: {value}")
    prefix, suffix = match.groups()
    return f"{prefix}{int(suffix) + 1}"


def read_versions(build_file: Path) -> tuple[str, str, str, str, str]:
    text = build_file.read_text(encoding="utf-8")
    project_matches = list(VERSION_LINE.finditer(text))
    mod_matches = list(MOD_VERSION_LINE.finditer(text))
    if len(project_matches) != 1:
        raise ValueError(f"Expected exactly one top-level project version declaration in {build_file}")
    if len(mod_matches) != 1:
        raise ValueError(f"Expected exactly one mod release version declaration in {build_file}")

    project_version = project_matches[0].group(1)
    mod_version = mod_matches[0].group(1)
    next_project_version = increment(project_version, "Project version")
    next_mod_version = increment(mod_version, "Mod release version")
    return text, project_version, mod_version, next_project_version, next_mod_version


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--file", type=Path, default=Path("build.gradle"))
    parser.add_argument("--write", action="store_true", help="write both incremented versions to the file")
    args = parser.parse_args()

    text, _, _, next_project_version, next_mod_version = read_versions(args.file)
    if args.write:
        updated, project_replacements = VERSION_LINE.subn(
            f'version = "{next_project_version}"', text, count=1
        )
        updated, mod_replacements = MOD_VERSION_LINE.subn(
            f'ext.modReleaseVersion = "{next_mod_version}"', updated, count=1
        )
        if project_replacements != 1 or mod_replacements != 1:
            raise ValueError(f"Could not safely update both release versions in {args.file}")
        args.file.write_text(updated, encoding="utf-8")

    # Tab-separated output lets the workflow capture both values without eval.
    print(f"{next_project_version}\t{next_mod_version}")


if __name__ == "__main__":
    main()
