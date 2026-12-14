#!/usr/bin/env python3
"""Static checks for the legacy Analyzer adapters and optional integrations."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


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
    block_adapter = read("src/main/java/matteroverdrive/blocks/BlockMatterAnalyzerCE.java")
    require(
        block_adapter,
        "class BlockMatterAnalyzerCE extends BlockMatterAnalyzer",
        "super(material, name);",
        "return new TileEntityMachineMatterAnalyzerCE();",
    )
    factory = method_body(block_adapter, "public TileEntity createNewTileEntity(")
    require(factory, "return new TileEntityMachineMatterAnalyzerCE();")
    if "register(" in block_adapter or "setBlockName(" in block_adapter:
        raise AssertionError("Analyzer block adapter must inherit the original registry identity")

    blocks = read("src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java")
    block_init = method_body(blocks, "public static void init(")
    require(
        block_init,
        'matter_analyzer = new BlockMatterAnalyzerCE(Material.iron, "matter_analyzer");',
    )
    block_registration = method_body(blocks, "public static void register(")
    require(block_registration, "matter_analyzer.register();")

    tile_adapter = read(
        "src/main/java/matteroverdrive/machines/analyzer/TileEntityMachineMatterAnalyzerCE.java"
    )
    require(tile_adapter, "extends TileEntityMachineMatterAnalyzer")
    sided_slots = method_body(tile_adapter, "public int[] getAccessibleSlotsFromSide(int side)")
    require(sided_slots, "return new int[]{input_slot};")
    if "database_slot" in sided_slots:
        raise AssertionError("Analyzer automation must not expose the legacy database/scanner slot")
    if "canInsertItem(" in tile_adapter or "canExtractItem(" in tile_adapter:
        raise AssertionError("Analyzer adapter must preserve inherited legacy insertion/extraction rules")

    upgrade_filter = method_body(tile_adapter, "public boolean isAffectedByUpgrade(")
    require(upgrade_filter, "type == UpgradeTypes.Muffler || super.isAffectedByUpgrade(type)")
    sound_volume = method_body(tile_adapter, "public float soundVolume()")
    require(
        sound_volume,
        "getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0d",
        "return 0.0f;",
        "return super.soundVolume();",
    )

    gui = read("src/main/java/matteroverdrive/handler/GuiHandler.java")
    gui_registration = method_body(gui, "public void register(Side side)")
    require(
        gui_registration,
        "registerGui(TileEntityMachineMatterAnalyzer.class, GuiMatterAnalyzer.class);",
        "registerGui(TileEntityMachineMatterAnalyzerCE.class, GuiMatterAnalyzer.class);",
    )
    gui_register_method = method_body(gui, "public void registerGui(")
    require(gui_register_method, "tileEntityGuiList.put(tileEntity, gui);")
    gui_dispatch = method_body(gui, "public Object getClientGuiElement(")
    require(gui_dispatch, "tileEntityGuiList.containsKey(entity.getClass())")

    provider = read(
        "src/main/java/matteroverdrive/compat/modules/computercraft/MOPeripheralProvider.java"
    )
    require(
        provider,
        '@Optional.Interface(modid = "ComputerCraft", iface = "dan200.computercraft.api.peripheral.IPeripheralProvider")',
        '@Optional.Method(modid = "ComputerCraft")',
        "public IPeripheral getPeripheral(World world, int x, int y, int z, int side)",
        "world.getTileEntity(x, y, z)",
        "instanceof TileEntityMachineTransporter",
        "instanceof TileEntityMachineFusionReactorController",
    )
    if "EnumFacing" in provider or "BlockPos" in provider or 'modid = "computercraft"' in provider:
        raise AssertionError("ComputerCraft adapter must retain the 1.7.10 API and mod id")
    method_start = provider.index("public IPeripheral getPeripheral(")
    if "@Optional.Method(modid = \"ComputerCraft\")" not in provider[max(0, method_start - 100):method_start]:
        raise AssertionError("optional ComputerCraft method annotation must guard the API method")

    # Tritanium Sword and Hoe were already registered inline in the legacy
    # base; assert their IDs and recipes rather than adding duplicate items.
    items = read("src/main/java/matteroverdrive/init/MatterOverdriveItems.java")
    require(
        items,
        'new ItemSword(toolMaterialTritanium).setUnlocalizedName("tritanium_sword")',
        'new ItemHoe(toolMaterialTritanium).setUnlocalizedName("tritanium_hoe")',
        'GameRegistry.registerItem(tritaniumSword, "tritanium_sword")',
        'GameRegistry.registerItem(tritaniumHoe, "tritanium_hoe")',
    )
    recipes = read("src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java")
    require(
        recipes,
        "new ItemStack(MatterOverdriveItems.tritaniumSword)",
        "new ItemStack(MatterOverdriveItems.tritaniumHoe)",
    )

    print("Analyzer legacy adapters, optional ComputerCraft API guard, and Tritanium Sword/Hoe parity checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
