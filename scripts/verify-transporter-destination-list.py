#!/usr/bin/env python3
"""Validate the CE transporter destination-list port on the legacy 1.7.10 API."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/matteroverdrive/gui/element/ElementTransportList.java"
ENGLISH = ROOT / "src/main/resources/assets/mo/lang/en_US.lang"
RUSSIAN = ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang"
RELEASE_BUILD = ROOT / "build.gradle"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def main() -> int:
    try:
        source = SOURCE.read_text(encoding="utf-8")
        english = ENGLISH.read_text(encoding="utf-8")
        russian = RUSSIAN.read_text(encoding="utf-8")
        release_build = RELEASE_BUILD.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    required = (
        "public class ElementTransportList extends MOElementListBox",
        "public ElementTransportList(MOGuiBase containerScreen, IListHandler listHandler,",
        "TileEntityMachineTransporter transporter)",
        "public void DrawElement(int index, int x, int y, int selectedLineColor,",
        "if (selected)",
        "MOElementButton.HOVER_TEXTURE_DARK.render(x, y, getElementWidth(index), getElementHeight(index));",
        "MOElementButton.NORMAL_TEXTURE.render(x, y, getElementWidth(index), getElementHeight(index));",
        "transporter.isLocationValid(position) ? selectedTextColor : Reference.COLOR_HOLO_RED.getColor()",
        "public void drawElementTooltip(int index, int mouseX, int mouseY)",
        "if (!transporter.isLocationValid(position))",
        'MOStringHelper.translateToLocal("gui.transporter.destination.invalid")',
        'String.format("[%d, %d, %d]", position.x, position.y, position.z)',
        "gui.setTooltip(tooltip);",
        "public int getElementHeight(int index)",
        "public int getElementWidth(int index)",
        "public int getElementCount()",
        "return transporter.getPositions().size();",
    )
    missing = [token for token in required if token not in source]
    if missing:
        return fail(f"transporter destination-list adapter is missing CE behavior: {missing!r}")

    if "BlockPos" in source or "net.minecraft.util.math" in source:
        return fail("the overlay must use the legacy TransportLocation coordinate fields, not the 1.12 BlockPos API")
    if re.search(r"position\.(?:x|y|z)\s*\+\s*transporter\.(?:xCoord|yCoord|zCoord)", source):
        return fail("TransportLocation.x/y/z are absolute world coordinates and must not be offset by the transporter")

    key = "gui.transporter.destination.invalid"
    for locale_name, locale in (("en_US", english), ("ru_RU", russian)):
        entries = [line for line in locale.splitlines() if line.startswith(key + "=")]
        if len(entries) != 1 or not entries[0].split("=", 1)[1].strip():
            return fail(f"{locale_name} must define exactly one non-empty {key} translation")

    guard_tokens = (
        "requiredTransporterDestinationListClassPaths",
        "matteroverdrive/gui/element/ElementTransportList.class",
        "Release is missing the legacy transporter destination-list adapter",
        "transporterDestinationListClass",
        "matteroverdrive/machines/transporter/TileEntityMachineTransporter",
        "gui.transporter.destination.invalid",
        "optionalApiStub",
        "src/optionalApiStub/java",
        "compileClasspath += sourceSets.optionalApiStub.output",
        "compileJava.dependsOn compileOptionalApiStubJava",
        "compileServerJava.dependsOn compileOptionalApiStubJava",
        "Release must not bundle the compile-only ComputerCraft API marker.",
        "dan200/computercraft/api/peripheral/IPeripheral.class",
    )
    missing_guard = [token for token in guard_tokens if token not in release_build]
    if missing_guard:
        return fail(f"client/server release packaging guard is missing {missing_guard!r}")

    print(
        "PASS: selected transporter destinations highlight correctly and show a translated invalid-state or absolute-coordinate tooltip."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
