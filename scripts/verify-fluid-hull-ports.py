#!/usr/bin/env python3
"""Validate legacy-adapted CE fluid behavior, textures, and machine-hull dismantling."""

from __future__ import annotations

import json
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
RESOURCE = ROOT / "src/main/resources/assets/mo/textures/blocks"

FLUID_TEXTURES = {
    "matter_plasma_still": (16, 256, 2),
    "matter_plasma_flowing": (16, 256, 2),
    "molten_tritanium_still": (16, 320, 2),
    "molten_tritanium_flowing": (32, 512, 3),
}
EXPECTED_MOLTEN_STILL_FRAMES = list(range(20)) + list(range(18, 0, -1))


def fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    for snippet in snippets:
        if snippet not in source:
            raise ValueError(f"{label} is missing {snippet!r}")


def read_png_dimensions(path: Path) -> tuple[int, int]:
    image = path.read_bytes()
    if len(image) < 24 or image[:8] != b"\x89PNG\r\n\x1a\n" or image[12:16] != b"IHDR":
        raise ValueError(f"Invalid PNG: {path.relative_to(ROOT)}")
    return struct.unpack(">II", image[16:24])


def main() -> int:
    try:
        fluid_source = (JAVA / "blocks/BlockFluidMoltenTritanium.java").read_text(encoding="utf-8")
        hull_source = (JAVA / "blocks/BlockMachineHull.java").read_text(encoding="utf-8")
        registry_source = (JAVA / "init/MatterOverdriveBlocks.java").read_text(encoding="utf-8")

        require(
            fluid_source,
            (
                "extends BlockFluidFinite",
                "world.getBlock(x, y, z).getMaterial().isLiquid()",
                "super.canDisplace(world, x, y, z)",
                "super.displaceIfPossible(world, x, y, z)",
            ),
            "Legacy molten-tritanium block",
        )
        require(
            hull_source,
            (
                "implements IDismantleable",
                "setHardness(30.0F)",
                "setResistance(10.0F)",
                'setHarvestLevel("pickaxe", 2)',
                "world.setBlockToAir(x, y, z)",
                "player.inventory.addItemStackToInventory(remaining)",
                "dropBlockAsItem(world, x, y, z, blockDrop.copy())",
                "return true;",
            ),
            "Legacy machine-hull block",
        )
        require(
            registry_source,
            (
                "public static MOBlock machine_hull;",
                'machine_hull = new BlockMachineHull(Material.iron, "machine_hull");',
                "machine_hull.register();",
                "public static BlockFluidFinite blockMoltenTritanium;",
                "new BlockFluidMoltenTritanium(MatterOverdriveFluids.moltenTritanium, Material.lava)",
                'GameRegistry.registerBlock(blockMoltenTritanium, "molten_tritanium");',
            ),
            "Legacy block registry",
        )

        for name, (expected_width, expected_height, expected_frametime) in FLUID_TEXTURES.items():
            png_path = RESOURCE / f"{name}.png"
            mcmeta_path = RESOURCE / f"{name}.png.mcmeta"
            width, height = read_png_dimensions(png_path)
            if (width, height) != (expected_width, expected_height):
                raise ValueError(
                    f"Unexpected fluid texture dimensions for {name}: {width}x{height}, "
                    f"expected {expected_width}x{expected_height}"
                )
            if height % width != 0:
                raise ValueError(f"Fluid animation frames are not square in {name}: {width}x{height}")

            animation = json.loads(mcmeta_path.read_text(encoding="utf-8"))["animation"]
            if animation.get("frametime") != expected_frametime:
                raise ValueError(f"Unexpected animation frame time in {mcmeta_path.relative_to(ROOT)}")
            if name == "molten_tritanium_still":
                if animation.get("frames") != EXPECTED_MOLTEN_STILL_FRAMES:
                    raise ValueError("Molten-tritanium still texture is missing its CE reverse-frame animation.")
                if max(animation["frames"]) >= height // width:
                    raise ValueError("Molten-tritanium animation references a frame outside its PNG.")
            elif "frames" in animation and max(animation["frames"]) >= height // width:
                raise ValueError(f"Animation references a frame outside {png_path.relative_to(ROOT)}")
    except (OSError, UnicodeError, ValueError, KeyError, TypeError) as error:
        return fail(str(error))

    print(
        "PASS: molten tritanium preserves finite legacy flow without displacing liquids; "
        "the CE fluid animations and wrench-dismantlable machine hull are registered."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
