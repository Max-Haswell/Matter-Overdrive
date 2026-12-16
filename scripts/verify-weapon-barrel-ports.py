#!/usr/bin/env python3
"""Validate the legacy-compatible CE Doomsday and Block barrel overlays."""

from __future__ import annotations

import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(relative: str) -> str:
    return (ROOT / relative).read_text(encoding="utf-8")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def language_entries(relative: str) -> dict[str, str]:
    entries: dict[str, str] = {}
    for line_number, raw in enumerate(read(relative).splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if "=" not in raw:
            raise ValueError(f"{relative}:{line_number}: missing '='")
        key, value = raw.split("=", 1)
        key, value = key.strip(), value.strip()
        if not key or not value or key in entries:
            raise ValueError(f"{relative}:{line_number}: invalid or duplicate localization key {key!r}")
        entries[key] = value
    return entries


def main() -> int:
    try:
        barrel = read("src/main/java/matteroverdrive/items/weapon/module/WeaponModuleBarrel.java")
        build = read("build.gradle")
        expected_metadata = {
            "DAMAGE_BARREL_ID": 0,
            "FIRE_BARREL_ID": 1,
            "EXPLOSION_BARREL_ID": 2,
            "HEAL_BARREL_ID": 3,
            "DOOMSDAY_BARREL_ID": 4,
            "BLOCK_BARREL_ID": 5,
        }
        for name, value in expected_metadata.items():
            require(
                re.search(rf"public static final int {name} = {value};", barrel) is not None,
                f"WeaponModuleBarrel metadata mapping is incorrect for {name}.",
            )
        require(
            '"damage", "fire", "explosion", "heal", "doomsday", "block"' in barrel,
            "Creative subtype names do not cover metadata 0 through 5 in legacy order.",
        )
        recipe_body = barrel.split("public void registerRecipes()", 1)[1].split("    @Override", 1)[0]
        require(
            recipe_body.count("GameRegistry.addRecipe(new ShapedOreRecipe(") == 6,
            "All six CE barrel recipes must be registered with the legacy OreDictionary API.",
        )
        for tag in ('"blockGlass"', '"gemDilithium"', '"dustRedstone"', '"gemDiamond"', '"gemEmerald"'):
            require(tag in recipe_body, f"CE barrel recipes are missing OreDictionary ingredient {tag}.")
        require(
            barrel.count("new ShapedOreRecipe(new ItemStack(this, 1, DOOMSDAY_BARREL_ID)") == 1
            and barrel.count("new ShapedOreRecipe(new ItemStack(this, 1, BLOCK_BARREL_ID)") == 1,
            "Doomsday and Block barrel metadata must stay registered through ShapedOreRecipe.",
        )
        require(
            'public void registerRecipes()' in read("src/main/java/matteroverdrive/items/weapon/module/WeaponModuleRicochet.java")
            and "MatterOverdriveItems.weapon_module_barrel.registerRecipes();" in read("src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java")
            and "MatterOverdriveItems.weaponModuleRicochet.registerRecipes();" in read("src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java"),
            "CE weapon-module OreDictionary recipes must be deferred until initialization.",
        )
        ricochet = read("src/main/java/matteroverdrive/items/weapon/module/WeaponModuleRicochet.java")
        for token in ('"blockGlass"', '"slimeball"', "Items.fire_charge", "MatterOverdriveItems.tritanium_plate"):
            require(token in ricochet, f"Ricochet recipe is missing CE ingredient {token}.")
        require(
            "case DOOMSDAY_BARREL_ID:" in barrel
            and "return originalStat + 3.0f;" in barrel
            and "case BLOCK_BARREL_ID:" in barrel
            and "Reference.WS_BLOCK_DAMAGE" in barrel,
            "CE barrel stats are not adapted to the additive legacy explosion and block-progress APIs.",
        )
        require(
            '":barrel_" + names[i]' in barrel,
            "Barrel subtype icons are not registered through the legacy item icon path.",
        )
        require(
            "private int getSafeMetadata(int damage)" in barrel
            and "MathHelper.clamp_int(damage, 0, names.length - 1)" in barrel
            and "return icons == null ? itemIcon : icons[getSafeMetadata(damage)];" in barrel
            and 'names[getSafeMetadata(itemStack.getItemDamage())]' in barrel,
            "Invalid barrel metadata must be clamped before icon or localization array lookups.",
        )
        require(
            "icons[damage]" not in barrel and "names[damage]" not in barrel,
            "Weapon barrel item metadata must never index variant arrays directly.",
        )
        require(
            "['doomsday', 'block', 'ShapedOreRecipe', 'blockGlass', 'gemDilithium', 'getSafeMetadata'].each { token ->" in build
            and "Release barrel class is missing CE subtype or legacy recipe data" in build,
            "Both release JARs must contain the bounded barrel metadata adapter.",
        )

        omni = read("src/main/java/matteroverdrive/items/weapon/OmniTool.java")
        require(
            "float blockProgress = BLOCK_DAMAGE" in omni
            and "block.getPlayerRelativeBlockHardness(player, player.worldObj, x, y, z);" in omni
            and "modifyStatFromModules(Reference.WS_BLOCK_DAMAGE, itemStack, blockProgress)" in omni,
            "OmniTool must preserve legacy base mining progress and apply the Block barrel multiplier to progress.",
        )
        require(
            "metadata == WeaponModuleBarrel.DAMAGE_BARREL_ID" in omni
            and "metadata == WeaponModuleBarrel.FIRE_BARREL_ID" in omni
            and "metadata == WeaponModuleBarrel.BLOCK_BARREL_ID" in omni
            and "metadata == WeaponModuleBarrel.DOOMSDAY_BARREL_ID" not in omni,
            "OmniTool compatibility must preserve damage/fire and enable only the new Block barrel.",
        )

        weapon_sources = {
            "Phaser": "src/main/java/matteroverdrive/items/weapon/Phaser.java",
            "Phaser Rifle": "src/main/java/matteroverdrive/items/weapon/PhaserRifle.java",
            "Plasma Shotgun": "src/main/java/matteroverdrive/items/weapon/PlasmaShotgun.java",
            "Ion Sniper": "src/main/java/matteroverdrive/items/weapon/IonSniper.java",
        }
        for weapon_name, path in weapon_sources.items():
            source = read(path)
            require(
                "WeaponModuleBarrel.BLOCK_BARREL_ID" in source,
                f"{weapon_name} does not reject the OmniTool-only Block barrel.",
            )
        phaser = read(weapon_sources["Phaser"])
        require(
            "createExplosionByPlayer" in phaser and "Reference.WS_EXPLOSION_DAMAGE" in phaser,
            "Doomsday's legacy Phaser splash/explosion path is missing.",
        )

        dig_packet = read("src/main/java/matteroverdrive/network/packet/server/PacketDigBlock.java")
        for token in (
            "canDig(heldStack",
            "canPlayerEdit(x, y, z",
            "getDistanceSq(x + 0.5",
            "isBlockProtected(worldserver",
        ):
            require(token in dig_packet, f"Server-side OmniTool dig guard is missing: {token}.")

        items = read("src/main/java/matteroverdrive/init/MatterOverdriveItems.java")
        for subtype in ("DOOMSDAY_BARREL_ID", "BLOCK_BARREL_ID"):
            require(subtype in items, f"Android House/crashed-ship chest loot omits {subtype}.")
        cargo_ship = read("src/main/java/matteroverdrive/world/MOWorldGenCargoShip.java")
        require(
            "loot(MatterOverdriveItems.weapon_module_barrel, 4, 8)" in cargo_ship
            and "loot(MatterOverdriveItems.weapon_module_barrel, 5, 8)" in cargo_ship,
            "Cargo Ship loot does not include both newly supported barrel metadata values.",
        )
        trades = read("src/main/java/matteroverdrive/handler/village/TradeHandlerMadScientist.java")
        require(
            "for (int metadata = 3; metadata <= 5; metadata++)" in trades
            and "new ItemStack(MatterOverdriveItems.weapon_module_barrel, 1, metadata)" in trades,
            "Mad Scientist trades do not cover the legacy Heal barrel and both CE variants.",
        )

        en = language_entries("src/main/resources/assets/mo/lang/en_US.lang")
        ru = language_entries("src/main/resources/assets/mo/lang/ru_RU.lang")
        for key in ("item.weapon_module_barrel.doomsday.name", "item.weapon_module_barrel.block.name"):
            require(key in en and key in ru, f"English/Russian barrel localization is incomplete for {key}.")

        for subtype in ("doomsday", "block"):
            path = ROOT / f"src/main/resources/assets/mo/textures/items/barrel_{subtype}.png"
            data = path.read_bytes()
            require(data.startswith(b"\x89PNG\r\n\x1a\n"), f"Barrel texture is not a PNG: {path.relative_to(ROOT)}")
            require(len(data) >= 24 and data[12:16] == b"IHDR", f"Barrel PNG is missing an IHDR: {path.relative_to(ROOT)}")
            width, height = struct.unpack(">II", data[16:24])
            require(width > 0 and height > 0, f"Barrel PNG has invalid dimensions: {path.relative_to(ROOT)}")

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: CE barrel metadata, legacy recipes/stats, weapon support, protected mining, loot, trades, and resources.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
