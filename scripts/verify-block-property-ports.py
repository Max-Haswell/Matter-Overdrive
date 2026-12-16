#!/usr/bin/env python3
"""Static checks for safely adapted CE block-property changes on Forge 1.7.10."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def require(path: Path, *tokens: str) -> str:
    source = path.read_text(encoding="utf-8")
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{path.relative_to(ROOT)}: missing {missing}")
    return source


def main() -> int:
    dilithium = require(
        JAVA / "blocks/ores/DilithiumOre.java",
        "public class DilithiumOre extends MOBlock",
        'public DilithiumOre(String name)',
        'this.setHardness(4.0f)',
        'this.setHarvestLevel("pickaxe", 2)',
        'this.setResistance(5.0f)',
        "return MatterOverdriveItems.dilithium_crystal;",
        "quantityDroppedWithBonus(int fortune, Random random)",
        "getExpDrop(IBlockAccess world, int p_149690_5_, int p_149690_7_)",
    )
    if 'this.setHarvestLevel("pickaxe", 3)' in dilithium:
        raise AssertionError("Dilithium Ore must use the CE-candidate harvest level 2")

    holo = require(
        JAVA / "blocks/BlockHoloSign.java",
        "public class BlockHoloSign extends BlockCT implements IDismantleable, ITileEntityProvider",
        "public BlockHoloSign(Material material, String name)",
        "this.setHardness(20f)",
        "this.setResistance(9.0f)",
        'this.setHarvestLevel("pickaxe", 2)',
        "public TileEntity createNewTileEntity(World world, int meta)",
        "public ArrayList<ItemStack> dismantleBlock(EntityPlayer player, World world, int x, int y, int z, boolean returnDrops)",
    )
    if "setBoundingBox(" in holo:
        raise AssertionError("do not copy the provisional candidate's inverted HoloSign bounding box")

    microwave = require(
        JAVA / "blocks/BlockMicrowave.java",
        "setHardness(20.0F)",
        "setResistance(9.0F)",
        'setHarvestLevel("pickaxe", 2)',
        "setHasGui(true)",
        "if (side < 0 || side >= ForgeDirection.OPPOSITES.length) {\n            return this.blockIcon;\n        }",
    )
    if "ForgeDirection.OPPOSITES[side]" not in microwave:
        raise AssertionError("Microwave back-face lookup must keep its six-way legacy orientation mapping.")
    build = (ROOT / "build.gradle").read_text(encoding="utf-8")
    if "|| !microwaveBlockText.contains('OPPOSITES')" not in build:
        raise AssertionError("Client/server JAR verification must retain the microwave orientation-guard check.")

    print("PASS: CE block-property ports retain legacy entry points, safe HoloSign bounds, and bounded microwave icon sides.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
