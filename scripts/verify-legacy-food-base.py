#!/usr/bin/env python3
"""Validate the CE food base adapted to the legacy Minecraft 1.7.10 item API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FOOD_BASE = ROOT / "src/main/java/matteroverdrive/items/food/MOItemFood.java"
ITEMS = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveItems.java"
RELEASE_BUILD = ROOT / "build.gradle"
WORKFLOW = ROOT / ".github/workflows/build-releases.yml"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def main() -> int:
    try:
        food_base = FOOD_BASE.read_text(encoding="utf-8")
        items = ITEMS.read_text(encoding="utf-8")
        release_build = RELEASE_BUILD.read_text(encoding="utf-8")
        workflow = WORKFLOW.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    base_tokens = (
        "public class MOItemFood extends ItemFood",
        "public String name;",
        "public MOItemFood(String name, int amount, float saturation, boolean isWolfFood)",
        "super(amount, saturation, isWolfFood);",
        "this.name = name;",
        "setUnlocalizedName(name);",
        'setTextureName(Reference.MOD_ID + ":" + name);',
        "setCreativeTab(MatterOverdrive.tabMatterOverdrive_food);",
    )
    missing_base = [token for token in base_tokens if token not in food_base]
    if missing_base:
        return fail(f"legacy food adapter is missing the CE constructor contract: {missing_base!r}")

    if "ModelResourceLocation" in food_base or "ModelLoader" in food_base or "NonNullList" in food_base:
        return fail("the 1.7.10 food base must use the legacy item texture atlas instead of the 1.12 model-loader API")
    if "setAlwaysEdible" in food_base or "setMaxStackSize" in food_base:
        return fail("the shared food base must not change Emergency Ration's legacy hunger/stack defaults")

    registry_tokens = (
        "public static ItemFood emergency_ration;",
        'emergency_ration = new MOItemFood("emergency_ration", 8, 0.8F, false);',
        "GameRegistry.registerItem(emergency_ration, emergency_ration.getUnlocalizedName().substring(5));",
    )
    missing_registry = [token for token in registry_tokens if token not in items]
    if missing_registry:
        return fail(f"Emergency Ration must keep its legacy field/registry contract: {missing_registry!r}")

    guard_tokens = (
        "requiredLegacyFoodAdapterClassPaths",
        "matteroverdrive/items/food/MOItemFood.class",
        "Release is missing the CE-compatible legacy food base class",
        "matteroverdrive/items/food/MOItemFood",
        "emergency_ration",
    )
    missing_guard = [token for token in guard_tokens if token not in release_build]
    if missing_guard:
        return fail(f"client/server release packaging guard is missing {missing_guard!r}")

    workflow_step = "Validate CE food base on the legacy ItemFood API"
    if workflow.count(workflow_step) != 1 or "python3 scripts/verify-legacy-food-base.py" not in workflow:
        return fail("the dedicated source verifier must run once in the release workflow")

    print(
        "PASS: Emergency Ration uses the CE-compatible legacy food base while retaining ItemFood field and registry contracts."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
