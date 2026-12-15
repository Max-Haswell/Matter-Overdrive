#!/usr/bin/env python3
"""Guard CE quest interaction/reward adapters against legacy API regressions."""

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


def main() -> int:
    try:
        item_base = read("data/quest/logic/AbstractQuestLogicRandomItem.java")
        require(
            item_base,
            (
                "public abstract class AbstractQuestLogicRandomItem extends AbstractQuestLogic",
                "new QuestItem(itemElement.getAsJsonObject())",
                'booleanValue(object, "random", false)',
                'booleanValue(object, "any", false)',
                "item.matches(itemStack)",
                'getTag(questStack).getByte("ItemType")',
            ),
            "CE random/any item objective base",
        )

        quest_item = read("data/quest/QuestItem.java")
        require(
            quest_item,
            (
                "public QuestItem(JsonObject object)",
                '"ignore_damage"',
                '"ignore_nbt"',
                "ItemStack.areItemStackTagsEqual(expected, candidate)",
                "QuestNbtParser.readCompound(object.get(\"nbt\"))",
            ),
            "Legacy quest item JSON adapter",
        )

        item_logic = read("data/quest/logic/QuestLogicItemInteract.java")
        require(
            item_logic,
            (
                "extends AbstractQuestLogicRandomItem",
                "PlayerInteractEvent.Action.RIGHT_CLICK_AIR",
                "matches(questStack, heldItem)",
                'getTag(questStack).setBoolean("used", true)',
                'getTag(questStack).getBoolean("Completed")',
                "heldItem.stackSize--",
            ),
            "Legacy item interaction objective",
        )

        block_logic = read("data/quest/logic/QuestLogicBlockInteract.java")
        require(
            block_logic,
            (
                'tag.setIntArray(POSITION_TAG, new int[]{x, y, z})',
                'tag.setLong("pos", packPosition(x, y, z))',
                "PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK",
                "matchesTargetPosition(questStack, entityPlayer",
                "targetTileEntity.isInstance(tileEntity)",
                'getTag(questStack).getBoolean("Completed")',
                "inventory.getInventoryName().matches(inventoryNameRegex)",
                "getTargetPosition(questStack) != null",
                "reward.giveReward(questStack, entityPlayer)",
            ),
            "Legacy block interaction objective",
        )

        conversation_event = read("api/events/MOEventDialogConstruct.java")
        require(
            conversation_event,
            (
                "extends PlayerEvent",
                "public final IDialogNpc npc;",
                "public final IDialogMessage mainMessage;",
                "public static class Pre extends MOEventDialogConstruct",
                "public boolean isCancelable()",
                "public static class Post extends MOEventDialogConstruct",
            ),
            "Legacy dialog-construction event API",
        )

        scientist = read("entity/EntityVillagerMadScientist.java")
        require(
            scientist,
            (
                "new MOEventDialogConstruct.Pre(this, player, startMessage)",
                "MinecraftForge.EVENT_BUS.post(pre)",
                "startMessage = assembleStartingMessage(player);",
                "new MOEventDialogConstruct.Post(this, player, startMessage)",
            ),
            "Legacy dialog construction event dispatch",
        )
        if "addTradeRouteOption(" in scientist:
            raise ValueError("Trade Route options must be injected by the active conversation quest, not duplicated in the NPC.")

        conversation_handler = read("handler/QuestInteractionEventHandler.java")
        require(
            conversation_handler,
            (
                "onDialogConstruct(MOEventDialogConstruct event)",
                "MOExtendedProperties.get(event.entityPlayer)",
                "extendedProperties.onEvent(event);",
            ),
            "Legacy client/server dialog quest dispatch",
        )

        conversation = read("data/quest/logic/QuestLogicConversation.java")
        require(
            conversation,
            (
                "extends AbstractQuestLogic",
                "event instanceof MOEventDialogConstruct.Post",
                "event instanceof MOEventDialogInteract",
                "npcType.isInstance(dialogEvent.npc.getEntity())",
                "dialogEvent.dialogMessage != targetMessage",
                'getTag(questStack).getBoolean("Completed")',
                "setTargetMessage(IDialogMessage targetMessage)",
                "setGivenOptions(IDialogMessage... givenOptions)",
                "private void addGivenOptions(",
                "event.entityPlayer != entityPlayer",
                "npcType.isInstance(event.npc.getEntity())",
                "isObjectiveCompleted(questStack, entityPlayer, 0)",
                "event.mainMessage instanceof DialogMessage",
                "mainMessage.addOption(option);",
                "PacketConversationInteract resolves the legacy registry entry on the",
                'getTag(questStack).setBoolean(TALKED_TAG, true)',
            ),
            "Legacy conversation objective and conditional options",
        )

        entity_reward = read("data/quest/rewards/EntityReward.java")
        require(
            entity_reward,
            (
                "implements IQuestReward",
                "EntityRegistry.instance().lookupModSpawn(resolvedEntityClass, true)",
                "positionFromQuestTag",
                "LegacyQuestPosition.getPositionFromTag(questData)",
                "questPosition.x + offsetX",
                "questPosition.y + offsetY",
                "questPosition.z + offsetZ",
                "entity.setPosition(x, y, z)",
                "spawnWorld.spawnEntityInWorld(entity)",
            ),
            "Legacy registered entity reward",
        )

        failed_pig_reward = read("data/quest/rewards/FailedPigQuestReward.java")
        require(
            failed_pig_reward,
            (
                "LegacyQuestPosition.getPositionFromTag(data)",
                "position.x + 0.5D",
                "position.y - 2.0D",
                "position.z + 0.5D",
            ),
            "Legacy failed-pig reward position compatibility",
        )
        trade_route_logic = read("data/quest/logic/QuestLogicTradeRoute.java")
        require(
            trade_route_logic,
            (
                "LegacyQuestPosition.getPosition(questStack)",
                "event.x != position.x",
                "event.y != position.y",
                "event.z != position.z",
            ),
            "Legacy Trade Route position compatibility",
        )

        quest_registry = read("init/MatterOverdriveQuests.java")
        require(
            quest_registry,
            (
                "new QuestLogicBlockInteract(MatterOverdriveBlocks.tritaniumCrate[1]",
                "TileEntityTritaniumCrate.class",
                "new QuestLogicItemInteract(",
                "tradeRouteConversation",
                "new EntityReward(EntityFailedPig.class, 1, true, 0.5D, -2.0D, 0.5D)",
                'new QuestStackReward(new QuestStack(stemBolts)).setCopyNBT("Pos", "PosDimension")',
            ),
            "Trade Route quest wiring",
        )
        require(
            quest_registry,
            (
                "tradeRouteConversation.setTargetMessage(MatterOverdriveTradeRouteDialogs.tradeRouteQuestEnd)",
                ".setGivenOptions(MatterOverdriveTradeRouteDialogs.tradeRouteQuestStart)",
            ),
            "Trade Route conditional conversation option",
        )
        require(
            read("MatterOverdrive.java"),
            (
                "MatterOverdriveTradeRouteDialogs.init(dialogRegistry)",
                "MatterOverdriveQuests.configureTradeRouteConversation()",
            ),
            "Trade Route legacy dialog binding",
        )
        require(
            read("world/MOWorldGenCargoShip.java"),
            (
                "QuestLogicBlockInteract.setBlockPosition(worker.contractQuest",
                "world.provider.dimensionId",
            ),
            "Cargo Ship position serialization",
        )

        release_verifier = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_verifier,
            (
                "matteroverdrive/api/events/MOEventDialogConstruct$Pre.class",
                "matteroverdrive/api/events/MOEventDialogConstruct$Post.class",
                "matteroverdrive/data/quest/logic/QuestLogicConversation.class",
                "Release Mad Scientist does not publish both dialog-construction events.",
                "Release does not dispatch dialog-construction events to active quests.",
            ),
            "Client/server release dialog quest verification",
        )
        if "contains('addTradeRouteOption')" in release_verifier:
            raise ValueError("Release verification still requires the retired NPC-only Trade Route option path.")

        nbt_parser = read("data/quest/QuestNbtParser.java")
        require(
            nbt_parser,
            (
                "public static NBTTagCompound readCompound(JsonElement element)",
                "new NBTTagCompound()",
                "new NBTTagList()",
                "new NBTTagDouble(number.doubleValue())",
                "new NBTTagString(primitive.getAsString())",
            ),
            "Legacy JSON-to-NBT adapter",
        )

        for label, source in (
            ("item objective", item_logic),
            ("block objective", block_logic),
            ("conversation objective", conversation),
            ("entity reward", entity_reward),
        ):
            modern_api_tokens = (
                "net.minecraft.util.math.",
                "ItemStack.EMPTY",
                "TextFormatting",
                "PlayerInteractEvent.RightClickItem",
            )
            if any(token in source for token in modern_api_tokens):
                raise ValueError(f"{label} contains a post-1.7 API reference.")

    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("Legacy CE quest interaction and entity reward checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
