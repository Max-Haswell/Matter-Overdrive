#!/usr/bin/env python3
"""Stamp the community-edition port ledger when a release build succeeds."""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LEDGER = ROOT / "docs/COMMUNITY_EDITION_PORT.md"
START = "<!-- latest-release-ledger:start -->"
END = "<!-- latest-release-ledger:end -->"
RELEASE_URL = "https://github.com/Max-Haswell/Matter-Overdrive-Megadrive/releases/tag/v{version}"
WORKFLOW_URL = "https://github.com/Max-Haswell/Matter-Overdrive-Megadrive/actions/runs/{run_id}"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mod-version", required=True)
    parser.add_argument("--run-id", required=True)
    args = parser.parse_args()

    if not re.fullmatch(r"[0-9]+(?:\.[0-9]+)*", args.mod_version):
        parser.error("--mod-version must be a dotted numeric release version")
    if not re.fullmatch(r"[0-9]+", args.run_id):
        parser.error("--run-id must be numeric")

    try:
        text = LEDGER.read_text(encoding="utf-8")
        if text.count(START) != 1 or text.count(END) != 1:
            raise ValueError("Expected one latest-release-ledger marker pair in the port ledger.")
        start = text.index(START) + len(START)
        end = text.index(END)
        if end <= start:
            raise ValueError("The latest-release-ledger markers are out of order.")

        footer = (
            "\nЛокальная Java-компиляция в sandbox недоступна (`JAVA_HOME` не задан, команда `java` отсутствует); "
            f"последний успешно опубликованный релиз — [v{args.mod_version}]({RELEASE_URL.format(version=args.mod_version)}), "
            f"полная client/server-сборка и публикация выполнены в [workflow run {args.run_id}]({WORKFLOW_URL.format(run_id=args.run_id)}). "
            "Workflow проверяет локализации, рецепты, CE-порты и содержимое client/server JAR; локальная проверка "
            "внутриигрового поведения не выполнялась. Для каждой новой публикации workflow обновляет эту запись "
            "в release-коммите, не требуя дополнительного push. Обычный push в default branch или активную ветку "
            "Arena (`arena/*`) запускает полную версионированную сборку и публикацию; `workflow_dispatch` с "
            "`publish_release=false` остаётся только для явной validation-only проверки.\n"
        )
        LEDGER.write_text(text[:start] + footer + text[end:], encoding="utf-8")
    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print(f"Updated port-ledger release footer for v{args.mod_version} (workflow run {args.run_id}).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
