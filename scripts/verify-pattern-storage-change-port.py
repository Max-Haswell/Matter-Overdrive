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
        slot = (JAVA / "data/inventory/PatternStorageSlot.java").read_text(encoding="utf-8")
        container_slot = (JAVA / "container/slot/SlotInventory.java").read_text(encoding="utf-8")
        storage = (JAVA / "tile/TileEntityMachinePatternStorage.java").read_text(encoding="utf-8")
        monitor = (JAVA / "container/ContainerPatternMonitor.java").read_text(encoding="utf-8")
        database_api_path = JAVA / "api/matter/IMatterDatabase.java"
        database_api = database_api_path.read_text(encoding="utf-8") if database_api_path.exists() else ""

        require(
            slot,
            (
                "public class PatternStorageSlot extends Slot",
                "public PatternStorageSlot(boolean isMainSlot)",
                "public PatternStorageSlot(boolean isMainSlot, TileEntityMachinePatternStorage database, int storageId)",
                "item.getItem() instanceof IMatterPatternStorage",
                'getIcon("pattern_storage")',
                'return "gui.tooltip.slot.pattern_storage";',
                "public void onSlotChanged()",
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
                "if (slot instanceof PatternStorageSlot)",
                "((PatternStorageSlot) slot).onSlotChanged();",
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

        for label, source in (("PatternStorageSlot", slot), ("SlotInventory", container_slot), ("Pattern Storage tile", storage)):
            if "net.minecraft.util.math." in source or "net.minecraft.util.EnumFacing" in source:
                raise ValueError(f"{label} overlay accidentally uses post-1.7 Minecraft APIs")
            if "MatterDatabaseEvent" in source:
                raise ValueError(f"{label} must not depend on the CE event-bus API")

    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: Pattern Storage drive changes use legacy slot/tile APIs; the public database interface stays "
        "binary-compatible and open Pattern Monitors retain their snapshot sync."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
