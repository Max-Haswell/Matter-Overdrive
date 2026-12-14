#!/usr/bin/env python3
"""Guard the compatible CE quest revisions and their legacy save behavior."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
LANG = ROOT / "src/main/resources/assets/mo/lang"


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        quests = read(JAVA / "init/MatterOverdriveQuests.java")
        require(
            quests,
            (
                "new QuestLogicSacrifice(8, 15, 10).setOnlyChildren(true).setAutoComplete(true)",
                "new QuestLogicMine(Blocks.melon_block, 12, 24, 10)",
                "new QuestLogicMine(Blocks.pumpkin, 12, 24, 10)",
                "new QuestLogicMine(Blocks.red_mushroom_block, 12, 24, 10)",
                "new LegacyCompatibleDepartmentAgricultureQuest(new IQuestLogic[]{",
                '"department_of_agriculture", 0).setAutoComplete(true).setSequential(true)',
                "new ItemStackReward(MatterOverdriveItems.tritaniumSword)",
                "new ItemStackReward(MatterOverdriveItems.tritaniumChestplate)",
                ".setDestroyDrops(true).setAutoComplete(true)",
                "new QuestLogicSingleEvent(MOEventGravitationalAnomalyConsume.class).setAutoComplete(true)",
                "new QuestLogicCraftPowerSource(new QuestItem[]{",
                "new QuestItem(new ItemStack(MatterOverdriveItems.battery)),",
                "new QuestItem(new ItemStack(MatterOverdriveBlocks.solar_panel))",
                "powerSourceLogic.setRandomItem(false);",
            ),
            "CE quest registry updates",
        )
        department = quests.split("departmentOfAgriculture =", 1)[1].split("weaponsOfWar =", 1)[0]
        if "QuestLogicCollectItem" in department:
            raise ValueError("Department of Agriculture still uses its pre-CE collect-item objective.")
        if department.count("new QuestLogicMine(") != 3:
            raise ValueError("Department of Agriculture must contain exactly three sequential mining steps.")

        department_compat = read(JAVA / "data/quest/LegacyCompatibleDepartmentAgricultureQuest.java")
        require(
            department_compat,
            (
                "extends GenericMultiQuest",
                "new QuestLogicCollectItem(new Item[]{Items.wheat, Items.carrot, Items.potato}, 31, 63, 3)",
                'data.hasKey("ItemType") && data.hasKey("MaxItemCount") && !data.hasKey("0")',
                'MOStringHelper.translateToLocal("quest." + title + ".legacy." + key)',
                "legacyLogic.isObjectiveCompleted(questStack, entityPlayer, 0)",
                "legacyLogic.onCompleted(questStack, entityPlayer)",
                "legacyQuest.getXpReward(questStack, entityPlayer)",
                "legacyQuest.addToRewards(questStack, entityPlayer, rewards)",
                "legacyQuest.setCompleted(questStack, entityPlayer)",
                "new ItemStackReward(Items.emerald, 4)",
                "new ItemStackReward(Items.diamond_hoe)",
            ),
            "Department of Agriculture legacy active-contract adapter",
        )

        sacrifice_logic = read(JAVA / "data/quest/logic/QuestLogicSacrifice.java")
        require(
            sacrifice_logic,
            (
                "NEW_TARGET_TYPES = {3, 1, 4, 0}",
                "EntityChicken.class",
                "EntityCow.class",
                "EntityPig.class",
                "EntitySheep.class",
                'setByte("KillType", (byte) NEW_TARGET_TYPES[random.nextInt(NEW_TARGET_TYPES.length)])',
            ),
            "Sacrifice target-index save compatibility",
        )

        mine_logic = read(JAVA / "data/quest/logic/QuestLogicMine.java")
        require(
            mine_logic,
            (
                "public class QuestLogicMine extends AbstractQuestLogic",
                "public QuestLogicMine(Block block, int minMineCount, int maxMineCount, int xpPerMine)",
                "public QuestLogicMine(Block block, int minMineCount, int maxMineCount, int xpPerMine, int metadata)",
                "if (destroyDrops)",
                "harvestEvent.drops.clear();",
                "public QuestLogicMine setRandomBlock(boolean randomBlock)",
                "public QuestLogicMine setDestroyDrops(boolean destroyDrops)",
            ),
            "Binary-compatible legacy mine logic and CE destroy_drops option",
        )

        random_items = read(JAVA / "data/quest/logic/QuestLogicRandomItem.java")
        require(
            random_items,
            (
                "public abstract class QuestLogicRandomItem extends AbstractQuestLogic",
                "public boolean canAccept(QuestStack questStack, EntityPlayer entityPlayer)",
                "if (item != null && item.canItemExist())",
                "return true;",
                "availableItems.get(random.nextInt(availableItems.size()))",
                "availableItems.get(0)",
            ),
            "Legacy random-item quest acceptance",
        )
        power_logic = read(JAVA / "data/quest/logic/QuestLogicCraftPowerSource.java")
        require(
            power_logic,
            (
                "extends QuestLogicCraft",
                "super.initQuestStack(random, questStack)",
                "!isAvailable(0) && !isAvailable(1) && isAvailable(SOLAR_PANEL_ITEM_TYPE)",
                "setItemType(questStack, SOLAR_PANEL_ITEM_TYPE)",
            ),
            "To the Power Of Solar Panel fallback",
        )

        for locale, tokens in (
            (
                "en_US.lang",
                (
                    "quest.entity.Pig.genitive=Pig",
                    "quest.entity.Sheep.genitive=Sheep",
                    "quest.department_of_agriculture.objective.0=Mine $mineAmount/$maxMineAmount $mineBlock",
                    "quest.department_of_agriculture.objective.1=Next, mine $mineAmount/$maxMineAmount $mineBlock",
                    "quest.department_of_agriculture.objective.2=Finally, mine $mineAmount/$maxMineAmount $mineBlock",
                    "quest.department_of_agriculture.legacy.info=To all willing hands:",
                    "quest.department_of_agriculture.legacy.objective.0=Gather %2$s/%3$s %4$s",
                ),
            ),
            (
                "ru_RU.lang",
                (
                    "quest.entity.Pig.genitive=свиньи",
                    "quest.entity.Sheep.genitive=овцы",
                    "quest.department_of_agriculture.objective.0=Соберите $mineAmount/$maxMineAmount: $mineBlock",
                    "quest.department_of_agriculture.objective.1=Теперь соберите $mineAmount/$maxMineAmount: $mineBlock",
                    "quest.department_of_agriculture.objective.2=И наконец, соберите $mineAmount/$maxMineAmount: $mineBlock",
                    "quest.department_of_agriculture.legacy.info=Приглашаем всех желающих!",
                    "quest.department_of_agriculture.legacy.objective.0=Соберите %2$s/%3$s %4$s.",
                ),
            ),
        ):
            require(read(LANG / locale), tokens, f"{locale} quest localization")

        if any(token in quests for token in ("net.minecraft.util.math.", "BlockPos.fromLong", "TextFormatting")):
            raise ValueError("Quest overlay contains a post-1.7.10 Minecraft API reference.")

    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("CE quest variant and legacy compatibility checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
