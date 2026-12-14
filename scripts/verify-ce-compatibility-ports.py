#!/usr/bin/env python3
"""Guard CE-compatible guide, transporter, matter-tooltip, and multiblock ports."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(relative_path: str) -> str:
    return (ROOT / relative_path).read_text(encoding="utf-8")


def require(source: str, *tokens: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"missing required source tokens: {missing}")


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise AssertionError(f"could not find method {signature!r}")
    opening = source.find("{", start)
    if opening < 0:
        raise AssertionError(f"could not find method body for {signature!r}")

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

    raise AssertionError(f"unclosed method body for {signature!r}")


def main() -> int:
    guide = read("src/main/java/matteroverdrive/guide/MOGuideEntry.java")
    require(
        guide,
        "public MOGuideEntry(String name, ItemStack... stackIcons)",
        "public MOGuideEntry(int id, String name, ItemStack... stackIcons)",
        "public ItemStack[] getStackIcons()",
        "CreativeTabs.tabAllSearch",
    )
    item_icons = method_body(guide, "public MOGuideEntry setStackIcons(Item item)")
    require(item_icons, "item.getSubItems(item, CreativeTabs.tabAllSearch, stacks);", "new ItemStack(item)")
    block_icons = method_body(guide, "public MOGuideEntry setStackIcons(Block block)")
    require(
        block_icons,
        "block.getSubBlocks(Item.getItemFromBlock(block), CreativeTabs.tabAllSearch, stacks);",
        "new ItemStack(block)",
    )

    guide_block = read("src/main/java/matteroverdrive/guide/MOGuideEntryBlock.java")
    require(
        guide_block,
        "public MOGuideEntryBlock(Block block)",
        "public MOGuideEntryBlock(Block blockIcon, String name)",
    )
    display_name = method_body(guide_block, "public String getDisplayName()")
    require(display_name, "icons != null", "icons.length > 0", "icons[0] != null", 'return "Unknown Block";')

    matter_bar = read("src/main/java/matteroverdrive/gui/element/ElementMatterStored.java")
    require(
        matter_bar,
        "public ElementMatterStored(MOGuiBase gui, int posX, int posY, IMatterStorage storage)",
        "public ElementMatterStored setAlwaysShow(boolean show)",
        "public void setDrain(int amount)",
        "public void setDrainPerTick(double amount)",
        'Reference.PATH_ELEMENTS + "Matter.png"',
    )
    tooltip = method_body(matter_bar, "public void addTooltip(List<String> list, int mouseX, int mouseY)")
    require(
        tooltip,
        "MatterHelper.formatMatter(drain)",
        "drainPerTick > 0",
        "drainPerTick < 0",
        'MatterHelper.MATTER_UNIT + "/t"',
    )
    accelerator_gui = read("src/main/java/matteroverdrive/gui/GuiSpacetimeAccelerator.java")
    require(accelerator_gui, "matterStored.setDrainPerTick(-machine.getMatterUsage());")

    transporter_list = read("src/main/java/matteroverdrive/gui/element/ElementTransportList.java")
    require(
        transporter_list,
        "public ElementTransportList(MOGuiBase containerScreen, IListHandler listHandler, int x, int y, int width, int height, TileEntityMachineTransporter transporter)",
        "public int getElementCount()",
        "return transporter.getPositions().size();",
    )
    element_background = method_body(
        transporter_list,
        "public void DrawElement(int i, int x, int y, int selectedLineColor, int selectedTextColor, boolean selected, boolean BG)",
    )
    require(
        element_background,
        "if (selected)",
        "MOElementButton.HOVER_TEXTURE_DARK.render",
        "MOElementButton.NORMAL_TEXTURE.render",
        "transporter.isLocationValid(position) ? selectedTextColor : Reference.COLOR_HOLO_RED.getColor()",
    )
    element_tooltip = method_body(transporter_list, "public void drawElementTooltip(int index, int mouseX, int mouseY)")
    require(
        element_tooltip,
        "if (!transporter.isLocationValid(position))",
        'tooltip.add("Invalid destination.")',
        'String.format("[%s, %s, %s]", position.x, position.y, position.z)',
        "gui.setTooltip(tooltip);",
    )

    multiblock_api = read("src/main/java/matteroverdrive/multiblock/IMultiBlockTile.java")
    require(
        multiblock_api,
        "boolean isMultiblockInvalid();",
        "default boolean isTileInvalid()",
        "return isMultiblockInvalid();",
    )
    structure = read("src/main/java/matteroverdrive/multiblock/MultiBlockTileStructureMachine.java")
    require(
        structure,
        "private final HashSet<IMultiBlockTile> tiles",
        "public MultiBlockTileStructureMachine(MOTileEntityMachine machine)",
        "public boolean addMultiBlockTile(IMultiBlockTile tile)",
        "public void removeMultiBlockTile(IMultiBlockTile tile)",
        "public boolean containsMultiBlockTile(IMultiBlockTile tile)",
        "public Collection<IMultiBlockTile> getTiles()",
        "public MOTileEntityMachine getMachine()",
        "public boolean isInvalid()",
    )
    update = method_body(structure, "public void update()")
    require(update, "if (tile == null)", "iterator.remove();", "if (tile.isTileInvalid())")

    print(
        "CE guide icon/fallback, transporter tooltip, Spacetime matter-rate tooltip, "
        "and binary-compatible multiblock invalidation checks passed."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
