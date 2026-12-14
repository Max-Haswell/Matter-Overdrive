#!/usr/bin/env python3
"""Validate the CE gravitational-stabilizer comparator port on Forge 1.7.10."""

from __future__ import annotations

import math
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/matteroverdrive/blocks/BlockGravitationalStabilizer.java"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def comparator_level(percentage: float) -> int:
    if math.isnan(percentage) or percentage <= 0.0:
        return 0
    return max(0, min(15, int(min(percentage, 1.0) * 15.0)))


def main() -> int:
    try:
        source = SOURCE.read_text(encoding="utf-8")
        required = (
            "public boolean hasComparatorInputOverride()",
            "public int getComparatorInputOverride(World world, int x, int y, int z, int side)",
            "((TileEntityMachineGravitationalStabilizer) tile).getHit()",
            "world.getTileEntity(hit.blockX, hit.blockY, hit.blockZ)",
            "target instanceof TileEntityGravitationalAnomaly",
            "getEventHorizon() - 0.3D) / 2.3D",
            "Float.isNaN(percentage) || percentage <= 0.0F",
        )
        missing = [token for token in required if token not in source]
        if missing:
            return fail(f"stabilizer comparator port is missing {missing!r}")

        # Guard against the provisional CE expression's cast-before-multiply bug:
        # normalized progress must be scaled first, then truncated to an int.
        if re.search(r"\(int\)\s*\(\s*Math\.min\(percentage,\s*1\.0F\)\s*\*\s*15\.0F\s*\)", source) is None:
            return fail("comparator must scale clamped percentage by 15 before casting")
        if "return (int) getPercentage() * 15" in source:
            return fail("the CE cast-precedence bug must not be copied")

        expected = {
            -1.0: 0,
            0.0: 0,
            0.5: 7,
            1.0: 15,
            1.5: 15,
        }
        for percentage, signal in expected.items():
            actual = comparator_level(percentage)
            if actual != signal:
                return fail(f"percentage {percentage} produced comparator {actual}, expected {signal}")

        # getEventHorizon() bottoms out at 0.5, so even a live, smallest
        # anomaly yields a valid low signal; an absent target is handled as 0
        # by the Java block method above.
        minimum_horizon_progress = (0.5 - 0.3) / 2.3
        if comparator_level(minimum_horizon_progress) != 1:
            return fail("minimum event horizon should map to comparator level 1")

    except (OSError, UnicodeError) as error:
        return fail(str(error))

    print("PASS: stabilizer comparator handles missing targets and maps CE horizon progress to levels 0..15.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
