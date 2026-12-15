#!/usr/bin/env python3
"""Validate CE axis placement adapted to the legacy decorative metadata/render API."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
AXIS_CLASS = ROOT / "src/main/java/matteroverdrive/blocks/BlockDecorativeAxis.java"
BLOCK_REGISTRY = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java"
RELEASE_BUILD = ROOT / "build.gradle"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def main() -> int:
    try:
        source = AXIS_CLASS.read_text(encoding="utf-8")
        registry = BLOCK_REGISTRY.read_text(encoding="utf-8")
        release_build = RELEASE_BUILD.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    required = (
        "public class BlockDecorativeAxis extends BlockDecorative",
        "setRotated(true);",
        "public int onBlockPlaced(World world, int x, int y, int z, int side,",
        "if (metadata == 0 && (side == 4 || side == 5))",
        "return 1;",
        "public void onBlockPlacedBy(World world, int x, int y, int z,",
        "world.getBlockMetadata(x, y, z)",
        "stack.getItemDamage() != 0",
        "world.setBlockMetadataWithNotify(x, y, z, metadata, 2)",
        "public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection side)",
        "if (metadata != 0 && metadata != 1)",
        "metadata == 0 ? 1 : 0",
        "world.setBlockMetadataWithNotify(x, y, z, metadata == 0 ? 1 : 0, 3)",
    )
    missing = [token for token in required if token not in source]
    if missing:
        return fail(f"legacy axis adapter is missing required behavior: {missing!r}")

    expected = {
        "decorative_matter_tube": '"decorative.matter_tube"',
        "decorative_beams": '"decorative.beams"',
        "decorative_separator": '"decorative.separator"',
    }
    for field, registry_id in expected.items():
        registration = re.search(
            rf"{field}\s*=\s*new BlockDecorativeAxis\([^;]*{re.escape(registry_id)}[^;]*;",
            registry,
            re.DOTALL,
        )
        if registration is None:
            return fail(f"{field} must retain its registry name while using the axis adapter")

    # The lamp uses a six-face orientable model in CE and six legacy face icons.
    # Do not claim that its geometry/texture remapping is covered by the cube adapter.
    lamp_line = re.search(r"decorative_tritanium_lamp\s*=([^;]+);", registry, re.DOTALL)
    if lamp_line is None or "new BlockDecorative(" not in lamp_line.group(1):
        return fail("the six-face Tritanium Lamp must stay on its legacy renderer until separately adapted")
    if "new BlockDecorativeAxis" in lamp_line.group(1):
        return fail("the cube-axis adapter must not be applied to the six-face Tritanium Lamp")

    # CE axis X is the only rotated blockstate in the cube models; Y/Z both use
    # the unrotated model. This legacy mapping intentionally keeps existing 0/1
    # item metadata and never introduces CE's 4/8 metadata values.
    if "metadata == 0 && (side == 4 || side == 5)" not in source:
        return fail("only X-axis placement should map the default variant to legacy rotated metadata 1")

    release_guard_tokens = (
        "requiredDecorativeAxisClassPaths",
        "matteroverdrive/blocks/BlockDecorativeAxis.class",
        "Release is missing the legacy decorative axis adapter",
        "decorativeAxisRegistry",
        "decorative.matter_tube",
        "decorative.beams",
        "decorative.separator",
    )
    missing_guard = [token for token in release_guard_tokens if token not in release_build]
    if missing_guard:
        return fail(f"client/server release packaging guard is missing {missing_guard!r}")

    print("PASS: decorative cube axis placement and wrench rotation use legacy metadata 0/1 without changing registry IDs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
