#!/usr/bin/env python3
"""Verify the additive CE-spelled setter on the legacy 1.7.10 scan objective."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/matteroverdrive/data/quest/logic/QuestLogicScanBlock.java"
QUESTS_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveQuests.java"


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"missing method signature: {signature}")
    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"missing method body: {signature}")

    depth = 0
    quote = None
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
    raise ValueError(f"unclosed method body: {signature}")


def require(source: str, required: tuple[str, ...], label: str) -> None:
    missing = [token for token in required if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(missing)}")


def main() -> int:
    try:
        source = SOURCE.read_text(encoding="utf-8")
        require(
            source,
            (
                "class QuestLogicScanBlock extends QuestLogicBlock",
                "QuestLogicScanBlock(Block block, int blockMetadata, int minBlockScan, int maxBlockScan, int xpPerBlock)",
                "public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer)",
                "MOEventScan",
                "MovingObjectPosition.MovingObjectType.BLOCK",
                "IBlockScanner",
                "destroysBlocks(eventScan.scannerStack)",
                'setShort("MaxBlockScan"',
                'setShort("BlockScan"',
                'getShort("MaxBlockScan")',
                'getShort("BlockScan")',
                "setOnlyDestoryable(boolean onlyDestoryable)",
                "setOnlyDestroyable(boolean onlyDestroyable)",
            ),
            "legacy block-scan objective and additive CE API",
        )

        legacy_setter = method_body(source, "public QuestLogicScanBlock setOnlyDestoryable(")
        ce_setter = method_body(source, "public QuestLogicScanBlock setOnlyDestroyable(")
        if "return setOnlyDestroyable(onlyDestoryable);" not in legacy_setter:
            raise ValueError("The legacy misspelled setter must remain callable and delegate its argument.")
        if "this.onlyDestoryable = onlyDestroyable;" not in ce_setter:
            raise ValueError("The CE-spelled setter must honor both true and false arguments.")
        if "this.onlyDestoryable = true;" in legacy_setter or "this.onlyDestoryable = true;" in ce_setter:
            raise ValueError("Neither block-scan setter may silently force the destroyable-only option on.")

        for method in (
            "modifyInfo",
            "isObjectiveCompleted",
            "modifyObjective",
            "initQuestStack",
            "modifyXP",
            "onTaken",
            "onCompleted",
            "modifyRewards",
            "setMaxBlockScan",
            "getMaxBlockScan",
            "getBlockScan",
            "setBlocScan",
        ):
            if method not in source:
                raise ValueError(f"legacy block-scan objective entry point is missing: {method}")

        quests = QUESTS_SOURCE.read_text(encoding="utf-8")
        if quests.count("setOnlyDestroyable(true)") != 2:
            raise ValueError("Both built-in scanner quests must use the new CE-spelled setter.")
        if "setOnlyDestoryable(" in quests:
            raise ValueError("Built-in scanner quests still call the legacy misspelled setter.")

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print(
        "PASS: block-scan quest keeps legacy 1.7.10 constructor, event and NBT APIs; "
        "the CE-spelled destroyable setter is additive and honors its boolean argument."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
