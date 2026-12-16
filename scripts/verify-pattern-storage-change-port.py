#!/usr/bin/env python3
"""Guard the Pattern Storage slot-change adapter without importing CE's 1.12 API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    missing = [snippet for snippet in snippets if snippet not in source]
    if missing:
        raise ValueError(f"{label} is missing {missing!r}")


def main() -> int:
    try:
        logical_slot = (JAVA / "data/inventory/Slot.java").read_text(encoding="utf-8")
        slot = (JAVA / "data/inventory/PatternStorageSlot.java").read_text(encoding="utf-8")
        container_slot = (JAVA / "container/slot/SlotInventory.java").read_text(encoding="utf-8")
        storage = (JAVA / "tile/TileEntityMachinePatternStorage.java").read_text(encoding="utf-8")
        monitor = (JAVA / "container/ContainerPatternMonitor.java").read_text(encoding="utf-8")
        database_api_path = JAVA / "api/matter/IMatterDatabase.java"
        database_api = database_api_path.read_text(encoding="utf-8") if database_api_path.exists() else ""

        require(
            logical_slot,
            (
                "public class Slot",
                "public Slot(boolean isMainSlot)",
                "public boolean isValidForSlot(ItemStack item)",
                "public HoloIcon getHoloIcon()",
                "public ItemStack getItem()",
                "public void setItem(ItemStack item)",
                "public int getId()",
                "public void setId(int id)",
                "public boolean drops()",
                "public void setDrops(boolean drops)",
                "public boolean keepOnDismantle()",
                "public boolean isMainSlot()",
                "public void setMainSlot(boolean mainSlot)",
                "public void setKeepOnDismante(boolean keepOnDismante)",
                "public int getMaxStackSize()",
                "public String getUnlocalizedTooltip()",
                "public Slot setSendToClient(boolean sendToClient)",
                "public boolean sendsToClient()",
                "\n    public void onSlotChanged() {\n    }\n",
            ),
            "Additive legacy logical-slot change callback",
        )
        require(
            slot,
            (
                "public class PatternStorageSlot extends Slot",
                "public PatternStorageSlot(boolean isMainSlot)",
                "public PatternStorageSlot(boolean isMainSlot, TileEntityMachinePatternStorage database, int storageId)",
                "item.getItem() instanceof IMatterPatternStorage",
                'getIcon("pattern_storage")',
                'return "gui.tooltip.slot.pattern_storage";',
                "@Override\n    public void onSlotChanged()",
                "database.onPatternStorageChange(storageId)",
            ),
            "PatternStorageSlot overlay",
        )
        require(
            container_slot,
            (
                "public class SlotInventory extends MOSlot",
                "public SlotInventory(IInventory inventory, Slot slot, int x, int y)",
                "public boolean isItemValid(ItemStack itemStack)",
                "public int getSlotStackLimit()",
                "public Slot getSlot()",
                "public String getUnlocalizedTooltip()",
                "public HoloIcon getHoloIcon()",
                "public void onSlotChanged()",
                "super.onSlotChanged();",
                "slot.onSlotChanged();",
            ),
            "SlotInventory callback bridge",
        )
        require(
            storage,
            (
                "new PatternStorageSlot(false, this, i)",
                "public void onPatternStorageChange(int storageId)",
                "storageId < 0 || storageId >= pattern_storage_slots.length",
                "worldObj != null && !worldObj.isRemote",
                "storageStack.getItem() instanceof IMatterPatternStorage",
                "forceSync();",
            ),
            "Pattern Storage legacy tile callback",
        )
        require(
            monitor,
            (
                "private static final int PATTERN_SYNC_INTERVAL = 10",
                "List<String> currentSignature = getPatternSignature();",
                "List<ItemPattern> patterns = ((IMatterDatabase) tile).getPatterns();",
                "if (patterns == null)",
                "if (pattern == null)",
                'pattern.getItemID() + ":" + pattern.getDamage() + ":"',
                'pattern.getProgress() + ":" + pattern.getCount()',
                "if (currentSignature.equals(lastPatternSignature))",
                "sendPatternSnapshot((EntityPlayerMP) crafter)",
            ),
            "legacy Pattern Monitor snapshot fallback",
        )
        if "pattern.getCount() & 0xff" in monitor or "pattern.getProgress() & 0xff" in monitor:
            raise ValueError("Pattern monitor signatures must not truncate count/progress and miss snapshots.")
        if "onPatternStorageChange" in database_api:
            raise ValueError("do not add a method to IMatterDatabase: existing base-JAR implementers would be binary-incompatible")
        if "PatternStorageSlot" in container_slot:
            raise ValueError("SlotInventory must dispatch the callback through the legacy Slot API, not a concrete subtype cast.")
        if container_slot.index("super.onSlotChanged();") > container_slot.index("slot.onSlotChanged();"):
            raise ValueError("SlotInventory must retain the underlying inventory notification before calling the logical slot hook.")
        if container_slot.count("slot.onSlotChanged();") != 1:
            raise ValueError("SlotInventory must call each logical slot's callback exactly once.")

        release_build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_build,
            (
                "'matteroverdrive/data/inventory/Slot.class'",
                "'matteroverdrive/data/inventory/PatternStorageSlot.class'",
                "'matteroverdrive/container/slot/SlotInventory.class'",
                "requiredLegacySmallCePortClassPaths.each",
                "def requiredLegacySlotBinaryTokens = [",
                "'(Z)Lmatteroverdrive/data/inventory/Slot;'",
                "'(Lnet/minecraft/item/ItemStack;)Z'",
                "'(Z)V'",
                "requiredLegacySlotBinaryTokens.each",
                "patternStorageSlotClassText.contains('onSlotChanged')",
                "patternStorageSlotClassText.contains('<init>')",
                "patternStorageSlotClassText.contains('(Z)V')",
                "slotInventoryClassText.contains('onSlotChanged')",
                "(Lnet/minecraft/inventory/IInventory;Lmatteroverdrive/data/inventory/Slot;II)V",
            ),
            "Client/server JAR guards for the generic slot callback",
        )
        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        if workflow.count("scripts/verify-pattern-storage-change-port.py") != 1:
            raise ValueError("The Pattern Storage slot callback verifier must run exactly once in the full release workflow.")

        for label, source in (("Legacy logical Slot", logical_slot), ("PatternStorageSlot", slot), ("SlotInventory", container_slot), ("Pattern Storage tile", storage)):
            if "net.minecraft.util.math." in source or "net.minecraft.util.EnumFacing" in source:
                raise ValueError(f"{label} overlay accidentally uses post-1.7 Minecraft APIs")
            if "MatterDatabaseEvent" in source:
                raise ValueError(f"{label} must not depend on the CE event-bus API")

    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: CE logical-slot callbacks use the legacy Slot API; Pattern Storage changes sync safely without "
        "changing the database interface or open Pattern Monitor snapshot contract."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
