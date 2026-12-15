#!/usr/bin/env python3
"""Guard legacy-safe CE anomaly world-generation ports."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def parse_entries(entries: list[str]) -> dict[int, int]:
    """Mirror the documented dimension_id:base_y validation rules."""
    parsed: dict[int, int] = {}
    for entry in entries:
        parts = entry.split(":")
        if len(parts) != 2:
            continue
        try:
            dimension, base_y = (int(part.strip()) for part in parts)
        except ValueError:
            continue
        if 0 <= base_y < 255:
            parsed[dimension] = base_y
    return parsed


def sample_y(base_y: int, offset: int) -> int:
    span = min(255 - base_y, 60)
    if not 0 <= base_y < 255 or not 0 <= offset < span:
        raise ValueError("base_y/offset is outside the configured sampling range")
    return min(base_y + offset + 4, 255)


def main() -> int:
    try:
        worldgen = (JAVA / "world/MOWorldGen.java").read_text(encoding="utf-8")
        config = (JAVA / "handler/ConfigurationHandler.java").read_text(encoding="utf-8")
        anomaly = (JAVA / "world/WorldGenGravitationalAnomaly.java").read_text(encoding="utf-8")

        required = (
            "KEY_GRAVITATIONAL_ANOMALY_SPAWN_LEVEL = \"gravitational anomaly spawn y level\"",
        )
        missing = [snippet for snippet in required if snippet not in config]
        if missing:
            return fail(f"configuration key is missing {missing!r}")

        for snippet in (
            "private final Map<Integer, Integer> anomalySpawnBaseYByDimension",
            "loadAnomalySpawnBaseY(config);",
            "ConfigurationHandler.CATEGORY_WORLD_GEN + \".gravitational_anomaly\"",
            "spawnYLevels.getStringList()",
            "entry.split(\":\", -1)",
            "parts.length != 2",
            "Integer.parseInt(parts[0].trim())",
            "Integer.parseInt(parts[1].trim())",
            "baseY < 0 || baseY >= 255",
            "anomalySpawnBaseYByDimension.put(dimension, baseY)",
            "anomalySpawnBaseYByDimension.containsKey(dimention)",
            "int verticalRange = Math.min(255 - baseY, 60)",
            "Math.min(baseY + random.nextInt(verticalRange) + 4, 255)",
        ):
            if snippet not in worldgen:
                return fail(f"per-dimension anomaly Y-level support is missing {snippet!r}")

        generation_start = worldgen.index("private void generateGravitationalAnomalies(")
        generation_end = worldgen.index("\n    private boolean shouldGenerate(", generation_start)
        generation = worldgen[generation_start:generation_end]
        sample_order = (
            generation.index("int x = chunkX + random.nextInt(16)"),
            generation.index("int z = chunkZ + random.nextInt(16)"),
            generation.index("int baseY ="),
            generation.index("random.nextInt(verticalRange)"),
        )
        if sample_order != tuple(sorted(sample_order)):
            return fail("default anomaly generation must preserve the legacy X/Z/Y RNG sampling order")
        if ": 0;" not in generation:
            return fail("unconfigured dimensions must retain the legacy base-Y fallback of zero")

        if "public boolean generate(World world, Random random, int x, int y, int z)" not in anomaly:
            return fail("legacy WorldGenerator.generate descriptor was not preserved")
        if "data.addPosition(name, new WorldPosition2D(x, z))" not in anomaly:
            return fail("gravitational anomaly locations must be saved as X/Z, not X/Y")
        if "data.addPosition(name, new WorldPosition2D(x, z));\n                return true;" not in anomaly:
            return fail("WorldGenerator.generate must report success after the anomaly block is placed")
        if "data.addPosition(name, new WorldPosition2D(x, y))" in anomaly:
            return fail("the legacy X/Y coordinate recording bug is still present")
        if "new int[]{-1, 0, 2}" not in anomaly:
            return fail("the existing anomaly dimension whitelist default must remain unchanged")
        parsed = parse_entries(["-1: 32", "0:0", "7:254", "bad", "8:255", "1:2:3", "0:70"])
        if parsed != {-1: 32, 0: 70, 7: 254}:
            return fail(f"dimension Y-level validation failed: {parsed!r}")

        default_levels = [sample_y(0, offset) for offset in range(60)]
        if default_levels != list(range(4, 64)):
            return fail("the absent-config default no longer matches legacy anomaly heights 4..63")
        for base_y, offsets, expected in (
            (32, (0, 59), (36, 95)),
            (200, (0, 54), (204, 255)),
            (254, (0,), (255,)),
        ):
            values = [sample_y(base_y, offset) for offset in offsets]
            if values != list(expected):
                return fail(f"configured anomaly Y sampling failed for base {base_y}: {values!r}")

    except (OSError, UnicodeError, ValueError, IndexError) as error:
        return fail(str(error))

    print(
        "PASS: anomaly Y-level config preserves legacy default sampling, rejects invalid entries, "
        "and records generated anomaly locations as X/Z."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
