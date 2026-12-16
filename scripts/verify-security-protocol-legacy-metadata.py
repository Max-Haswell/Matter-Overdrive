#!/usr/bin/env python3
"""Guard the legacy Security Protocol API and safe metadata bounds."""

from __future__ import annotations

import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/main/java/matteroverdrive/items/SecurityProtocol.java"
REGISTRY = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveItems.java"
MACHINE = ROOT / "src/main/java/matteroverdrive/machines/MOTileEntityMachine.java"
BUILD = ROOT / "build.gradle"
WORKFLOW = ROOT / ".github/workflows/build-releases.yml"
RESOURCE_ROOT = ROOT / "src/main/resources/assets/mo/textures/items"
VARIANTS = ("empty", "claim", "access", "remove")


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def main() -> int:
    try:
        source = SOURCE.read_text(encoding="utf-8")
        registry = REGISTRY.read_text(encoding="utf-8")
        machine = MACHINE.read_text(encoding="utf-8")
        build = BUILD.read_text(encoding="utf-8")
        workflow = WORKFLOW.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    legacy_api = (
        "public class SecurityProtocol extends MOBaseItem",
        'String[] types = new String[]{"empty", "claim", "access", "remove"};',
        "public SecurityProtocol(String name)",
        "public void registerIcons(IIconRegister iconRegister)",
        "public IIcon getIconFromDamage(int damage)",
        "public String getUnlocalizedName(ItemStack stack)",
        "public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)",
        "public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,",
        "public boolean hasDetails(ItemStack stack)",
        'getTagCompound().getString("Owner")',
        'setString("Owner", player.getGameProfile().getId().toString())',
        "getSafeMetadata(damage)",
        "types[getSafeMetadata(stack.getItemDamage())]",
        "MathHelper.clamp_int(damage, 0, types.length - 1)",
        "if (icons == null)",
        "return itemIcon;",
        "IIcon icon = icons[getSafeMetadata(damage)];",
        "return icon == null ? itemIcon : icon;",
        "getSafeMetadata(stack.getItemDamage()) + 1",
        "if (damage >= types.length)",
        "((MOTileEntityMachine) tileEntity).claim(stack)",
        "((MOTileEntityMachine) tileEntity).unclaim(stack)",
        "stack.stackSize--;",
    )
    missing = [token for token in legacy_api if token not in source]
    if missing:
        return fail(f"Security Protocol legacy API/behavior or bounded metadata is missing: {missing!r}")

    forbidden_apis = ("NonNullList", "EnumHand", "ActionResult", "BlockPos", "getTranslationKey")
    present_forbidden = [token for token in forbidden_apis if token in source]
    if present_forbidden:
        return fail(f"Security Protocol must use the 1.7.10 Item API, not {present_forbidden!r}")
    if "MathHelper.clamp_int(damage, 0, types.length)" in source:
        return fail("Security Protocol's upper metadata bound must be the last valid array index.")

    registry_tokens = (
        "public static SecurityProtocol security_protocol;",
        'security_protocol = new SecurityProtocol("security_protocol");',
        "security_protocol.register();",
    )
    missing_registry = [token for token in registry_tokens if token not in registry]
    if missing_registry:
        return fail(f"Security Protocol's existing registry field/name/registration changed: {missing_registry!r}")

    machine_tokens = (
        "itemStack.getItem() instanceof SecurityProtocol",
        "itemStack.getItemDamage() == 2",
        "public boolean claim(ItemStack security_protocol)",
        "public boolean unclaim(ItemStack security_protocol)",
    )
    missing_machine = [token for token in machine_tokens if token not in machine]
    if missing_machine:
        return fail(f"Security Protocol no longer matches the legacy machine ownership contract: {missing_machine!r}")

    for variant in VARIANTS:
        texture = RESOURCE_ROOT / f"security_protocol_{variant}.png"
        try:
            png = texture.read_bytes()
        except OSError as error:
            return fail(f"Missing Security Protocol icon {texture.relative_to(ROOT)}: {error}")
        if len(png) < 24 or png[:8] != b"\x89PNG\r\n\x1a\n" or png[12:16] != b"IHDR":
            return fail(f"Invalid Security Protocol icon PNG: {texture.relative_to(ROOT)}")
        width, height = struct.unpack(">II", png[16:24])
        if width != 16 or height != 16:
            return fail(f"Expected a 16x16 Security Protocol icon, got {width}x{height} for {variant}.")

    release_tokens = (
        "requiredSecurityProtocolClassPaths",
        "matteroverdrive/items/SecurityProtocol.class",
        "Release is missing the legacy Security Protocol metadata adapter",
        "getSafeMetadata",
        "types",
        "icons",
    )
    missing_release = [token for token in release_tokens if token not in build]
    if missing_release:
        return fail(f"Client/server release packaging guard is missing {missing_release!r}")

    step_name = "Validate legacy Security Protocol metadata bounds"
    if workflow.count(step_name) != 1 or "python3 scripts/verify-security-protocol-legacy-metadata.py" not in workflow:
        return fail("The Security Protocol verifier must run exactly once in the release workflow.")

    print("PASS: Security Protocol keeps its legacy API, registry, owner flow, bounded metadata lookups, and base-icon fallback.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
