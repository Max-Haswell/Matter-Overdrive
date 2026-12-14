#!/usr/bin/env python3
"""Guard the CE pylon corona/arc particle adaptation to the legacy API."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RENDERER = ROOT / "src/main/java/matteroverdrive/client/render/RenderParticlesHandler.java"
PARTICLE = ROOT / "src/main/java/matteroverdrive/fx/LightningCircle.java"
BEAM = ROOT / "src/main/java/matteroverdrive/fx/PylonLightningBeam.java"
PACKET = ROOT / "src/main/java/matteroverdrive/network/packet/client/PacketSpawnParticle.java"
PYLON = ROOT / "src/main/java/matteroverdrive/machines/dimensional_pylon/TileEntityMachineDimensionalPylon.java"
POWER = ROOT / "src/main/java/matteroverdrive/machines/dimensional_pylon/ComponentPowerGeneration.java"


def require(source: str, fragments: tuple[str, ...], label: str) -> None:
    for fragment in fragments:
        if fragment not in source:
            raise AssertionError(f"{label} is missing {fragment!r}")


def main() -> None:
    renderer = RENDERER.read_text(encoding="utf-8")
    particle = PARTICLE.read_text(encoding="utf-8")
    beam = BEAM.read_text(encoding="utf-8")
    packet = PACKET.read_text(encoding="utf-8")
    pylon = PYLON.read_text(encoding="utf-8")
    power = POWER.read_text(encoding="utf-8")

    require(
        renderer,
        (
            "public enum Blending {\n        Additive,\n        LinesAdditive,\n        Additive2Sided",
            "GL11.glDisable(GL11.GL_TEXTURE_2D)",
            "GL11.glLineWidth(2.0F)",
            "tessellator.startDrawing(GL11.GL_LINES)",
            "GL11.glEnable(GL11.GL_TEXTURE_2D)",
            "GL11.glLineWidth(1.0F)",
        ),
        "Legacy additive line renderer",
    )
    require(
        particle,
        (
            "extends EntityFX",
            "this.particleAge++ >= this.particleMaxAge",
            "tessellator.setColorRGBA_F",
            "tessellator.setBrightness",
            "Math.sin(angle) * scale",
            "Math.cos(angle) * scale",
            "tessellator.addVertex",
        ),
        "Legacy LightningCircle particle",
    )
    require(
        beam,
        (
            "extends EntityFX",
            "double endX",
            "this.length * 10.0D",
            "Math.sin(from * Math.PI) * this.randomness",
            "tessellator.setColorRGBA_F",
            "tessellator.addVertex",
        ),
        "Client-side pylon arc beam",
    )
    require(
        packet,
        (
            'particleType.equalsIgnoreCase("pylon_lightning")',
            "public PacketSpawnParticle(String particleType, double x, double y, double z, int count, int blending)",
            "public PacketSpawnParticle(String particleType, double x, double y, double z, int count, int blending, float size)",
            "buf.readFloat()",
            "buf.readableBytes() >= 24",
            "if (hasEndpoint)",
            "buf.writeDouble(endX)",
            "new PylonLightningBeam",
            "RenderParticlesHandler.Blending.LinesAdditive",
        ),
        "Backward-compatible pylon particle packet",
    )
    require(
        pylon,
        (
            "worldObj.isRemote && isControllerIdentity()",
            "spawnPylonLightningCircle();",
            "@SideOnly(Side.CLIENT)\n    private void spawnPylonLightningCircle()",
            "worldObj.getWorldTime() & 1L",
            "ClientProxy.renderHandler.getRenderParticlesHandler()",
            "RenderParticlesHandler.Blending.LinesAdditive",
            "lightning.setColor(red, green, blue)",
        ),
        "Client-only pylon corona wiring",
    )
    require(
        power,
        (
            'new PacketSpawnParticle("pylon_lightning"',
            "sendToAllAround(",
            "spawnLightningBeam(startX, startY, startZ, targetX, targetY, targetZ)",
            "spawnLightningBeam(startX, startY, startZ, endX, endY, endZ)",
            "other.getMainY() + 1.0D",
            "getMaterial() == Material.iron",
            "endY = targetY + 0.5D",
        ),
        "Server-authoritative pylon arc dispatch",
    )

    # The original additive layer stays ordinal zero because existing base-JAR
    # packets and teleport/shockwave particles address it by numeric index.
    if "public enum Blending {\n        Additive,\n        LinesAdditive" not in renderer:
        raise AssertionError("The legacy Additive particle layer must remain ordinal zero")

    print("CE pylon corona and server-dispatched arc visuals are wired through the legacy additive line layer.")


if __name__ == "__main__":
    main()
