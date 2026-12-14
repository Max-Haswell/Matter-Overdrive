#!/usr/bin/env python3
"""Guard the CE 0.9 Replicator balance-curve adaptation on the 1.7.10 API."""

from __future__ import annotations

import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TILE_PATH = ROOT / "src/main/java/matteroverdrive/tile/TileEntityMachineReplicator.java"
BLOCK_PATH = ROOT / "src/main/java/matteroverdrive/blocks/BlockReplicator.java"


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise AssertionError(f"Missing method signature: {signature}")
    opening = source.find("{", start)
    if opening < 0:
        raise AssertionError(f"Missing method body: {signature}")
    depth = 0
    for index in range(opening, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1 : index]
    raise AssertionError(f"Unclosed method body: {signature}")


def java_round(value: float) -> int:
    # Java Math.round(double) is floor(x + 0.5), including negative inputs.
    return math.floor(value + 0.5)


def ce_speed(matter: int, coefficient: int = 120, speed_upgrade: float = 1.0) -> int:
    if matter <= 0:
        return 1
    logarithmic_matter = math.log1p(matter)
    curve = math.log1p(logarithmic_matter * logarithmic_matter * 0.05) * 10.0
    return max(1, java_round(((coefficient * curve) - 60.0) * speed_upgrade) + 60)


def ce_energy(matter: int, coefficient: int = 16000, power_upgrade: float = 1.0) -> int:
    if matter <= 0:
        return 0
    energy = java_round(math.log1p(matter * 0.05) * 4.0 * coefficient * power_upgrade)
    return max(0, min(2**31 - 1, energy))


def legacy_speed(matter: int, coefficient: int = 120) -> int:
    logarithmic_matter = math.log1p(matter)
    return java_round(((coefficient * logarithmic_matter * logarithmic_matter) - 60.0)) + 60


def legacy_energy(matter: int, coefficient: int = 16000) -> int:
    return matter * coefficient


def main() -> None:
    tile = TILE_PATH.read_text(encoding="utf-8")
    block = BLOCK_PATH.read_text(encoding="utf-8")
    speed_method = method_body(tile, "public int getSpeed(ItemStack itemStack)")
    energy_method = method_body(tile, "public int getEnergyDrainMax()")
    per_tick_method = method_body(tile, "public int getEnergyDrainPerTick()")

    for fragment in (
        "MatterHelper.getMatterAmountFromItem(itemStack)",
        "Math.log1p(matterAmount)",
        "Math.log1p(logarithmicMatter * logarithmicMatter * 0.05D)",
        "REPLICATE_SPEED_PER_MATTER * speedCurve",
        "getUpgradeMultiply(UpgradeTypes.Speed)",
        "Math.max(1, speed)",
    ):
        if fragment not in speed_method:
            raise AssertionError(f"CE Replicator speed curve is missing {fragment!r}")

    for fragment in (
        "Math.log1p(matter * 0.05D)",
        "4.0D * REPLICATE_ENERGY_PER_MATTER",
        "getUpgradeMultiply(UpgradeTypes.PowerUsage)",
        "Math.max(0L, Math.min((long) Integer.MAX_VALUE, energy))",
    ):
        if fragment not in energy_method:
            raise AssertionError(f"CE Replicator energy curve is missing {fragment!r}")

    if "getEnergyDrainMax() / Math.max(1, speed)" not in per_tick_method:
        raise AssertionError("Replicator per-tick drain must divide the CE energy curve by a safe positive speed")
    if 'log1p(matterAmount * 0.05)' not in block or "CE logarithmic" not in block:
        raise AssertionError("Replicator config help must describe the logarithmic CE cost curve")

    # Exercise normal positive Matter values and the zero-matter safety boundary.
    if ce_speed(0) != 1 or ce_energy(0) != 0:
        raise AssertionError("Non-positive Matter must not produce zero/negative replication speed or energy")
    sample_matter = (1, 2, 5, 10, 50, 100, 500, 1000)
    expected = {
        1: (28, 3123),
        2: (70, 6100),
        5: (179, 14281),
        10: (303, 25950),
        50: (687, 80177),
        100: (870, 114673),
        500: (1291, 208518),
        1000: (1464, 251637),
    }
    for matter in sample_matter:
        result = (ce_speed(matter), ce_energy(matter))
        if result != expected[matter]:
            raise AssertionError(f"Unexpected CE curve at Matter {matter}: {result} != {expected[matter]}")
        if result[0] <= 0 or result[1] < 0:
            raise AssertionError(f"Invalid CE curve result at Matter {matter}: {result}")

    low = 1
    high = 1000
    print(
        "Replicator CE curve verified for 8 representative Matter values "
        f"(speed {ce_speed(low)}–{ce_speed(high)} ticks; max energy "
        f"{ce_energy(low)}–{ce_energy(high)} RF). At Matter {high}, "
        f"legacy baseline was {legacy_speed(high)} ticks / {legacy_energy(high)} RF."
    )


if __name__ == "__main__":
    main()
