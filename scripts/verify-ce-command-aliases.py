#!/usr/bin/env python3
"""Guard the CE Matter Registry command alias and general help command on 1.7.10."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative: str) -> str:
    return (JAVA / relative).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        alias = read("commands/MatterRegistryAliasCommand.java")
        require(
            alias,
            (
                'return "matterregistry";',
                "legacyCommand.processCommand(sender, arguments);",
                "legacyCommand.addTabCompletionOptions(sender, arguments);",
                "legacyCommand.getRequiredPermissionLevel();",
                'arguments[0].equalsIgnoreCase("register") && index == 3',
            ),
            "CE Matter Registry command alias",
        )

        help_command = read("commands/MatterOverdriveHelpCommand.java")
        require(
            help_command,
            (
                'return "matteroverdrive";',
                'return 0;',
                '"/matterregistry and /matter_registry - Matter registry"',
                '"/quest - Quest management"',
                '"/mo_gen - World generation"',
                '"/world_image_gen - World image import/export"',
            ),
            "CE-compatible public command help",
        )

        mod = read("MatterOverdrive.java")
        require(
            mod,
            (
                "event.registerServerCommand(new MatterRegistryAliasCommand());",
                "event.registerServerCommand(new MatterOverdriveHelpCommand());",
            ),
            "Server command registration",
        )

        release_guard = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_guard,
            (
                "matteroverdrive/commands/MatterRegistryAliasCommand.class",
                "matteroverdrive/commands/MatterOverdriveHelpCommand.class",
                "Release does not register the CE matter-registry alias and help command.",
            ),
            "Command client/server release verification",
        )
    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("CE Matter Registry command alias and help command checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
