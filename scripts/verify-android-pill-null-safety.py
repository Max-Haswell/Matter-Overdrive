#!/usr/bin/env python3
"""Validate the CE Android-pill null guard without changing the legacy use API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/matteroverdrive/items/food/AndroidPill.java"
RELEASE_BUILD = ROOT / "build.gradle"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def method_body(source: str, signature: str) -> str | None:
    start = source.find(signature)
    if start < 0:
        return None
    opening = source.find("{", start + len(signature))
    if opening < 0:
        return None
    depth = 0
    for index in range(opening, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1:index]
    return None


def main() -> int:
    try:
        source = SOURCE.read_text(encoding="utf-8")
        release_build = RELEASE_BUILD.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    signature = "public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer player)"
    body = method_body(source, signature)
    if body is None:
        return fail("the binary-compatible 1.7.10 AndroidPill right-click method is missing")

    required = (
        "AndroidPlayer androidPlayer = AndroidPlayer.get(player);",
        "if (androidPlayer == null)",
        "return itemStack;",
        "if (itemStack.getItemDamage() >= 1)",
        "!androidPlayer.isTurning() && androidPlayer.isAndroid()",
        "!androidPlayer.isAndroid() && !androidPlayer.isTurning()",
        "player.setItemInUse(itemStack, this.getMaxItemUseDuration(itemStack));",
    )
    missing = [token for token in required if token not in body]
    if missing:
        return fail(f"legacy Android-pill use guard/behavior is missing: {missing!r}")

    null_guard = body.find("if (androidPlayer == null)")
    first_use = body.find("itemStack.getItemDamage()")
    if null_guard < 0 or first_use < 0 or null_guard > first_use:
        return fail("the missing-capability guard must return before any AndroidPlayer dereference")

    guard_tokens = (
        "requiredAndroidPillClassPaths",
        "matteroverdrive/items/food/AndroidPill.class",
        "Release is missing the CE-safe legacy AndroidPill class",
        "androidPillClass",
        "AndroidPlayer",
    )
    missing_guard = [token for token in guard_tokens if token not in release_build]
    if missing_guard:
        return fail(f"client/server release packaging guard is missing {missing_guard!r}")

    print("PASS: AndroidPill safely declines use when its legacy player extension is absent; the 1.7.10 method and normal pill behavior are retained.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
