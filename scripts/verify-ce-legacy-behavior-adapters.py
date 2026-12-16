#!/usr/bin/env python3
"""Guard selective CE behavior/API adapters that retain the 1.7.10 contracts."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative_path: str) -> str:
    return (ROOT / relative_path).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def verify_brace_balance(source: str, label: str) -> None:
    depth = 0
    state = "code"
    escaped = False
    index = 0
    while index < len(source):
        char = source[index]
        following = source[index + 1] if index + 1 < len(source) else ""
        if state == "line-comment":
            if char == "\n":
                state = "code"
        elif state == "block-comment":
            if char == "*" and following == "/":
                state = "code"
                index += 1
        elif state in ("string", "char"):
            terminator = '"' if state == "string" else "'"
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == terminator:
                state = "code"
        elif char == "/" and following == "/":
            state = "line-comment"
            index += 1
        elif char == "/" and following == "*":
            state = "block-comment"
            index += 1
        elif char == '"':
            state = "string"
        elif char == "'":
            state = "char"
        elif char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth < 0:
                raise ValueError(f"{label} has an unmatched closing brace")
        index += 1
    if depth != 0 or state in ("block-comment", "string", "char"):
        raise ValueError(f"{label} has unbalanced braces or an unterminated Java token")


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
        recycler_block = read("src/main/java/matteroverdrive/blocks/BlockMatterRecyclerCE.java")
        require(
            recycler_block,
            (
                "class BlockMatterRecyclerCE extends BlockMatterRecycler",
                "super(material, name);",
                "return new TileEntityMachineMatterRecyclerCE();",
            ),
            "legacy Recycler block adapter",
        )
        recycler_factory = method_body(recycler_block, "public TileEntity createNewTileEntity(")
        require(recycler_factory, ("return new TileEntityMachineMatterRecyclerCE();",), "Recycler tile factory")

        recycler_tile = read("src/main/java/matteroverdrive/tile/TileEntityMachineMatterRecyclerCE.java")
        require(
            recycler_tile,
            (
                "class TileEntityMachineMatterRecyclerCE extends TileEntityMachineMatterRecycler",
                "public boolean isRecycling()",
                "public boolean isAffectedByUpgrade(UpgradeTypes type)",
                "type == UpgradeTypes.Muffler || super.isAffectedByUpgrade(type)",
            ),
            "legacy Recycler tile adapter",
        )
        recycling = method_body(recycler_tile, "public boolean isRecycling()")
        require(
            recycling,
            (
                "getRedstoneActive()",
                "energyStorage.getEnergyStored() > 0",
                "super.isRecycling()",
            ),
            "CE Recycler redstone/energy gates",
        )
        if not (
            recycling.find("getRedstoneActive()")
            < recycling.find("energyStorage.getEnergyStored() > 0")
            < recycling.find("super.isRecycling()")
        ):
            raise ValueError("Recycler conditions must short-circuit on redstone and stored RF before legacy processing checks.")
        if any(token in recycler_tile for token in ("EnumFacing", "CapabilityEnergy", "net.minecraftforge.energy")):
            raise ValueError("Recycler adapter must keep the legacy int-side/CoFH RF API.")

        charging_block = read("src/main/java/matteroverdrive/blocks/BlockChargingStationCE.java")
        require(
            charging_block,
            (
                "class BlockChargingStationCE extends BlockChargingStation",
                "super(material, name);",
                "return new TileEntityMachineChargingStationCE();",
            ),
            "legacy Charging Station block adapter",
        )
        charging_factory = method_body(charging_block, "public TileEntity createNewTileEntity(")
        require(charging_factory, ("return new TileEntityMachineChargingStationCE();",), "Charging Station tile factory")

        charging_tile = read("src/main/java/matteroverdrive/tile/TileEntityMachineChargingStationCE.java")
        require(
            charging_tile,
            (
                "class TileEntityMachineChargingStationCE extends TileEntityMachineChargingStation",
                "public int getRange()",
                "return getRage();",
            ),
            "legacy Charging Station range-name adapter",
        )
        if "public int getRage(" in charging_tile:
            raise ValueError("The adapter must inherit, not replace, the legacy getRage() binary entry point.")
        if any(token in charging_tile for token in ("EnumFacing", "CapabilityEnergy", "net.minecraftforge.energy")):
            raise ValueError("Charging Station adapter must keep the legacy int-side/CoFH RF and multiblock API.")

        blocks = read("src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java")
        require(
            blocks,
            (
                "public static BlockMatterRecycler recycler;",
                "public static BlockChargingStation chargingStation;",
                'recycler = new BlockMatterRecyclerCE(Material.iron, "matter_recycler");',
                'chargingStation = new BlockChargingStationCE(Material.iron, "charging_station");',
                "recycler.register();",
                "chargingStation.register();",
            ),
            "legacy block registry IDs and adapter factories",
        )

        gui = read("src/main/java/matteroverdrive/handler/GuiHandler.java")
        gui_registration = method_body(gui, "public void register(Side side)")
        require(
            gui_registration,
            (
                "registerGui(TileEntityMachineMatterRecycler.class, GuiRecycler.class);",
                "registerGui(TileEntityMachineMatterRecyclerCE.class, GuiRecycler.class);",
                "registerGui(TileEntityMachineChargingStation.class, GuiChargingStation.class);",
                "registerGui(TileEntityMachineChargingStationCE.class, GuiChargingStation.class);",
            ),
            "exact-class client GUI registrations for the CE tile subclasses",
        )

        quests = read("src/main/java/matteroverdrive/handler/quest/QuestsCE.java")
        require(
            quests,
            (
                "class QuestsCE extends Quests",
                "Set<IQuest> registeredQuestInstances = new HashSet<IQuest>()",
                "public void registerQuest(String name, Quest quest)",
                "registeredQuestInstances.contains(quest)",
                'throw new RuntimeException(name + " Quest is already registered");',
                "super.registerQuest(name, quest);",
                "public void registerQuestAt(Integer id, String name, IQuest quest)",
                'throw new RuntimeException(name + " Quest is already registered");',
                "super.registerQuestAt(id, name, quest);",
            ),
            "CE duplicate-quest-instance guard on the legacy registry",
        )
        duplicate_registration = method_body(quests, "public void registerQuest(String name, Quest quest)")
        if not (
            duplicate_registration.find("registeredQuestInstances.contains(quest)")
            < duplicate_registration.find("super.registerQuest(name, quest);")
            < duplicate_registration.find("registeredQuestInstances.add(quest);")
        ):
            raise ValueError("Quest registry duplicate detection must run before adding the quest to the legacy registry.")
        quest_at = method_body(quests, "public void registerQuestAt(Integer id, String name, IQuest quest)")
        if not (
            quest_at.find("registeredQuestInstances.contains(quest)")
            < quest_at.find("super.registerQuestAt(id, name, quest);")
            < quest_at.find("registeredQuestInstances.add(quest);")
        ):
            raise ValueError("Fixed-ID quest registration must reject duplicates before updating the legacy registry and track successful instances.")

        mod = read("src/main/java/matteroverdrive/MatterOverdrive.java")
        require(
            mod,
            (
                "public static Quests quests;",
                "import matteroverdrive.handler.quest.QuestsCE;",
                "quests = new QuestsCE();",
            ),
            "binary-compatible CE quest registry installation",
        )

        minimap = read("src/main/java/matteroverdrive/data/MinimapEntityInfo.java")
        require(
            minimap,
            (
                "boolean isAttacking;",
                "int entityID;",
                "public MinimapEntityInfo()",
                "public MinimapEntityInfo(EntityLivingBase entityLivingBase, EntityPlayer player)",
                "public static boolean hasInfo(EntityLivingBase entityLivingBase, EntityPlayer player)",
                "buf.writeBoolean(isAttacking);",
                "buf.writeInt(entityID);",
                "isAttacking = buf.readBoolean();",
                "entityID = buf.readInt();",
                "player != null",
                "player.equals(((EntityLiving) entityLivingBase).getAttackTarget())",
            ),
            "legacy minimap viewer guard and wire-compatible marker",
        )
        minimap_constructor = method_body(
            minimap,
            "public MinimapEntityInfo(EntityLivingBase entityLivingBase, EntityPlayer player)",
        )
        minimap_has_info = method_body(
            minimap,
            "public static boolean hasInfo(EntityLivingBase entityLivingBase, EntityPlayer player)",
        )
        for body in (minimap_constructor, minimap_has_info):
            if not (body.find("player != null") < body.find("player.equals(")):
                raise ValueError("Minimap target comparisons must safely reject a missing player before dereferencing it.")
        if re.search(r"^\s*private\s+(boolean isAttacking|int entityID)\s*;", minimap, re.MULTILINE):
            raise ValueError("Minimap marker field visibility must remain binary/source compatible with the legacy class.")
        if "EnumFacing" in minimap or "PacketBuffer" in minimap:
            raise ValueError("Minimap marker must retain the existing 1.7.10 ByteBuf wire implementation.")

        for label, source in (
            ("Recycler block adapter", recycler_block),
            ("Recycler tile adapter", recycler_tile),
            ("Charging Station block adapter", charging_block),
            ("Charging Station tile adapter", charging_tile),
            ("Block registry", blocks),
            ("GUI handler", gui),
            ("Quest registry adapter", quests),
            ("Mod bootstrap", mod),
            ("Minimap marker", minimap),
        ):
            verify_brace_balance(source, label)

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print(
        "PASS: Recycler redstone/energy and Muffler adapters, Charging Station range alias, "
        "quest duplicate guard, and minimap null/wire compatibility retain legacy 1.7.10 APIs."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
