#!/usr/bin/env python3
"""Validate the CE explosive-projectile behavior adapted to the legacy API."""

from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(relative: str) -> str:
    return (ROOT / relative).read_text(encoding="utf-8")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"Could not find method {signature!r}")

    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"Could not find the body for {signature!r}")

    depth = 0
    quote: str | None = None
    escaped = False
    for index in range(opening, len(source)):
        char = source[index]
        if quote is not None:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
            continue

        if char in ('"', "'"):
            quote = char
        elif char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1 : index]

    raise ValueError(f"Unclosed method body for {signature!r}")


def main() -> int:
    try:
        projectile = read("src/main/java/matteroverdrive/entity/weapon/PlasmaBolt.java")
        set_weapon = method_body(projectile, "public void setWeapon(ItemStack weapon)")
        for token in (
            "this.explodeMultiply = 0;",
            "weapon.getItem() instanceof EnergyWeapon",
            "WeaponHelper.modifyStat(Reference.WS_EXPLOSION_DAMAGE, weapon, 0)",
            "getWeaponBaseDamage(weapon) * 0.3f * explosionAmount",
        ):
            require(token in set_weapon, f"PlasmaBolt weapon setup is missing {token!r}.")

        update = method_body(projectile, "public void onUpdate()")
        require(
            "this.manageExplosions(mop);" in update
            and "if (!this.manageExplosions(mop))" in update,
            "Entity and block impacts must both route through the explosion handler.",
        )

        explosions = method_body(projectile, "private boolean manageExplosions(MovingObjectPosition hit)")
        for token in (
            "if (this.explodeMultiply <= 0)",
            "this.worldObj.isRemote",
            "this.manageClientExplosions(hit)",
            "new Explosion(this.worldObj, this, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord, this.explodeMultiply)",
            "explosion.isFlaming = false;",
            "explosion.isSmoking = false;",
            "ForgeEventFactory.onExplosionStart(this.worldObj, explosion)",
            "explosion.doExplosionA();",
            'Reference.MOD_ID + ":explosive_shot"',
            "return true;",
        ):
            require(token in explosions, f"Legacy explosion handling is missing {token!r}.")
        require(
            "doExplosionB(" not in explosions,
            "Projectile blasts must not apply the terrain-damaging explosion phase.",
        )

        visuals = method_body(projectile, "private void manageClientExplosions(MovingObjectPosition hit)")
        require(
            "for (int i = 0; i < 7; i++)" in visuals
            and "EntityExplodeFX" in visuals
            and "this.explodeMultiply * 0.2f" in visuals,
            "Client explosion visuals should adapt the CE center-and-six-particle effect.",
        )
        on_hit = method_body(projectile, "protected void onHit(MovingObjectPosition hit)")
        require(
            'spawnParticle("largesmoke"' in on_hit,
            "The CE block-hit smoke effect is missing its legacy particle adaptation.",
        )

        nbt_write = method_body(projectile, "public void writeEntityToNBT(NBTTagCompound tagCompound)")
        nbt_read = method_body(projectile, "public void readEntityFromNBT(NBTTagCompound tagCompound)")
        spawn_write = method_body(projectile, "public void writeSpawnData(ByteBuf buffer)")
        spawn_read = method_body(projectile, "public void readSpawnData(ByteBuf additionalData)")
        require('setFloat("explodeMultiply", this.explodeMultiply)' in nbt_write,
                "Explosion strength is not saved to projectile NBT.")
        require('getFloat("explodeMultiply")' in nbt_read,
                "Explosion strength is not restored from projectile NBT.")
        require("buffer.writeFloat(this.explodeMultiply);" in spawn_write,
                "Explosion strength is not synchronized to tracking clients.")
        require("this.explodeMultiply = additionalData.readFloat();" in spawn_read,
                "Explosion strength is not read from projectile spawn data.")

        shotgun = read("src/main/java/matteroverdrive/items/weapon/PlasmaShotgun.java")
        pellet_spawn = method_body(shotgun, "public PlasmaBolt[] spawnProjectile(")
        require(
            "WeaponHelper.modifyStat(Reference.WS_EXPLOSION_DAMAGE, weapon, 0)" in pellet_spawn
            and "bolts[i].setExplodeMultiply(" in pellet_spawn
            and "/ Math.max(1, shot.getCount())" in pellet_spawn,
            "Shotgun blast strength must be distributed across pellets like the CE implementation.",
        )

        sounds = json.loads(read("src/main/resources/assets/mo/sounds.json"))
        require("explosive_shot" in sounds, "The legacy sound registry has no explosive_shot event.")
        require(
            sounds["explosive_shot"].get("category") == "player"
            and sounds["explosive_shot"].get("sounds", [{}])[0].get("name") == "weapon/explosive_shot",
            "The legacy explosive_shot event points at the wrong category or sound asset.",
        )
        sound_path = ROOT / "src/main/resources/assets/mo/sounds/weapon/explosive_shot.ogg"
        require(sound_path.is_file() and sound_path.read_bytes().startswith(b"OggS"),
                "The explosive-shot OGG asset is missing or invalid.")

    except (OSError, UnicodeError, ValueError, json.JSONDecodeError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: CE projectile blast strength, safe legacy explosions, shotgun scaling, synchronization, visuals, and audio.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
