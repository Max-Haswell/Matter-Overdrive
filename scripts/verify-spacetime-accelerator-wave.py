#!/usr/bin/env python3
"""Guard the CE Spacetime Accelerator's legacy-compatible active wave effect."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BLOCK = ROOT / "src/main/java/matteroverdrive/blocks/BlockSpacetimeAccelerator.java"
BLOCK_REGISTRATION = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java"
TILE = ROOT / "src/main/java/matteroverdrive/tile/TileEntityMachineSpacetimeAccelerator.java"
RENDERER = ROOT / "src/main/java/matteroverdrive/client/render/RenderParticlesHandler.java"
EN = ROOT / "src/main/resources/assets/mo/lang/en_US.lang"
RU = ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang"


def require(source: str, fragments: tuple[str, ...], label: str) -> None:
    for fragment in fragments:
        if fragment not in source:
            raise AssertionError(f"{label} is missing {fragment!r}")


def main() -> None:
    block = BLOCK.read_text(encoding="utf-8")
    registration = BLOCK_REGISTRATION.read_text(encoding="utf-8")
    tile = TILE.read_text(encoding="utf-8")
    renderer = RENDERER.read_text(encoding="utf-8")
    en = EN.read_text(encoding="utf-8")
    ru = RU.read_text(encoding="utf-8")

    require(
        block,
        (
            "public boolean showWave = true;",
            'config.getMachineBool(getUnlocalizedName(), "wave_particle", true,',
        ),
        "Spacetime Accelerator wave configuration",
    )
    require(
        registration,
        "MatterOverdrive.configHandler.subscribe(spacetimeAccelerator);",
        "Spacetime Accelerator config subscription",
    )
    require(
        tile,
        (
            "private static final int MIN_WAVE_INTERVAL_TICKS = 20;",
            "if (worldObj.isRemote)",
            "block != null && block.showWave",
            "Math.max(getSpeed(), MIN_WAVE_INTERVAL_TICKS)",
            "@SideOnly(Side.CLIENT)\n    private void spawnWaveParticle()",
            "new ShockwaveParticle(worldObj, xCoord + 0.5D, yCoord + 0.2D,",
            "particle.setRBGColorF(0.2F, 0.306F, 0.471F);",
            "RenderParticlesHandler.Blending.Additive2Sided",
            "if (isActive()) {\n            modifyEnergyStored(-getEnergyUsage());",
        ),
        "Client-only legacy wave particle wiring",
    )
    require(
        renderer,
        (
            "public enum Blending {\n        Additive,\n        LinesAdditive,\n        Additive2Sided",
            "GL11.glIsEnabled(GL11.GL_CULL_FACE)",
            "GL11.glDisable(GL11.GL_CULL_FACE)",
            "if (restoreCullFace)",
            "GL11.glEnable(GL11.GL_CULL_FACE)",
        ),
        "Two-sided additive wave rendering",
    )
    require(en, ("tile.spacetime_accelerator.config.wave_particle=",), "English wave option")
    require(ru, ("tile.spacetime_accelerator.config.wave_particle=",), "Russian wave option")

    print(
        "CE Spacetime Accelerator active wave is client-only, configurable, "
        "rate-limited, and uses an ordinal-safe two-sided additive layer."
    )


if __name__ == "__main__":
    main()
