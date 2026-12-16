#!/usr/bin/env python3
"""Guard the legacy WAILA provider and CE quest-sound adapters."""

from __future__ import annotations

import sys
from pathlib import Path
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
PROVIDERS = JAVA / "compat/modules/waila/provider"


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        compat = read(JAVA / "compat/modules/waila/CompatWaila.java")
        require(
            compat,
            (
                '@Compat("Waila")',
                'FMLInterModComms.sendMessage("Waila", "register"',
                "new WeaponStation(), BlockWeaponStation.class",
                "new StarMap(), BlockStarMap.class",
                "new Transporter(), BlockTransporter.class",
                "new Replicator(), BlockReplicator.class",
                "new Matter(), BlockDecomposer.class",
                "new Matter(), BlockMatterRecycler.class",
                "new Matter(), BlockMatterAnalyzerCE.class",
                "new Matter(), BlockFusionReactorController.class",
            ),
            "Legacy WAILA registration",
        )

        matter = read(PROVIDERS / "Matter.java")
        require(
            matter,
            (
                "tileEntity instanceof MOTileEntityMachineMatter",
                "machine.getMatterStored()",
                "machine.getMatterCapacity()",
                "MatterHelper.MATTER_UNIT",
            ),
            "Matter tooltip provider",
        )

        replicator = read(PROVIDERS / "Replicator.java")
        require(
            replicator,
            (
                "tileEntity instanceof TileEntityMachineReplicator",
                "machine.getMatterStored()",
                "machine.getTaskQueue(0).peek()",
                "task.getPattern() != null",
                'String.format("Replicating %s"',
            ),
            "Replicator tooltip provider",
        )

        starmap = read(PROVIDERS / "StarMap.java")
        require(
            starmap,
            (
                "zoomLevel >= 0 && zoomLevel < LEVELS.length",
                '"gui.tooltip.starmap.current_mode"',
                '"gui.tooltip.page.planet_stats"',
                '"gui.tooltip.page.unknown"',
            ),
            "Star Map tooltip provider",
        )
        legacy_starmap = read(JAVA / "tile/TileEntityMachineStarMap.java")
        require(
            legacy_starmap,
            (
                "int zoomLevel = starMap.getZoomLevel();",
                "zoomLevel >= 0 && zoomLevel < levels.length",
                "MOStringHelper.translateToLocal(levels[zoomLevel])",
                'MOStringHelper.translateToLocal("gui.tooltip.page.unknown")',
            ),
            "legacy Star Map tooltip fallback",
        )
        if "translateToLocal(levels[starMap.zoomLevel])" in legacy_starmap:
            raise ValueError("legacy Star Map tooltip must not index zoom levels before validating the stored level")
        build = read(ROOT / "build.gradle")
        require(
            build,
            (
                "'matteroverdrive/tile/TileEntityMachineStarMap.class'",
                "'matteroverdrive/compat/modules/waila/provider/StarMap.class'",
                "starMapTileClassText.contains('gui.tooltip.page.unknown')",
                "starMapProviderClassText.contains('gui.tooltip.page.unknown')",
            ),
            "client/server Star Map tooltip JAR guard",
        )
        require(
            read(ROOT / "src/main/resources/assets/mo/lang/en_US.lang"),
            ("gui.tooltip.page.unknown=Unknown",),
            "English invalid Star Map zoom fallback",
        )
        require(
            read(ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang"),
            ("gui.tooltip.page.unknown=Неизвестно",),
            "Russian invalid Star Map zoom fallback",
        )

        transporter = read(PROVIDERS / "Transporter.java")
        require(
            transporter,
            (
                "tileEntity instanceof ITransportList",
                "tileEntity.getClass().getMethod(\"getSelectedLocation\")",
                "location.x, location.y, location.z",
                "transporter.getEnergyStorage().getEnergyStored()",
                "transporter.getMatterStored()",
            ),
            "Transporter tooltip provider",
        )

        weapon_station = read(PROVIDERS / "WeaponStation.java")
        require(
            weapon_station,
            (
                "weaponStation.INPUT_SLOT",
                "weapon != null && weapon.stackSize > 0",
                '"Current Weapon: "',
            ),
            "Weapon Station tooltip provider",
        )

        for label, source in (
            ("WAILA registration", compat),
            ("Matter", matter),
            ("Replicator", replicator),
            ("Star Map", starmap),
            ("Legacy Star Map", legacy_starmap),
            ("Transporter", transporter),
            ("Weapon Station", weapon_station),
        ):
            if any(modern in source for modern in ("net.minecraft.util.math.", "TextFormatting", "ItemStack.EMPTY")):
                raise ValueError(f"{label} adapter contains a post-1.7 Minecraft API reference.")
        optional_cc_references = ("dan200.computercraft.api", "TileEntityMachineTransporter",
                                  "TileEntityMachineFusionReactorController")
        if any(reference in compat or reference in transporter for reference in optional_cc_references):
            raise ValueError("WAILA adapter source must not compile against optional ComputerCraft TE interfaces.")

        sound_reward = read(JAVA / "data/quest/rewards/SoundReward.java")
        require(
            sound_reward,
            (
                "implements IQuestReward",
                "entityPlayer.worldObj.isRemote",
                "playSoundAtEntity(entityPlayer, soundName, volume, pitch)",
            ),
            "Legacy quest sound reward",
        )
        trade_route = read(JAVA / "data/quest/logic/QuestLogicTradeRoute.java")
        require(
            trade_route,
            (
                "new SoundReward(Reference.MOD_ID + \":shield_power_up\")",
                "tileEntity instanceof TileEntityTritaniumCrate && completeObjective(questStack, entityPlayer)",
                "CAPTAIN_CHEST_SOUND.giveReward(questStack, entityPlayer)",
            ),
            "Trade Route objective sound",
        )

        sounds_json = read(ROOT / "src/main/resources/assets/mo/sounds.json")
        require(sounds_json, ('"shield_power_up"',), "Legacy sound registry")
        with ZipFile(ROOT / "lib/mo-1.2.jar") as base_jar:
            if "assets/mo/sounds/shield_power_up.ogg" not in base_jar.namelist():
                raise ValueError("Legacy shield_power_up sound asset is absent from the base mod JAR.")

    except (OSError, UnicodeError, ValueError, BadZipFile) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("Legacy WAILA providers, including both safe Star Map zoom paths, and CE Trade Route sound adapter checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
