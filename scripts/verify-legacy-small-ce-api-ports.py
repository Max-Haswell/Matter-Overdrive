#!/usr/bin/env python3
"""Validate small CE API additions adapted to Minecraft/Forge 1.7.10."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
EXPECTED_STATS = [
    ("FLEET_SIZE", "fleet_size"),
    ("BUILDINGS_SIZE", "building_size"),
    ("SHIP_BUILD_SPEED", "ship_build_speed"),
    ("BUILDING_BUILD_SPEED", "building_build_speed"),
    ("MATTER_STORAGE", "matter_storage"),
    ("ENERGY_PRODUCTION", "energy_production"),
    ("POPULATION_COUNT", "population_count"),
    ("HAPPINESS", "happiness"),
    ("MATTER_PRODUCTION", "matter_production"),
]


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        weighted = (JAVA / "data/WeightedRandomItemStack.java").read_text(encoding="utf-8")
        require(
            weighted,
            (
                "public class WeightedRandomItemStack extends WeightedRandom.Item",
                "public WeightedRandomItemStack(ItemStack stack)",
                "public WeightedRandomItemStack(ItemStack stack, int weight)",
                "public ItemStack getStack()",
                "stack == null || stack.stackSize <= 0 || stack.getItem() == null",
                "return stack.copy();",
            ),
            "Legacy weighted ItemStack empty-value adapter",
        )
        weighted_code = re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", weighted)
        if "ItemStack.EMPTY" in weighted_code or ".isEmpty()" in weighted_code:
            raise ValueError("Weighted ItemStack adapter must not depend on the post-1.7 ItemStack API.")

        dialog_api = (JAVA / "api/dialog/IDialogRegistry.java").read_text(encoding="utf-8")
        require(
            dialog_api,
            (
                "import net.minecraft.util.ResourceLocation;",
                "default void registerMessage(ResourceLocation name, IDialogMessage message)",
                "registerMessage(message);",
            ),
            "Legacy-compatible named dialog registration API",
        )
        mo_runtime_exception = (JAVA / "api/exceptions/MORuntimeException.java").read_text(encoding="utf-8")
        require(
            mo_runtime_exception,
            (
                "public class MORuntimeException extends RuntimeException",
                "private static final long serialVersionUID = 2098661208456481956L;",
                "public MORuntimeException(String message)",
                "public MORuntimeException(String message, Throwable cause)",
                "public MORuntimeException(Throwable cause)",
            ),
            "CE-compatible runtime exception API",
        )

        dialog_registry = (JAVA / "dialog/DialogRegistry.java").read_text(encoding="utf-8")
        require(
            dialog_registry,
            (
                "public class DialogRegistry implements IDialogRegistry",
                "import matteroverdrive.api.exceptions.MORuntimeException;",
                "private final Map<ResourceLocation, IDialogMessage> namedDialogMessages;",
                "public IDialogMessage getMessage(ResourceLocation id)",
                "return namedDialogMessages.get(id);",
                "public void registerMessage(ResourceLocation name, IDialogMessage message)",
                "throw new MORuntimeException(\"Dialog name and message must not be null.\");",
                "throw new MORuntimeException(\"Dialog message name is already registered: \" + name);",
                "namedDialogMessages.put(name, message);",
            ),
            "Legacy named dialog registry adapter",
        )
        named_registration = dialog_registry.split(
            "public void registerMessage(ResourceLocation name, IDialogMessage message)", 1
        )[1].split("\n    }", 1)[0]
        duplicate_check = named_registration.find("namedDialogMessages.containsKey(name)")
        numeric_registration = named_registration.find("registerMessage(message);")
        named_insert = named_registration.find("namedDialogMessages.put(name, message);")
        if min(duplicate_check, numeric_registration, named_insert) < 0 or not (
            duplicate_check < numeric_registration < named_insert
        ):
            raise ValueError("Named dialogs must reject duplicate IDs before preserving numeric registration and adding the name.")

        dialog_init = (JAVA / "init/MatterOverdriveDialogs.java").read_text(encoding="utf-8")
        require(
            dialog_init,
            (
                "public static void init(FMLInitializationEvent event, ConfigurationHandler configurationHandler, IDialogRegistry registry)",
                'new ResourceLocation(Reference.MOD_ID, "back"), backMessage',
                'new ResourceLocation(Reference.MOD_ID, "quit"), quitMessage',
                'new ResourceLocation(Reference.MOD_ID, "back_home"), backHomeMessage',
                'new ResourceLocation(Reference.MOD_ID, "trade"), trade',
                "EntityVillagerMadScientist.registerDialogMessages(registry, event.getSide());",
            ),
            "Legacy built-in dialog named registrations",
        )

        quest_api = (JAVA / "api/quest/IQuest.java").read_text(encoding="utf-8")
        require(
            quest_api,
            (
                "public interface IQuest",
                "default String getName()",
                "return getClass().getSimpleName();",
                "boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer);",
                "void addToRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards);",
            ),
            "Binary-compatible CE quest name API",
        )
        quest_api_code = re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", quest_api)
        if "QuestState" in quest_api_code or re.search(r"^\s*String\s+getName\s*\(\s*\)\s*;", quest_api_code, re.MULTILINE):
            raise ValueError("The legacy IQuest API must keep its boolean event method and a default, not abstract, name accessor.")

        quest_base = (JAVA / "api/quest/Quest.java").read_text(encoding="utf-8")
        require(
            quest_base,
            (
                "public abstract class Quest implements IQuest",
                "protected String title;",
                "protected int xpReward;",
                "protected List<IQuestReward> questRewards;",
                "public Quest(String title, int xpReward)",
                "public Quest(String title, JsonObject jsonObject)",
                "this(title, getXpReward(jsonObject));",
                "public static IQuest getQuestFromName(String name)",
                "MatterOverdrive.quests.getQuestByName(name)",
                "public String getName()",
                "return title;",
                "public Quest addQuestRewards(IQuestReward... questRewards)",
                "public Quest addQuestRewards(List<IQuestReward> rewards)",
                "this.questRewards.addAll(rewards);",
                'jsonObject.has("xp")',
                "element.getAsJsonPrimitive().isNumber()",
            ),
            "Legacy-compatible CE quest metadata and helper adapters",
        )
        if "QuestState" in quest_base:
            raise ValueError("The Quest overlay must preserve the legacy boolean event/state API.")

        energy_helper = (JAVA / "util/MOEnergyHelper.java").read_text(encoding="utf-8")
        require(
            energy_helper,
            (
                'public static final String ENERGY_UNIT = " RF";',
                "public static String formatEnergy(int energy, int capacity)",
                "public static String formatEnergy(int energy)",
                "public static String formatEnergy(String prefix, int energy)",
                "public static String formatEnergy(long energy, long capacity)",
                "public static String formatEnergy(long energy)",
                "public static String formatEnergy(String prefix, long energy)",
                "public static boolean extractExactAmount(IEnergyProvider provider, ForgeDirection direction, int amount, boolean simulate)",
                "public static boolean isEnergyContainerItem(ItemStack itemStack)",
                "public static int insertEnergyIntoAdjacentEnergyReceiver(TileEntity tileEntity, int side, int amount, boolean simulate)",
                "((IEnergyContainerItem) itemStack.getItem()).extractEnergy(itemStack, amount, simulate)",
            ),
            "Legacy CoFH RF helper with additive CE long-format overloads",
        )
        if "net.minecraftforge.energy" in energy_helper or 'ENERGY_UNIT = " FE"' in energy_helper:
            raise ValueError("The energy-format API must preserve the 1.7.10 CoFH/RF contract.")

        ce_api = (JAVA / "api/MatterOverdriveAPI.java").read_text(encoding="utf-8")
        require(
            ce_api,
            (
                "public interface MatterOverdriveAPI extends IMOApi",
                "static MatterOverdriveAPI getInstance()",
                "return (MatterOverdriveAPI) MOApi.instance();",
                "IMatterRegistry getMatterRegistry();",
                "IAndroidStatRegistry getAndroidStatRegistry();",
                "IDialogRegistry getDialogRegistry();",
                "IAndroidStatRenderRegistry getAndroidStatRenderRegistry();",
                "IBionicPartRenderRegistry getBionicStatRenderRegistry();",
                "IStarmapRenderRegistry getStarmapRenderRegistry();",
            ),
            "Legacy-safe CE MatterOverdriveAPI alias",
        )
        if ce_api.count("@SideOnly(Side.CLIENT)") != 3:
            raise ValueError("The CE API's three renderer getters must remain client-only on Forge 1.7.10.")
        ce_api_code = re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", ce_api)
        if any(token in ce_api_code for token in ("BlockPos", "net.minecraft.util.math", "net.minecraftforge.energy", "CapabilityEnergy")):
            raise ValueError("The CE API alias must use only the legacy 1.7.10 registry interfaces.")

        legacy_core_api = (JAVA / "core/Api.java").read_text(encoding="utf-8")
        require(
            legacy_core_api,
            (
                "public abstract class Api implements IMOApi, MatterOverdriveAPI",
                "public static final Api INSTANCE = new Api()",
                "public IMatterRegistry getMatterRegistry()",
                "return MatterOverdrive.matterRegistry;",
                "public IAndroidStatRegistry getAndroidStatRegistry()",
                "return MatterOverdrive.statRegistry;",
                "public IDialogRegistry getDialogRegistry()",
                "return MatterOverdrive.dialogRegistry;",
                "public IAndroidStatRenderRegistry getAndroidStatRenderRegistry()",
                "public IStarmapRenderRegistry getStarmapRenderRegistry()",
            ),
            "Shared legacy/CE API singleton",
        )
        if "return null;" not in legacy_core_api:
            raise ValueError("The legacy Bionic renderer getter's existing null behavior must remain unchanged.")

        build_release = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            build_release,
            (
                "'matteroverdrive/api/MatterOverdriveAPI.class'",
                "'matteroverdrive/core/Api.class'",
                "requiredLegacySmallCePortClassPaths.each",
            ),
            "Client/server JAR guards for the CE API alias and shared singleton",
        )
        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        if workflow.count("scripts/verify-legacy-small-ce-api-ports.py") != 1:
            raise ValueError("The CE API alias check must run exactly once in the full release workflow.")

        planet_stats = (JAVA / "api/starmap/PlanetStatType.java").read_text(encoding="utf-8")
        actual_stats = re.findall(r'^\s*([A-Z_]+)\("([a-z_]+)"\)', planet_stats, re.MULTILINE)
        if actual_stats != EXPECTED_STATS:
            raise ValueError(
                "PlanetStatType must preserve all nine legacy enum constants and ordinals while assigning CE names; "
                f"found {actual_stats!r}"
            )
        require(
            planet_stats,
            ("private final String unlocalizedName;", "public String getUnlocalizedName()"),
            "Planet stat localization API",
        )

        string_helper = (JAVA / "util/MOStringHelper.java").read_text(encoding="utf-8")
        require(
            string_helper,
            (
                "import matteroverdrive.api.starmap.PlanetStatType;",
                "public static String translateToLocal(PlanetStatType statType)",
                '"planet_stat." + statType.getUnlocalizedName() + ".name"',
            ),
            "Legacy planet stat localization helper",
        )

        for language, suffix in (("en_US", ".name"), ("ru_RU", ".name")):
            locale = (ROOT / f"src/main/resources/assets/mo/lang/{language}.lang").read_text(encoding="utf-8")
            for _, unlocalized_name in EXPECTED_STATS:
                require(locale, (f"planet_stat.{unlocalized_name}{suffix}=",), f"{language} planet stat names")

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: CE API aliases, quest helpers, RF formatting, planet-stat names, empty weighted stacks, and named dialog registration retain legacy-safe 1.7.10 contracts.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
