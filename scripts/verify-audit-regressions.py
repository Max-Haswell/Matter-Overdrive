#!/usr/bin/env python3
"""Regression checks for confirmed legacy quest and UI audit fixes."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"Missing method: {signature}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"Missing method body: {signature}")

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

    raise ValueError(f"Unclosed method body: {signature}")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        quest_factory = (JAVA / "util/QuestFactory.java").read_text(encoding="utf-8")
        formatted_objective = method_body(
            quest_factory,
            "public List<String> getFormattedQuestObjective(EntityPlayer entityPlayer",
        )
        require(
            formatted_objective,
            (
                "questStack.getObjective(entityPlayer, objectiveInex)",
                "questStack.isObjectiveCompleted(entityPlayer, objectiveInex)",
            ),
            "Player-specific formatted quest objective",
        )
        if "Minecraft.getMinecraft().thePlayer" in formatted_objective:
            raise ValueError("Quest objective completion must use the supplied player, not the global client player.")

        extended_properties = (JAVA / "entity/player/MOExtendedProperties.java").read_text(encoding="utf-8")
        require(
            extended_properties,
            (
                "public void addQuest(QuestStack questStack)",
                "public boolean tryAddQuest(QuestStack questStack)",
                "private boolean addQuestInternal(QuestStack questStack)",
            ),
            "Binary-compatible quest-add API and acceptance result",
        )
        try_add = method_body(extended_properties, "public boolean tryAddQuest(QuestStack questStack)")
        require(
            try_add,
            (
                "isServer()",
                "questStack != null",
                "questStack.canAccept(player, questStack)",
                "addQuestInternal(questStack)",
            ),
            "Server-side quest acceptance validation",
        )
        add_internal = method_body(extended_properties, "private boolean addQuestInternal(QuestStack questStack)")
        require(
            add_internal,
            (
                "MinecraftForge.EVENT_BUS.post(new MOEventQuest.Added(questStack, player))",
                "QuestStack addedQuest = questData.addQuest(questStack);",
                "if (addedQuest != null)",
                "return true;",
                "return false;",
            ),
            "Quest-add result and cancellable event handling",
        )
        if extended_properties.index("public void addQuest(QuestStack questStack)") > extended_properties.index(
            "public boolean tryAddQuest(QuestStack questStack)"
        ):
            raise ValueError("The legacy void addQuest API must remain available for binary compatibility.")

        packet = (JAVA / "network/packet/server/PacketQuestActions.java").read_text(encoding="utf-8")
        handler = method_body(
            packet,
            "public IMessage handleServerMessage(EntityPlayer player, PacketQuestActions message, MessageContext ctx)",
        )
        add_branch = handler.split("if (message.command == QUEST_ACTION_ADD)", 1)[1]
        if "extendedProperties.addQuest(questStack)" in add_branch:
            raise ValueError("Contract acceptance must use the result-bearing, server-validated add path.")
        add_result = add_branch.find("if (extendedProperties.tryAddQuest(questStack))")
        consume_contract = add_branch.find("player.inventory.decrStackSize(slot, 1)")
        if add_result < 0 or consume_contract < 0 or add_result >= consume_contract:
            raise ValueError("A contract must only be consumed after the server successfully adds its quest.")
        require(
            add_branch[:add_result],
            (
                "slot < 0 || slot >= player.inventory.getSizeInventory()",
                "contract.getItem() instanceof Contract",
                "questStack == null",
            ),
            "Server-side contract slot and item validation",
        )

    except (OSError, UnicodeError, IndexError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: quest UI state uses its supplied player; contract acceptance is validated and consumes only on success.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
