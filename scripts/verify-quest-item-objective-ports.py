#!/usr/bin/env python3
"""Guard CE craft/collect objective ports and their legacy save/API compatibility."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive/data/quest/logic"


def read(name: str) -> str:
    return (JAVA / name).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        random_item = read("QuestLogicRandomItem.java")
        require(
            random_item,
            (
                "public abstract class QuestLogicRandomItem extends AbstractQuestLogic",
                "public void loadFromJson(JsonObject object)",
                'object.getAsJsonArray("items")',
                'booleanValue(object, "random", false)',
                'booleanValue(object, "any", false)',
                "item.canItemExist()",
                "item.matches(itemStack)",
                "getSelectedItem(questStack)",
                "itemType < 0 ? itemType + 256 : itemType",
                "public QuestLogicRandomItem setAnyItem(boolean anyItem)",
            ),
            "Legacy item-objective base with CE target selection and matching",
        )

        craft = read("QuestLogicCraft.java")
        require(
            craft,
            (
                "public class QuestLogicCraft extends QuestLogicRandomItem",
                "public QuestLogicCraft()",
                "public QuestLogicCraft(ItemStack itemStack)",
                "public QuestLogicCraft(ItemStack itemStack, int minCraftCount, int maxCraftCount)",
                "public QuestLogicCraft(ItemStack itemStack, int minCraftCount, int maxCraftCount, int xpPerCraft)",
                "public QuestLogicCraft(ItemStack[] itemStacks, int minCraftCount, int maxCraftCount, int xpPerCraft)",
                "public QuestLogicCraft(QuestItem questItem, int minCraftCount, int maxCraftCount, int xpPerCraft)",
                "public QuestLogicCraft(QuestItem[] questItems, int minCraftCount, int maxCraftCount, int xpPerCraft)",
                'getTag(questStack).getInteger("MaxCraftCount")',
                'getTag(questStack).setInteger("CraftCount", count)',
                "matches(questStack, crafted)",
                'includeTargetStackAmount = false',
                'intValue(object, "craft_count_min", 0)',
                'intValue(object, "craft_count_max", 0)',
                'intValue(object, "xp", 0)',
            ),
            "Legacy-compatible CE craft objective",
        )
        if "isItemEqual(" in craft or "areItemStacksEqual(" in craft:
            raise ValueError("Craft objective bypasses the shared CE metadata/NBT matcher.")

        collect = read("QuestLogicCollectItem.java")
        require(
            collect,
            (
                "public class QuestLogicCollectItem extends QuestLogicRandomItem",
                "public QuestLogicCollectItem()",
                "public QuestLogicCollectItem(QuestItem questItem, int minItemCount, int maxItemCount, int xpPerItem)",
                "public QuestLogicCollectItem(ItemStack itemStack, int minItemCount, int maxItemCount, int xpPerItem)",
                "public QuestLogicCollectItem(Item item, int minItemCount, int maxItemCount, int xpPerItem)",
                "public QuestLogicCollectItem(ItemStack[] itemStacks, int minItemCount, int maxItemCount, int xpPerItem)",
                "public QuestLogicCollectItem(Item[] targetItems, int minItemCount, int maxItemCount, int xpPerItem)",
                "public QuestLogicCollectItem(QuestItem[] questItems, int minItemCount, int maxItemCount, int xpPerItem)",
                'getTag(questStack).getInteger("MaxItemCount")',
                'getTag(questStack).getInteger("ItemCount")',
                'booleanValue(object, "destroy_pickup", false)',
                'intValue(object, "dimension", 0)',
                "matches(questStack, stack)",
                "matches(questStack, pickedUp)",
                "setItemCount(questStack, currentItemCount + 1)",
                "entityPlayer.worldObj.provider.dimensionId != dimensionID",
                "entityPlayer.inventory.decrStackSize(i, taken)",
                'includeTargetStackAmount = false',
            ),
            "Legacy-compatible CE collect-item objective",
        )
        if "areItemStacksEqual(" in collect or "isItemEqual(" in collect:
            raise ValueError("Collect objective bypasses the shared CE metadata/NBT matcher.")

        release_guard = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_guard,
            (
                "requiredQuestItemObjectiveClassPaths",
                "matteroverdrive/data/quest/logic/QuestLogicCraft.class",
                "matteroverdrive/data/quest/logic/QuestLogicCollectItem.class",
                "Craft objective is missing the CE-compatible craft counter or target matcher.",
                "Collect-item objective is missing the CE pickup/matcher state.",
            ),
            "Client/server JAR objective release guard",
        )

        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        require(
            workflow,
            (
                "Validate CE craft and collect quest objectives",
                "scripts/verify-quest-item-objective-ports.py",
            ),
            "Full release-workflow objective validation",
        )
    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("CE craft/collect objective and legacy compatibility checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
