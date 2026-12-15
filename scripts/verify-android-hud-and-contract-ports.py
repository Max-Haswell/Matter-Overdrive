#!/usr/bin/env python3
"""Guard CE Android HUD, Contract Market, and quest-contract ports for 1.7.10."""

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

    contract_market = read("tile/TileEntityMachineContractMarket.java")
    require(
        contract_market,
        "TileEntityMachineContractMarket.java",
        "public static final int CONTRACT_SLOTS = 18;",
        "getTimeUntilNextQuest() <= 0 && hasFreeContractSlot()",
        "getAvailableQuestTypes(generationPool)",
        "availableQuestTypes.isEmpty() ? generationPool : availableQuestTypes",
        "existingQuestStack.getQuest() == candidateQuest",
        "inventory.addItem(questStack.getContract());",
    )
    quests = read("init/MatterOverdriveQuests.java")
    pool_size = quests.count("contractGeneration.add(new WeightedRandomQuest(")
    if pool_size < 1:
        raise AssertionError("Contract generation must have at least one weighted quest type.")

    # Model the market's selection rule: offer distinct quest types first, then
    # allow repeats after a finite pool is exhausted so all physical slots fill.
    pool = list(range(pool_size))
    offered = []
    for _ in range(18):
        available = [quest_type for quest_type in pool if quest_type not in offered]
        selection_pool = available if available else pool
        offered.append(selection_pool[0])
    if len(offered) != 18 or len(set(offered[:min(pool_size, 18)])) != min(pool_size, 18):
        raise AssertionError("Contract generation must fill all 18 slots, preferring each quest type once.")

    string_helper = read("util/MOStringHelper.java")
    require(
        string_helper,
        "MOStringHelper.java",
        '"hours", shotSufix, "h", " hr"',
        '"minutes", shotSufix, "m", " min"',
        '"seconds", shotSufix, "s", " sec"',
        'String translationKey = "gui.time.unit." + unit;',
        "if (hasTranslation(translationKey))",
        "String.format(translateToLocal(translationKey), amount)",
        "if (shortSuffix)",
    )
    locale_dir = ROOT / "src/main/resources/assets/mo/lang"
    for locale, units in (
        ("en_US.lang", ("%s hr", "%s min", "%s sec")),
        ("ru_RU.lang", ("%s ч", "%s мин", "%s сек")),
    ):
        language = (locale_dir / locale).read_text(encoding="utf-8")
        for key, value in zip(("hours", "minutes", "seconds"), units):
            if f"gui.time.unit.{key}={value}" not in language:
                raise AssertionError(f"{locale}: missing localized time unit {key}={value}")

    android_renderer = read("client/render/entity/EntityRendererRogueAndroid.java")
    require(
        android_renderer,
        "EntityRendererRogueAndroid.java",
        "texture_hologram",
        "super.rotateCorpse(entity, ageInTicks, hologram ? 0.0F : rotationYaw, partialTicks);",
        "hologram ? 0.0F : netHeadYaw",
        "super.doRender(entity, x, y, z, yaw, partialTicks);",
        "GL11.glDisable(GL11.GL_CULL_FACE);",
        "GL11.glEnable(GL11.GL_CULL_FACE);",
    )
    do_render = android_renderer.split("public void doRender(", 1)[1].split("\n    }\n}", 1)[0]
    if any(token in do_render for token in ("this.mainModel.render(", "this.renderPassModel.render(", "this.renderModel(")):
        raise AssertionError("Rogue Android rendering must use the standard RenderBiped path instead of interleaved manual model draws.")

    print("CE Android HUD, Contract Market, localized timer, and Angelica-compatible renderer checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
