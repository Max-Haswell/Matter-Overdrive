#!/usr/bin/env python3
"""Guard CE quest-reward visibility and legacy-safe reward delivery behavior."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative: str) -> str:
    return (JAVA / relative).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"Could not find method {signature!r}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"Could not find method body for {signature!r}")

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

    raise ValueError(f"Unclosed method body for {signature!r}")


def main() -> int:
    try:
        reward_api = read("api/quest/IQuestReward.java")
        require(
            reward_api,
            (
                "void giveReward(QuestStack questStack, EntityPlayer entityPlayer);",
                "default boolean isVisible(QuestStack questStack)",
                "return true;",
            ),
            "Binary-compatible quest-reward visibility API",
        )

        item_reward = read("data/quest/rewards/ItemStackReward.java")
        require(
            item_reward,
            (
                "public ItemStackReward(Item item, int amount, int damage)",
                "public ItemStackReward(Item item, int amount)",
                "public ItemStackReward(Item item)",
                "public ItemStackReward(Block block, int amount, int damage)",
                "public ItemStackReward(Block block, int amount)",
                "public ItemStackReward(Block block)",
                "public ItemStackReward(ItemStack itemStack)",
                "private boolean visible = true;",
                "public ItemStackReward setVisible(boolean visible)",
                "public boolean isVisible(QuestStack questStack)",
            ),
            "Legacy ItemStackReward constructors and visibility defaults",
        )
        delivery = method_body(item_reward, "public void giveReward(QuestStack questStack, EntityPlayer entityPlayer)")
        require(
            delivery,
            (
                "ItemStack reward = itemStack.copy();",
                "addItemStackToInventory(reward)",
                "spawnEntityInWorld(new EntityItem(entityPlayer.worldObj, entityPlayer.posX",
                "entityPlayer.posZ, reward)",
            ),
            "Non-destructive reusable ItemStackReward delivery",
        )

        quest_reward = read("data/quest/rewards/QuestStackReward.java")
        require(
            quest_reward,
            (
                "public QuestStackReward(QuestStack questStack)",
                "public QuestStackReward setCopyNBT(String... copyNBT)",
                "private boolean visible = true;",
                "public QuestStackReward setVisible(boolean visible)",
                "public boolean isVisible(QuestStack questStack)",
                "MOExtendedProperties.get(entityPlayer)",
                "completedQuest.getTagCompound().getTag(key)",
                'if ("Pos".equals(key) || "pos".equals(key))',
                "copyPositionTags(completedQuest.getTagCompound(), questStack.getTagCompound())",
                'new String[]{"Pos", "pos"}',
                "target.setTag(key, position.copy())",
                "extendedProperties.addQuest(questStack);",
            ),
            "Legacy-compatible quest-chain reward and visibility",
        )

        active_page = read("gui/pages/PageActiveQuests.java")
        require(
            active_page,
            (
                "public class PageActiveQuests extends ElementBaseGroup implements IListHandler",
                "MOExtendedProperties extendedProperties)",
                "reward.isVisible(selectedQuest) && reward instanceof ItemStackReward",
                "visibleItemRewardCount * 20",
                "visibleItemRewardCount > 0 ? 20 : 0",
            ),
            "Active quest reward preview filtering",
        )
        preview = read("gui/GuiQuestPreview.java")
        require(
            preview,
            (
                "public class GuiQuestPreview extends MOGuiBase",
                "public GuiQuestPreview(QuestStack questStack)",
                "reward.isVisible(questStack) && reward instanceof ItemStackReward",
                "visibleItemRewardCount * 20",
                "visibleItemRewardCount > 0 ? 20 : 0",
            ),
            "Quest contract preview reward filtering",
        )

        quests = read("init/MatterOverdriveQuests.java")
        crash_landing = quests.split("crashLanding =", 1)[1].split("gmo =", 1)[0]
        require(
            crash_landing,
            (
                "new QuestStackReward(new QuestStack(weMustKnow))",
                '.setCopyNBT("Pos").setVisible(false)',
            ),
            "Hidden Crash Landing follow-up quest reward",
        )
        trade_route = quests.split("tradeRoute.addQuestRewards(", 1)[1].split("private static void initModdedQuests()", 1)[0]
        require(
            trade_route,
            (
                "TradeRouteAgreementCopyReward",
                ".setVisible(false)",
                'setCopyNBT("Pos", "PosDimension").setVisible(false)',
                "new EntityReward(EntityFailedPig.class",
            ),
            "Hidden Trade Route item/quest rewards without suppressing the entity reward",
        )
        if trade_route.count(".setVisible(false)") != 2:
            raise ValueError("Trade Route must hide exactly its agreement item and follow-up quest in previews.")

        completion = read("entity/player/MOExtendedProperties.java")
        completion_body = method_body(completion, "public void onQuestCompleted(QuestStack questStack, int index)")
        require(completion_body, ("for (IQuestReward reward : event.rewards)", "reward.giveReward(questStack, getPlayer());"),
                "Quest completion must still grant every reward")
        if "isVisible(" in completion_body:
            raise ValueError("Reward visibility must only affect previews, never quest reward delivery.")

    except (OSError, UnicodeError, IndexError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: quest reward visibility is default-visible, legacy-compatible, UI-only, and does not mutate reward prototypes.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
