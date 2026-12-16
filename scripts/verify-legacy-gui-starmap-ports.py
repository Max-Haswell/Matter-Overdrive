#!/usr/bin/env python3
"""Validate small CE GUI/API ports adapted for Minecraft 1.7.10."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def strip_comments(source: str) -> str:
    return re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", source)


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"could not find method {signature!r}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"could not find method body for {signature!r}")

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
                return source[opening + 1:index]

    raise ValueError(f"unclosed method body for {signature!r}")


def main() -> int:
    try:
        task_list = (JAVA / "gui/element/ElementTaskList.java").read_text(encoding="utf-8")
        task_code = strip_comments(task_list)
        click = method_body(task_code, "protected void onElementClicked(")
        require(
            click,
            ('buttonHandler.handleElementButtonClick(this, "DropTask", index);',),
            "task-list remove callback",
        )
        if "System.out" in task_code:
            raise ValueError("task-list click handling must not print debug output to the console")
        if "buttonHandler.handleElementButtonClick(null" in task_code:
            raise ValueError("task-list callbacks must pass their source element, not null")

        text_list = (JAVA / "gui/element/ElementTextList.java").read_text(encoding="utf-8")
        text_code = strip_comments(text_list)
        renderer = method_body(text_code, "public FontRenderer getFontRenderer()")
        require(renderer, "return gui.getFontRenderer();", "text-list GUI font renderer")
        if "Minecraft.getMinecraft().fontRenderer" in text_code:
            raise ValueError("text list must use the owning GUI's font renderer")

        quest_list = (JAVA / "gui/element/list/ListElementQuest.java").read_text(encoding="utf-8")
        quest_draw = method_body(strip_comments(quest_list), "public void draw(")
        require(
            quest_draw,
            ("FontRenderer fontRenderer = listBox.getFontRenderer();", "fontRenderer.getStringWidth(getName())"),
            "quest-list custom font renderer",
        )
        if "Minecraft.getMinecraft().fontRenderer" in quest_draw:
            raise ValueError("quest-list rendering and text measurement must use the list-box renderer")

        space_body = (JAVA / "starmap/data/SpaceBody.java").read_text(encoding="utf-8")
        planet_body = (JAVA / "starmap/data/Planet.java").read_text(encoding="utf-8")
        build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        space_code = strip_comments(space_body)
        planet_code = strip_comments(planet_body)
        require(
            space_code,
            (
                "public abstract class SpaceBody",
                "public String getName()",
                "public void setName(String name)",
                "public String getSpaceBodyName()",
                "return getName();",
                "public void setSpaceBodyName(String name)",
                "setName(name);",
            ),
            "additive CE SpaceBody naming API",
        )
        for signature, tokens in (
            ("public void writeToNBT(NBTTagCompound tagCompound)", ('setInteger("ID", id);', 'setString("Name", name);')),
            ("public void readFromNBT(NBTTagCompound tagCompound, GalaxyGenerator generator)", ('getInteger("ID")', 'getString("Name")')),
            ("public void writeToBuffer(ByteBuf buf)", ("buf.writeInt(id);", "ByteBufUtils.writeUTF8String(buf, name);")),
            ("public void readFromBuffer(ByteBuf buf)", ("buf.readInt();", "ByteBufUtils.readUTF8String(buf)")),
        ):
            require(method_body(space_code, signature), tokens, f"SpaceBody legacy serialization ({signature})")
        if "net.minecraft.util.text" in space_code or "net.minecraftforge.fml.common.network.ByteBufUtils" in space_code:
            raise ValueError("SpaceBody overlay must retain the Forge/Minecraft 1.7.10 APIs")

        require(
            method_body(planet_code, "private boolean isValidInventorySlot(int slot)"),
            ("return slot >= 0 && slot < SLOT_COUNT;",),
            "Planet legacy inventory slot bounds",
        )
        require(
            method_body(planet_code, "private boolean isValidFleetIndex(int index)"),
            ("return index >= 0 && index < fleet.size();",),
            "Planet fleet index bounds",
        )
        for signature, tokens in (
            ("public ItemStack getStackInSlot(int slot)", ("isValidInventorySlot(slot)", "return inventory[slot];")),
            ("public ItemStack decrStackSize(int slot, int size)", ("!isValidInventorySlot(slot) || size <= 0", "return null;")),
            ("public ItemStack getStackInSlotOnClosing(int slot)", ("!isValidInventorySlot(slot)", "return null;")),
            ("public void setInventorySlotContents(int slot, ItemStack stack)", ("isValidInventorySlot(slot)", "inventory[slot] = stack;")),
            (
                "public boolean isItemValidForSlot(int slot, ItemStack stack)",
                ("!isValidInventorySlot(slot) || stack == null", "stack.getItem() instanceof IBuilding", "stack.getItem() instanceof IShip"),
            ),
            ("public ItemStack getShip(int at)", ("isValidFleetIndex(at) ? fleet.get(at) : null",)),
            ("public ItemStack removeShip(int at)", ("isValidFleetIndex(at)", "fleet.remove(at)", "return null;")),
        ):
            require(method_body(planet_code, signature), tokens, f"Planet IInventory/index bounds ({signature})")

        if (
            "matteroverdrive/starmap/data/Planet.class" not in build
            or "planetClassText.contains('isValidInventorySlot')" not in build
            or "planetClassText.contains('isValidFleetIndex')" not in build
        ):
            raise ValueError("Client/server JAR guards must include Planet's bounded inventory/fleet index adapters")

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print(
        "PASS: task-list callbacks, GUI-owned text rendering, SpaceBody names, and Planet inventory/fleet indices "
        "retain legacy-compatible 1.7.10 bounds."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
