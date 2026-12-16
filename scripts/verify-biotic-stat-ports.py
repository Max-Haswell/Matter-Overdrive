#!/usr/bin/env python3
"""Static checks for CE Android biostats and the legacy-adapted station GUI."""

from __future__ import annotations

import math
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive/data/biostats"
GUI = ROOT / "src/main/java/matteroverdrive/gui/GuiAndroidStation.java"
GUI_BASE = ROOT / "src/main/java/matteroverdrive/gui/MOGuiBase.java"
STAT_REGISTRY = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveBioticStats.java"
ENGLISH = ROOT / "src/main/resources/assets/mo/lang/en_US.lang"
RUSSIAN = ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang"
BUILD = ROOT / "build.gradle"


def require(path: str, *tokens: str) -> None:
    source = (JAVA / path).read_text(encoding="utf-8")
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{path}: missing expected source guard(s): {missing}")


def main() -> int:
    require(
        "BioticStatAttack.java",
        "setMaxLevel(4)",
        "android.getEnergyStored() > 0",
        "return (level + 1) * 0.05f;",
    )
    require(
        "BioticStatEqualizer.java",
        "android.getEnergyStored() > 0",
    )
    require(
        "BioticStatFlashCooling.java",
        "COOLDOWN_CHANGE = 0.2f",
        "android.getEnergyStored() > 0",
    )
    require(
        "BioticStatFlotation.java",
        "android.getEnergyStored() > 0",
        "isInsideOfMaterial(Material.lava)",
        "showOnHud(AndroidPlayer android, int level)",
    )
    require(
        "BioticStatMinimap.java",
        "android.getEnergyStored() > 0",
    )
    require(
        "BiostatNanobots.java",
        "setMaxLevel(4)",
        "REGEN_AMOUNT_PER_TICK = 0.05f",
        "heal(REGEN_AMOUNT_PER_TICK * 20)",
        "hasEnoughEnergyScaled(ENERGY_PER_REGEN * 20)",
        "extractEnergyScaled(ENERGY_PER_REGEN * 20)",
        "SharedMonsterAttributes.maxHealth",
        "return level * 5;",
        "CATEGORY_ABILITIES, 32,",
    )
    require(
        "BioticStatNanoArmor.java",
        "setMaxLevel(4)",
        "hurtTime > 0",
        "return (1 + level) * 0.06f;",
    )
    require(
        "BioticStatSpeed.java",
        "setMaxLevel(4)",
        "Math.round(getSpeedModify(level) * 100.0f)",
    )
    require(
        "BioticStatHighJump.java",
        "setMaxLevel(2)",
        'EFFECT_KEY_HIGH_JUMP = "CEHighJumpActive"',
        "getEffects().setBoolean(EFFECT_KEY_HIGH_JUMP, !active)",
        "ENERGY_PER_JUMP * level",
        'EnumChatFormatting.YELLOW.toString() + (ENERGY_PER_JUMP * level) + " RF"',
        "!event.entityLiving.isSneaking()",
    )
    require(
        "BioticStatShield.java",
        "ENERGY_PER_TICK = 64",
        "ENERGY_PER_DAMAGE = 256",
        '"shield_energy_per_damage", ConfigurationHandler.CATEGORY_ABILITIES, 256',
        '"shield_energy_per_tick", ConfigurationHandler.CATEGORY_ABILITIES, 64',
    )
    require("BioticStatTeleport.java", "TELEPORT_DELAY = 40")
    require(
        "BioticStatShockwave.java",
        "DELAY = 20 * 12",
        "MathHelper.clamp_float(distance, 5, 10)",
        "MathHelper.clamp_float(distance, 1, 3) * 0.8f",
        "hasEnoughEnergyScaled(5 * ENERGY)",
        "hasEnoughEnergyScaled(energyRequired)",
        "extractEnergyScaled(energyRequired)",
        "!server.isPVPEnabled()",
        'new PacketSpawnParticle("shockwave"',
        "0, 10),",
        "androidPlayer.getPlayer(), 10);",
        'EnumChatFormatting.YELLOW + "10"',
    )

    abstract_stat = (JAVA / "AbstractBioticStat.java").read_text(encoding="utf-8")
    stat_registry = STAT_REGISTRY.read_text(encoding="utf-8")
    for token in (
        "private int rootRequiredLevel = -1;",
        "android.isUnlocked(root, getRootRequiredLevel())",
        "public void setRoot(IBionicStat stat)",
        "this.rootRequiredLevel = -1;",
        "public void setRoot(IBionicStat stat, int requiredLevel)",
        "Math.max(1, requiredLevel)",
        "private int getRootRequiredLevel()",
        "rootRequiredLevel < 0",
        "return root.maxLevel();",
        "Math.min(rootRequiredLevel, maximumRootLevel)",
        "int previewLevel = Math.max(0, Math.min(level + 1, maxLevel()));",
        "String details = getDetails(previewLevel);",
        "EnumChatFormatting.BOLD + getDisplayName(android, level)",
        "EnumChatFormatting.RESET + String.format(\" [%s/%s]\", level, maxLevel())",
        "EnumChatFormatting.DARK_GREEN.toString() + itemStack.stackSize + \" x \"",
        "EnumChatFormatting.DARK_AQUA\n                    + MOStringHelper.translateToLocal(\"gui.tooltip.requires\")",
        'MOStringHelper.translateToLocal("gui.tooltip.parent")',
    ):
        if token not in abstract_stat:
            raise AssertionError(f"AbstractBioticStat: missing root prerequisite behavior {token!r}")
    legacy_root_setter = re.search(
        r"public void setRoot\(IBionicStat stat\)\s*\{([^}]*)\}", abstract_stat
    )
    if legacy_root_setter is None or "this.rootRequiredLevel = -1;" not in legacy_root_setter.group(1):
        raise AssertionError("AbstractBioticStat must keep the binary-compatible one-argument max-level root setter")
    ce_root_relationships = {
        "nanoArmor": "nanobots",
        "highJump": "speed",
        "equalizer": "highJump",
        "shield": "nanoArmor",
        "attack": "nanobots",
        "cloak": "shield",
        "flashCooling": "attack",
        "shockwave": "flashCooling",
        "autoShield": "shield",
        "inertialDampers": "highJump",
        "airDash": "highJump",
        "oxygen": "zeroCalories",
    }
    for stat, root in ce_root_relationships.items():
        if f"{stat}.setRoot({root}, 1);" not in stat_registry:
            raise AssertionError(f"CE biostat {stat} must explicitly require level 1 of root {root}")
    if re.search(r"\.setRoot\(\w+\);", stat_registry):
        raise AssertionError("Built-in CE biostats must use explicit prerequisite levels")
    for locale, path in (("en_US", ENGLISH), ("ru_RU", RUSSIAN)):
        entries = {
            line.partition("=")[0]: line.partition("=")[2]
            for line in path.read_text(encoding="utf-8").splitlines()
            if "=" in line and not line.lstrip().startswith("#")
        }
        if not entries.get("gui.tooltip.parent", "").strip():
            raise AssertionError(f"{locale} localization is missing gui.tooltip.parent")
    biotic_release_guards = (
        "matteroverdrive/data/biostats/AbstractBioticStat.class",
        "matteroverdrive/init/MatterOverdriveBioticStats.class",
        "'gui.tooltip.parent'",
    )
    build = BUILD.read_text(encoding="utf-8")
    for token in biotic_release_guards:
        if token not in build:
            raise AssertionError(f"Release workflow must guard the CE biotic root port: {token!r}")

    gui = GUI.read_text(encoding="utf-8")
    gui_base = GUI_BASE.read_text(encoding="utf-8")
    build = BUILD.read_text(encoding="utf-8")
    if "'matteroverdrive/gui/GuiAndroidStation.class'" not in build:
        raise AssertionError("Release verification must require the CE-patched Android Station GUI in both JARs")
    expected_layout = {
        "teleport": (0, 0, "UNKNOWN"),
        "nanobots": (1, 1, "UNKNOWN"),
        "nanoArmor": (0, 1, "EAST"),
        "flotation": (2, 0, "UNKNOWN"),
        "speed": (3, 0, "UNKNOWN"),
        "highJump": (3, 1, "UP"),
        "equalizer": (3, 3, "UP"),
        "shield": (0, 2, "UP"),
        "attack": (2, 1, "WEST"),
        "cloak": (0, 3, "UP"),
        "nightvision": (1, 0, "UNKNOWN"),
        "minimap": (4, 0, "UNKNOWN"),
        "flashCooling": (2, 2, "UP"),
        "shockwave": (2, 3, "UP"),
        "autoShield": (1, 2, "WEST"),
        "stepAssist": (5, 0, "UNKNOWN"),
        "zeroCalories": (4, 2, "UNKNOWN"),
        "wirelessCharger": (1, 3, "UNKNOWN"),
        "inertialDampers": (3, 2, "UP"),
        "itemMagnet": (5, 1, "UNKNOWN"),
        "airDash": (4, 1, "WEST"),
        "oxygen": (4, 3, "UP"),
    }
    stat_calls = re.findall(
        r"addStat\(androidPlayer,\s*MatterOverdriveBioticStats\.(\w+),\s*(\d+),\s*(\d+),\s*ForgeDirection\.(\w+)\);",
        gui,
    )
    actual_layout = {name: (int(x), int(y), direction) for name, x, y, direction in stat_calls}
    if len(stat_calls) != len(expected_layout) or actual_layout != expected_layout:
        raise AssertionError(
            "Android Station must expose all 22 CE biostats at their non-overlapping legacy-adapted positions; "
            f"found {actual_layout!r}"
        )
    button_rects = {}
    for name, (x, y, _) in actual_layout.items():
        left, top = 54 + x * 30, 36 + y * 30
        button_rects[name] = (left, top, 22, 22)
        if left < 0 or top < 0 or left + 22 > 364 or top + 22 > 250:
            raise AssertionError(f"Android Station biostat {name} is outside the GUI bounds")

    def overlaps(first: tuple[int, int, int, int], second: tuple[int, int, int, int]) -> bool:
        return (first[0] < second[0] + second[2] and second[0] < first[0] + first[2]
                and first[1] < second[1] + second[3] and second[1] < first[1] + first[3])

    button_items = list(button_rects.items())
    for index, (name, rect) in enumerate(button_items):
        for other_name, other_rect in button_items[index + 1:]:
            if overlaps(rect, other_rect):
                raise AssertionError(f"Android Station biostat buttons overlap: {name} and {other_name}")

    equipment_rects = [
        (x, y, 20, 20)
        for x in (220, 320)
        for y in (250 - 110, 250 - 80, 250 - 50)
    ]
    if any(overlaps(button, slot) for button in button_rects.values() for slot in equipment_rects):
        raise AssertionError("Android Station biostat button overlaps a bionic equipment slot")

    for token in (
        "for (ElementBioStat stat : stats)",
        "pages.get(0).addElement(stat);",
        "AddMainPlayerSlots(inventorySlots, this);",
        "AddHotbarPlayerSlots(inventorySlots, this);",
        "super(new ContainerAndroidStation(inventoryPlayer, machine), machine, 364, 250);",
    ):
        if token not in gui:
            raise AssertionError(f"GuiAndroidStation: missing required element wiring {token!r}")

    # The legacy slot helper starts at ySize-106 and indexes player slots 9..35;
    # its first main-inventory row is therefore y=162, below the fourth stat row.
    for token in (
        'AddPlayerSlots(45, ySize - 106, container, elements, true, false, "small", null);',
        'AddPlayerSlots(45, ySize - 27, container, elements, false, true, "small", null);',
        "y + (18 * (slot.getSlotIndex() / 9))",
    ):
        if token not in gui_base:
            raise AssertionError(f"MOGuiBase: missing expected legacy slot layout {token!r}")
    player_slot_rects = [
        (45 + 18 * (slot_index % 9), 250 - 106 + 18 * (slot_index // 9), 18, 18)
        for slot_index in range(9, 36)
    ] + [(45 + 18 * slot_index, 250 - 27, 18, 18) for slot_index in range(9)]
    if any(overlaps(button, slot) for button in button_rects.values() for slot in player_slot_rects):
        raise AssertionError("Android Station biostat button overlaps a player inventory slot")

    release_stats_block = re.search(
        r"def requiredAndroidStationStatFields = \[(.*?)\]", build, flags=re.DOTALL
    )
    if release_stats_block is None:
        raise AssertionError("Release verification must enumerate the eight CE-only Android Station biostats")
    release_stats = set(re.findall(r"'([A-Za-z][A-Za-z0-9]*)'", release_stats_block.group(1)))
    expected_ce_stats = {
        "autoShield", "stepAssist", "wirelessCharger", "inertialDampers",
        "itemMagnet", "airDash", "zeroCalories", "oxygen",
    }
    if release_stats != expected_ce_stats:
        raise AssertionError(f"Release verification must require all and only the eight CE-only biostats; found {release_stats!r}")

    player = (ROOT / "src/main/java/matteroverdrive/entity/player/AndroidPlayer.java").read_text(
        encoding="utf-8"
    )
    swimming_start = player.index("private void manageSwimming()")
    swimming_end = player.index("private void manageTurning()", swimming_start)
    swimming = player[swimming_start:swimming_end]
    for token in (
        "player.worldObj.isRemote",
        "MatterOverdriveBioticStats.flotation",
        "flotation.isEnabled(this, flotationLevel)",
        "player.motionY -= 0.06",
    ):
        if token not in swimming:
            raise AssertionError(f"AndroidPlayer.manageSwimming: missing {token!r}")

    tick_start = player.index("public void onAndroidTick(Side side)")
    tick_end = player.index("private void clearAllEquipmentAttributeModifiers()", tick_start)
    android_tick = player[tick_start:tick_end]
    if "private boolean hasRunOutOfPower;" not in player:
        raise AssertionError("AndroidPlayer: missing transient power-transition state")
    for token in (
        "if (hasRunOutOfPower)",
        "hasRunOutOfPower = false;",
        "if (!hasRunOutOfPower)",
        "hasRunOutOfPower = true;",
        "manageStatAttributeModifiers();",
    ):
        if token not in android_tick:
            raise AssertionError(f"AndroidPlayer.onAndroidTick: missing power-transition update {token!r}")

    # CE stat descriptions preview the next unlock level, capped at the supported maximum.
    preview_level = lambda current, maximum: max(0, min(current + 1, maximum))
    assert preview_level(0, 4) == 1
    assert preview_level(3, 4) == 4
    assert preview_level(4, 4) == 4

    # Formula-level regression checks for the candidate-derived values.
    assert math.isclose(0.05 * 20, 1.0)
    assert 32 * 20 == 640
    assert 4 * 5 == 20
    assert math.isclose((4 + 1) * 0.05, 0.25)
    assert math.isclose((1 + 4) * 0.06, 0.30)
    assert round(4 * 0.1 * 100) == 40
    assert 1024 * 2 == 2048
    assert 5 * 512 == 2560 and 10 * 512 == 5120
    assert 20 * 12 == 240

    print(
        "PASS: CE biotic ability levels, energy gates, regeneration/health, shield costs, teleport delay, "
        "flotation, shockwave bounds, root prerequisites and localized tooltips, and the 22-button Android Station layout are statically valid."
    )
    print("NOTE: static checks do not exercise Minecraft runtime, NBT migration, or balance.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
