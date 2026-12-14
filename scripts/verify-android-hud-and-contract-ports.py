#!/usr/bin/env python3
"""Guard CE Android HUD visibility and creative quest-contract ports for 1.7.10."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative: str) -> str:
    return (JAVA / relative).read_text(encoding="utf-8")


def require(source: str, path: str, *tokens: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{path}: missing expected source guard(s): {missing}")


def main() -> int:
    cloak = read("data/biostats/BioticStatCloak.java")
    require(
        cloak,
        "BioticStatCloak.java",
        "public boolean showOnHud(AndroidPlayer android, int level)",
        "return isActive(android, level);",
        'getBoolean("Cloaked")',
        "!androidPlayer.getPlayer().isUsingItem()",
    )

    night_vision = read("data/biostats/BioticStatNightVision.java")
    require(
        night_vision,
        "BioticStatNightVision.java",
        "public boolean showOnHud(AndroidPlayer android, int level)",
        "return isActive(android, level);",
        'getBoolean("Nightvision")',
        "nighvision_energy_per_tick",
    )

    flash_cooling = read("data/biostats/BioticStatFlashCooling.java")
    require(
        flash_cooling,
        "BioticStatFlashCooling.java",
        "public boolean showOnHud(AndroidPlayer android, int level)",
        "getCurrentEquippedItem()",
        "heldItem != null && heldItem.getItem() instanceof IWeapon",
    )

    contract = read("items/Contract.java")
    require(
        contract,
        "Contract.java",
        "public void getSubItems(Item item, CreativeTabs tabs, List items)",
        "tabs != null && tabs != MatterOverdrive.tabMatterOverdrive",
        "MatterOverdrive.quests.getAllQuestName()",
        "MatterOverdrive.quests.getQuestByName(questName)",
        "MatterOverdrive.questFactory.generateQuestStack(itemRand, quest)",
        "questStack.writeToNBT(tag)",
        "stack.setTagCompound(tag)",
        "public ItemStack onItemRightClick(ItemStack itemstack, World world, EntityPlayer entityplayer)",
    )
    display_name = contract[contract.index("public String getItemStackDisplayName"):]
    if "getQuest(itemStack)" not in display_name or "questStack.getTitle()" not in display_name:
        raise AssertionError("Contract display names must read a valid quest stack and safely fall back for untagged stacks.")

    print("CE Android HUD visibility and creative quest-contract checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
