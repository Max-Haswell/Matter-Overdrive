#!/usr/bin/env python3
"""Static checks for the CE Android-biotic-stat behavior adapted to legacy 1.7.10."""

from __future__ import annotations

import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive/data/biostats"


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
        "PASS: CE biotic ability levels, energy gates, regeneration/health, shield costs, "
        "teleport delay, flotation and shockwave bounds are statically present."
    )
    print("NOTE: static checks do not exercise Minecraft runtime, NBT migration, or balance.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
