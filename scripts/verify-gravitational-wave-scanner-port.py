#!/usr/bin/env python3
"""Guard the opt-in gravitational-wave scanner port and its legacy API contracts."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    missing = [snippet for snippet in snippets if snippet not in source]
    if missing:
        raise ValueError(f"{label} is missing {missing!r}")


def main() -> int:
    try:
        scanner_api = (JAVA / "api/inventory/IBlockScanner.java").read_text(encoding="utf-8")
        data_pad = (JAVA / "items/DataPad.java").read_text(encoding="utf-8")
        matter_scanner = (JAVA / "items/MatterScanner.java").read_text(encoding="utf-8")
        renderer = (JAVA / "client/render/DimensionalRiftsRender.java").read_text(encoding="utf-8")
        client_proxy = (JAVA / "proxy/ClientProxy.java").read_text(encoding="utf-8")
        rifts = (JAVA / "world/DimensionalRifts.java").read_text(encoding="utf-8")

        require(
            scanner_api,
            (
                "public interface IBlockScanner",
                "MovingObjectPosition getScanningPos(ItemStack itemStack, EntityPlayer player);",
                "boolean destroysBlocks(ItemStack itemStack);",
                "default boolean showsGravitationalWaves(ItemStack itemStack)",
                "return false;",
            ),
            "Binary-compatible IBlockScanner default capability",
        )
        require(
            data_pad,
            (
                "public class DataPad extends MOBaseItem implements IBlockScanner",
                "public boolean showsGravitationalWaves(ItemStack itemStack)",
                'itemStack.getTagCompound().getBoolean("showGravWaves")',
            ),
            "Data Pad NBT opt-in",
        )
        require(
            matter_scanner,
            (
                "public class MatterScanner extends MOBaseItem implements IBlockScanner",
                "public boolean showsGravitationalWaves(ItemStack itemStack)",
            ),
            "Matter Scanner capability implementation",
        )
        if "public boolean showsGravitationalWaves(ItemStack itemStack) {\n        return false;\n    }" not in matter_scanner:
            raise ValueError("MatterScanner must explicitly preserve the CE behavior of not showing gravitational waves.")

        require(
            renderer,
            (
                "public class DimensionalRiftsRender implements IWorldLastRenderer",
                "ItemStack heldItem = player.getHeldItem();",
                "heldItem.getItem() instanceof IBlockScanner",
                "showsGravitationalWaves(heldItem)",
                "private void updateField(World world, int centerX, int centerZ)",
                "world == cachedWorld && centerX == cachedCenterX && centerZ == cachedCenterZ",
                "dimensionalRifts.getValueAt(world,",
                "tessellator.startDrawingQuads();",
                "tessellator.startDrawing(GL11.GL_POINTS);",
                "GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);",
                "GL11.glDepthMask(false);",
                "GL11.glPopAttrib();",
            ),
            "Legacy cached world-last renderer",
        )
        for forbidden in (
            "net.minecraft.util.math.",
            "ItemStack.EMPTY",
            "GlStateManager",
            "GL11.glClear(",
        ):
            if forbidden in renderer:
                raise ValueError(f"Legacy rift renderer must not use incompatible or destructive API/state: {forbidden}")
        if "finally {\n            GL11.glPopMatrix();\n            GL11.glPopAttrib();\n        }" not in renderer:
            raise ValueError("Dimensional-rifts renderer must restore matrix and OpenGL attribute state in finally.")

        require(
            client_proxy,
            (
                "import matteroverdrive.client.render.DimensionalRiftsRender;",
                "renderHandler.addCustomRenderer(new DimensionalRiftsRender());",
            ),
            "Client-only renderer registration",
        )
        if client_proxy.count("renderHandler.addCustomRenderer(new DimensionalRiftsRender());") != 1:
            raise ValueError("Register the optional world renderer exactly once.")
        require(
            rifts,
            (
                "public float getValueAt(World world, int x, int y, int z)",
                "world.getSeed()",
                "Math.pow(noise - 0.45F, 5.0D) * 180.0D",
            ),
            "Legacy dimensional-rift field adapter",
        )

        release_build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_build,
            (
                "def requiredGravitationalWaveScannerClassPaths = [",
                "'matteroverdrive/api/inventory/IBlockScanner.class'",
                "'matteroverdrive/items/DataPad.class'",
                "'matteroverdrive/items/MatterScanner.class'",
                "'matteroverdrive/client/render/DimensionalRiftsRender.class'",
                "'matteroverdrive/proxy/ClientProxy.class'",
                "requiredGravitationalWaveScannerClassPaths.each",
                "'getScanningPos', '(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/util/MovingObjectPosition;'",
                "'destroysBlocks', 'showsGravitationalWaves', '(Lnet/minecraft/item/ItemStack;)Z'",
                "dataPadScannerClassText.contains('showGravWaves')",
                "dimensionalRiftsRendererClassText.contains('getValueAt')",
                "clientProxyClassText.contains('DimensionalRiftsRender')",
            ),
            "Client/server release JAR guards",
        )
        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        if workflow.count("scripts/verify-gravitational-wave-scanner-port.py") != 1:
            raise ValueError("The scanner renderer verifier must run exactly once in the full release workflow.")

    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: Gravitational-wave scanning is opt-in via legacy-compatible IBlockScanner default method and "
        "Data Pad NBT; cached client rendering uses only Forge 1.7.10 APIs."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
