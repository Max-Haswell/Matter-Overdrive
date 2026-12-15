#!/usr/bin/env python3
"""Validate CE decorative-axis ports on the legacy 1.7.10 metadata/render API."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
AXIS_CLASS = ROOT / "src/main/java/matteroverdrive/blocks/BlockDecorativeAxis.java"
LAMP_CLASS = ROOT / "src/main/java/matteroverdrive/blocks/BlockDecorativeLampAxis.java"
BLOCK_REGISTRY = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java"
RELEASE_BUILD = ROOT / "build.gradle"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def require_tokens(source: str, tokens: tuple[str, ...], context: str) -> list[str]:
    missing = [token for token in tokens if token not in source]
    if missing:
        print(f"FAIL: {context} is missing required behavior: {missing!r}", file=sys.stderr)
    return missing


def main() -> int:
    try:
        source = AXIS_CLASS.read_text(encoding="utf-8")
        lamp = LAMP_CLASS.read_text(encoding="utf-8")
        registry = BLOCK_REGISTRY.read_text(encoding="utf-8")
        release_build = RELEASE_BUILD.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    axis_required = (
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
    if require_tokens(source, axis_required, "legacy decorative-cube axis adapter"):
        return 1

    expected_cube_ids = {
        "decorative_matter_tube": '"decorative.matter_tube"',
        "decorative_beams": '"decorative.beams"',
        "decorative_separator": '"decorative.separator"',
    }
    for field, registry_id in expected_cube_ids.items():
        registration = re.search(
            rf"{field}\s*=\s*new BlockDecorativeAxis\([^;]*{re.escape(registry_id)}[^;]*;",
            registry,
            re.DOTALL,
        )
        if registration is None:
            return fail(f"{field} must retain its registry name while using the cube-axis adapter")

    lamp_required = (
        "public class BlockDecorativeLampAxis extends BlockDecorative",
        "public BlockDecorativeLampAxis(Material material, String name, float hardness,",
        "String[] iconNames)",
        "public int onBlockPlaced(World world, int x, int y, int z, int side,",
        "if (metadata == 0 && (side == 4 || side == 5))",
        "public void onBlockPlacedBy(World world, int x, int y, int z,",
        "stack != null && stack.getItemDamage() != 0",
        "public void getSubBlocks(Item item, CreativeTabs creativeTabs, List list)",
        "list.add(new ItemStack(item, 1, 0));",
        "public IIcon getIcon(int side, int metadata)",
        "if (metadata == 1)",
        "case 2:\n                    return icons[4];",
        "case 3:\n                    return icons[5];",
        "case 4:\n                    return icons[2];",
        "case 5:\n                    return icons[3];",
        "return super.getIcon(side, 0);",
        "public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection side)",
        "if (metadata != 0 && metadata != 1)",
        "world.setBlockMetadataWithNotify(x, y, z, metadata == 0 ? 1 : 0, 3)",
    )
    if require_tokens(lamp, lamp_required, "six-face Tritanium Lamp axis adapter"):
        return 1
    if "setRotated(true)" in lamp:
        return fail("the six-face lamp must remap face icons without generic UV rotation")

    # Check the six icon indices that the adapter relies on: bottom, top,
    # north/south stripe, then west/east sides. Metadata 1 moves the stripe pair
    # to the X-facing sides while retaining the top and bottom faces.
    expected_icons = [
        "tritanium_lamp_bottom",
        "tritanium_lamp_top",
        "tritanium_plate_yellow_stripe",
        "tritanium_plate_yellow_stripe",
        "tritanium_lamp_sides",
        "tritanium_lamp_sides",
    ]
    lamp_registration = re.search(
        r"decorative_tritanium_lamp\s*=\s*\(BlockDecorative\)\s*new BlockDecorativeLampAxis\(([^;]+);",
        registry,
        re.DOTALL,
    )
    if lamp_registration is None:
        return fail("Tritanium Lamp must use the separate six-face axis adapter")
    icon_array = re.search(r"new String\[\]\s*\{([^}]*)\}", lamp_registration.group(1))
    if icon_array is None:
        return fail("Tritanium Lamp must keep its explicit six-face legacy icon array")
    icons = re.findall(r'"([^"\\]*(?:\\.[^"\\]*)*)"', icon_array.group(1))
    if icons != expected_icons:
        return fail(f"Tritanium Lamp legacy face icons changed: expected {expected_icons!r}, got {icons!r}")

    if re.search(
        r"public\s+static\s+BlockDecorative\s+decorative_tritanium_lamp\s*;",
        registry,
    ) is None:
        return fail("the public Tritanium Lamp field must retain its binary-compatible BlockDecorative descriptor")
    if '"decorative.tritanium_lamp"' not in lamp_registration.group(1):
        return fail("the Tritanium Lamp registry name must remain decorative.tritanium_lamp")
    if ".setLightLevel(1)" not in lamp_registration.group(1):
        return fail("the Tritanium Lamp's legacy light level must remain unchanged")

    release_guard_tokens = (
        "requiredDecorativeAxisClassPaths",
        "matteroverdrive/blocks/BlockDecorativeAxis.class",
        "matteroverdrive/blocks/BlockDecorativeLampAxis.class",
        "Release is missing the legacy decorative axis adapter",
        "decorativeAxisRegistry",
        "matteroverdrive/blocks/BlockDecorativeAxis",
        "matteroverdrive/blocks/BlockDecorativeLampAxis",
        "decorative.matter_tube",
        "decorative.beams",
        "decorative.separator",
        "decorative.tritanium_lamp",
    )
    missing_guard = [token for token in release_guard_tokens if token not in release_build]
    if missing_guard:
        return fail(f"client/server release packaging guard is missing {missing_guard!r}")

    print(
        "PASS: decorative cube axis placement and six-face Tritanium Lamp orientation use legacy metadata 0/1, "
        "retain registry/icon contracts, and are required in both release JARs."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
