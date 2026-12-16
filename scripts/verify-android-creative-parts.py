#!/usr/bin/env python3
"""Validate CE melee/ranged Rogue Android part examples on the legacy API."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PART_SOURCE = ROOT / "src/main/java/matteroverdrive/items/android/RogueAndroidParts.java"
ITEMS_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveItems.java"
RANGED_MOB_SOURCE = ROOT / "src/main/java/matteroverdrive/entity/monster/EntityRangedRogueAndroidMob.java"


def fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def method_body(source: str, signature: str) -> str | None:
    start = source.find(signature)
    if start < 0:
        return None
    opening = source.find("{", start + len(signature))
    if opening < 0:
        return None
    depth = 0
    for index in range(opening, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1:index]
    return None


def main() -> int:
    try:
        parts = PART_SOURCE.read_text(encoding="utf-8")
        items = ITEMS_SOURCE.read_text(encoding="utf-8")
        ranged_mob = RANGED_MOB_SOURCE.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    if 'String[] names = new String[]{"head", "arms", "legs", "chest"};' not in parts:
        return fail("Rogue Android part metadata 0..3 no longer maps to head/arms/legs/chest.")
    if "public class RogueAndroidParts extends BionicPart implements IBionicPart" not in parts:
        return fail("The legacy RogueAndroidParts class identity or interface changed.")

    creative_body = method_body(parts, "public void getSubItems(Item item, CreativeTabs creativeTabs, List list)")
    if creative_body is None:
        return fail("The legacy Item.getSubItems(Item, CreativeTabs, List) override is missing.")
    required_creative_tokens = (
        "for (byte type = 0; type < 2; type++)",
        "for (int metadata = 0; metadata < names.length; metadata++)",
        "new ItemStack(this, 1, metadata)",
        "tag.setByte(\"Type\", type)",
        "stack.setTagCompound(tag)",
        "list.add(stack)",
    )
    for token in required_creative_tokens:
        if token not in creative_body:
            return fail(f"Creative melee/ranged Android part listing is missing: {token}")

    compatibility_tokens = (
        'itemstack.getTagCompound().getByte("Type") == 1',
        "public int getType(ItemStack itemStack)",
        "return itemStack.getItemDamage();",
        'androidParts = new RogueAndroidParts("rogue_android_part");',
        "androidParts.register();",
        'part.getTagCompound().setByte("Type", (byte) 1);',
    )
    joined = parts + items + ranged_mob
    for token in compatibility_tokens:
        if token not in joined:
            return fail(f"Legacy part metadata/NBT or ranged-drop behavior changed: {token}")

    method_signatures = (
        "public RogueAndroidParts(String name)",
        "public void addDetails(ItemStack itemstack, EntityPlayer player, List infos)",
        "public String getUnlocalizedName(ItemStack stack)",
        "public void getSubItems(Item item, CreativeTabs creativeTabs, List list)",
        "public int getType(ItemStack itemStack)",
        "public boolean affectAndroid(AndroidPlayer player, ItemStack itemStack)",
        "public Multimap<String, AttributeModifier> getModifiers(AndroidPlayer player, ItemStack itemStack)",
        "public ResourceLocation getTexture(AndroidPlayer androidPlayer, ItemStack itemStack)",
        "public ModelBiped getModel(AndroidPlayer androidPlayer, ItemStack itemStack)",
    )
    for signature in method_signatures:
        if signature not in parts:
            return fail(f"A legacy public RogueAndroidParts method signature is missing: {signature}")

    name_body = method_body(parts, "public String getUnlocalizedName(ItemStack stack)")
    if name_body is None or any(
        token not in name_body
        for token in (
            "int metadata = MathHelper.clamp_int(stack.getItemDamage(), 0, names.length - 1);",
            'names[metadata]',
        )
    ):
        return fail("Android-part names must clamp metadata using the actual variant-array length.")

    icon_body = method_body(parts, "public IIcon getIconFromDamage(int damage)")
    if icon_body is None or any(
        token not in icon_body
        for token in (
            "int j = MathHelper.clamp_int(damage, 0, names.length - 1);",
            "IIcon icon = this.icons[j];",
            "return icon == null ? itemIcon : icon;",
        )
    ):
        return fail("Invalid part metadata must clamp to a valid icon and fall back before subtype icons register.")

    modifiers_body = method_body(
        parts, "public Multimap<String, AttributeModifier> getModifiers(AndroidPlayer player, ItemStack itemStack)"
    )
    safe_metadata_body = method_body(parts, "private int getSafePartMetadata(ItemStack itemStack)")
    if modifiers_body is None or "getSafePartMetadata(itemStack)" not in modifiers_body:
        return fail("Android-part health modifiers must use bounded part metadata.")
    if safe_metadata_body is None or "MathHelper.clamp_int(itemStack.getItemDamage(), 0, healtModifiersIDs.length - 1)" not in safe_metadata_body:
        return fail("Android-part metadata must clamp to the last valid health-modifier ID.")
    if "healtModifiersIDs[itemStack.getItemDamage()]" in parts:
        return fail("Untrusted Android-part metadata must not index health modifier IDs directly.")

    if re.search(r"setByte\(\s*\"(?:type|Variant|mode)\"", parts):
        return fail("A new NBT key replaced the existing legacy 'Type' field.")

    print("PASS: creative tabs expose melee/ranged legacy parts; metadata, Type NBT, public API, and bounded icon/modifier lookups remain compatible.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
