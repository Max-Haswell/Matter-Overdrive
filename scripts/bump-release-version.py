#!/usr/bin/env python3
"""Increment the trailing numeric component of the Gradle project version."""

from __future__ import annotations

import argparse
import re
from pathlib import Path

VERSION_LINE = re.compile(r'(?m)^version = "([^"\r\n]+)"$')
TRAILING_NUMBER = re.compile(r"^(.*?)(\d+)$")


def next_version(build_file: Path) -> tuple[str, str, str]:
    text = build_file.read_text(encoding="utf-8")
    matches = list(VERSION_LINE.finditer(text))
    if len(matches) != 1:
        raise ValueError(f"Expected exactly one top-level version declaration in {build_file}")

    current = matches[0].group(1)
    numeric_suffix = TRAILING_NUMBER.fullmatch(current)
    if numeric_suffix is None:
        raise ValueError(f"Version must end in a number so it can be incremented: {current}")

    prefix, suffix = numeric_suffix.groups()
    following = f"{prefix}{int(suffix) + 1}"
    return text, current, following


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--file", type=Path, default=Path("build.gradle"))
    parser.add_argument("--write", action="store_true", help="write the incremented version to the file")
    args = parser.parse_args()

    text, current, following = next_version(args.file)
    if args.write:
        updated, replacements = VERSION_LINE.subn(f'version = "{following}"', text, count=1)
        if replacements != 1:
            raise ValueError(f"Could not safely update version in {args.file}")
        args.file.write_text(updated, encoding="utf-8")
    print(following)


if __name__ == "__main__":
    main()
