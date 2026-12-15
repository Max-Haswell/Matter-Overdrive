#!/usr/bin/env python3
"""Guard the legacy Forge cancellation hook for Pylon multiblock formation."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
EVENT = ROOT / "src/main/java/matteroverdrive/api/multiblock/MultiblockFormEvent.java"
PYLON = ROOT / "src/main/java/matteroverdrive/machines/dimensional_pylon/TileEntityMachineDimensionalPylon.java"
BUILD = ROOT / "build.gradle"


def require(source: str, fragments: tuple[str, ...], label: str) -> None:
    missing = [fragment for fragment in fragments if fragment not in source]
    if missing:
        raise AssertionError(f"{label} is missing: {', '.join(repr(fragment) for fragment in missing)}")


def method_source(source: str, signature: str) -> str:
    """Return one Java method, using balanced braces from its opening body."""
    start = source.find(signature)
    if start < 0:
        raise AssertionError(f"Java method not found: {signature}")
    opening = source.find("{", start)
    if opening < 0:
        raise AssertionError(f"Java method has no body: {signature}")

    depth = 0
    for index in range(opening, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[start : index + 1]
    raise AssertionError(f"Unclosed Java method body: {signature}")


def main() -> int:
    try:
        event = EVENT.read_text(encoding="utf-8")
        pylon = PYLON.read_text(encoding="utf-8")
        build = BUILD.read_text(encoding="utf-8")

        require(
            event,
            (
                "import cpw.mods.fml.common.eventhandler.Cancelable;",
                "import net.minecraftforge.event.world.BlockEvent;",
                "@Cancelable\npublic class MultiblockFormEvent extends BlockEvent",
                "public MultiblockFormEvent(World world, int x, int y, int z, Block block, int blockMetadata,",
                "super(x, y, z, world, block, blockMetadata);",
                "public Multiblock getMultiblock()",
                'PYLON("pylon")',
                "public static Multiblock getMultiblock(String name)",
                "public String getName()",
            ),
            "Legacy cancelable MultiblockFormEvent API",
        )
        require(
            pylon,
            (
                "import matteroverdrive.api.multiblock.MultiblockFormEvent;",
                "import net.minecraftforge.common.MinecraftForge;",
                "private static final int STRUCTURE_WIDTH = 2;",
                "private static final int STRUCTURE_HEIGHT = 3;",
            ),
            "Pylon multiblock event wiring",
        )
        require(
            build,
            (
                "'matteroverdrive/api/multiblock/MultiblockFormEvent.class'",
                "'matteroverdrive/api/multiblock/MultiblockFormEvent$Multiblock.class'",
            ),
            "Client/server release packaging for the public Pylon event API",
        )
        width = int(re.search(r"STRUCTURE_WIDTH = (\d+);", pylon).group(1))
        height = int(re.search(r"STRUCTURE_HEIGHT = (\d+);", pylon).group(1))
        if width * height * width != 12:
            raise AssertionError("The Pylon structure must contain exactly twelve blocks (2x3x2)")

        try_form = method_source(pylon, "public boolean tryFormStructure(")
        require(
            try_form,
            (
                "if (world.isRemote || linked || world.getBlock(clickedX, clickedY, clickedZ)",
                "if (canFormAt(world, minX, minY, minZ)) {\n                        return formAt(world, minX, minY, minZ);",
            ),
            "Server-only Pylon formation and cancellation result propagation",
        )

        can_form = method_source(pylon, "private boolean canFormAt(")
        require(
            can_form,
            (
                "for (int xOffset = 0; xOffset < STRUCTURE_WIDTH; xOffset++)",
                "for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++)",
                "for (int zOffset = 0; zOffset < STRUCTURE_WIDTH; zOffset++)",
                "if (!world.blockExists(x, y, z)",
                "world.getBlock(x, y, z) != matteroverdrive.init.MatterOverdriveBlocks.pylon",
                "world.getBlockMetadata(x, y, z) != matteroverdrive.blocks.BlockPylon.TYPE_NORMAL",
                "!(tile instanceof TileEntityMachineDimensionalPylon)",
                "|| ((TileEntityMachineDimensionalPylon) tile).isPartOfStructure())",
            ),
            "Validation of all normal, unlinked Pylon blocks before event dispatch",
        )
        if re.search(r"(?:setBlock|setBlockMetadata|linkToMain|markDirty|forceSync)\s*\(", can_form):
            raise AssertionError("Pylon candidate validation must not mutate any of the twelve blocks")

        formation = method_source(pylon, "private boolean formAt(")
        require(
            formation,
            (
                "MinecraftForge.EVENT_BUS.post(new MultiblockFormEvent(world,",
                "controllerX, controllerY, controllerZ,",
                "world.getBlock(controllerX, controllerY, controllerZ)",
                "world.getBlockMetadata(controllerX, controllerY, controllerZ)",
                "MultiblockFormEvent.Multiblock.PYLON",
                "controller.linkToMain(controllerX, controllerY, controllerZ);",
                "matteroverdrive.blocks.BlockPylon.TYPE_MAIN",
                "for (int xOffset = 0; xOffset < STRUCTURE_WIDTH; xOffset++)",
                "for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++)",
                "for (int zOffset = 0; zOffset < STRUCTURE_WIDTH; zOffset++)",
                "if (x == controllerX && y == controllerY && z == controllerZ)",
                "continue;",
                "child.linkToMain(controllerX, controllerY, controllerZ);",
                "matteroverdrive.blocks.BlockPylon.TYPE_DUMMY",
                "return true;",
            ),
            "Pylon event position, type, and 2x3x2 formation path",
        )
        event_post = formation.find("MinecraftForge.EVENT_BUS.post(new MultiblockFormEvent(")
        cancel_return = formation.find("return false;", event_post)
        cancel_guard = re.search(
            r"if\s*\(\s*MinecraftForge\.EVENT_BUS\.post\s*\(\s*new\s+MultiblockFormEvent\s*\("
            r"[\s\S]*?MultiblockFormEvent\.Multiblock\.PYLON\s*\)\s*\)\s*\)\s*"
            r"\{\s*return false;\s*\}",
            formation,
        )
        if event_post < 0 or cancel_return < event_post or cancel_guard is None:
            raise AssertionError("A canceled Pylon form event must return before formation changes")

        mutations = (
            "controller.linkToMain(",
            "world.setBlockMetadataWithNotify(",
            "child.linkToMain(",
            "controller.forceSync();",
            "controller.markDirty();",
            "world.markBlockForUpdate(",
        )
        for mutation in mutations:
            position = formation.find(mutation)
            if position < 0:
                raise AssertionError(f"Pylon formation mutation not found: {mutation}")
            if position < cancel_return:
                raise AssertionError(f"Pylon mutation {mutation!r} occurs before the event cancellation guard")

        if formation.count("world.setBlockMetadataWithNotify(") != 2:
            raise AssertionError("Expected a controller metadata-write site and a looped dummy metadata-write site, both after the veto")
        if formation.count("linkToMain(") != 2:
            raise AssertionError("Expected the controller and each dummy to be linked only after the veto")

        print(
            "PASS: a canceled Pylon MultiblockFormEvent exits before any controller/dummy link, "
            "metadata, sync, or update mutation; the candidate is prevalidated as twelve normal blocks."
        )
        return 0
    except (OSError, UnicodeError, AssertionError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
