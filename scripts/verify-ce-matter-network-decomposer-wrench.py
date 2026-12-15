#!/usr/bin/env python3
"""Static regression checks for legacy-compatible CE item/API adapters."""

from __future__ import annotations

import math
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def require(path: Path, *tokens: str) -> str:
    source = path.read_text(encoding="utf-8")
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{path.relative_to(ROOT)} is missing {missing}")
    return source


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


def pack_coordinates(x: int, y: int, z: int) -> int:
    mask = 0x3FFFFFF
    return ((x & mask) << 38) | ((z & mask) << 12) | (y & 0xFFF)


def sign_extend(value: int, bits: int) -> int:
    sign = 1 << (bits - 1)
    return (value & (sign - 1)) - (value & sign)


def unpack_coordinates(packed: int) -> tuple[int, int, int]:
    x = sign_extend((packed >> 38) & 0x3FFFFFF, 26)
    z = sign_extend((packed >> 12) & 0x3FFFFFF, 26)
    y = packed & 0xFFF
    return x, y, z


def split_long(packed: int) -> tuple[int, int]:
    return (packed >> 32) & 0xFFFFFFFF, packed & 0xFFFFFFFF


def join_long(high: int, low: int) -> int:
    return ((high & 0xFFFFFFFF) << 32) | (low & 0xFFFFFFFF)


def count_affordable_items(
    free_matter: float, stored_energy: int, matter_per_item: float,
    energy_per_item: int, input_count: int,
) -> int:
    if free_matter < matter_per_item or stored_energy < energy_per_item:
        return 0
    count_by_matter = math.floor(free_matter / matter_per_item)
    count_by_energy = stored_energy // energy_per_item
    return min(input_count, count_by_matter, count_by_energy)


def class_utf8_entries(class_bytes: bytes) -> set[str]:
    if class_bytes[:4] != bytes((0xCA, 0xFE, 0xBA, 0xBE)):
        raise AssertionError("Invalid Java class file in the legacy Matter Overdrive jar")

    constant_pool_count = int.from_bytes(class_bytes[8:10], "big")
    cursor = 10
    entries: set[str] = set()
    index = 1
    while index < constant_pool_count:
        tag = class_bytes[cursor]
        cursor += 1
        if tag == 1:  # CONSTANT_Utf8
            length = int.from_bytes(class_bytes[cursor : cursor + 2], "big")
            cursor += 2
            entries.add(class_bytes[cursor : cursor + length].decode("utf-8", "replace"))
            cursor += length
        elif tag in (3, 4):  # CONSTANT_Integer / CONSTANT_Float
            cursor += 4
        elif tag in (5, 6):  # CONSTANT_Long / CONSTANT_Double
            cursor += 8
            index += 1
        elif tag in (7, 8, 16, 19, 20):
            cursor += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            cursor += 4
        elif tag == 15:
            cursor += 3
        else:
            raise AssertionError(f"Unknown constant-pool tag {tag} in a legacy class file")
        index += 1
    return entries


def verify_legacy_binary_filter_consumers() -> None:
    expected_classes = {
        "matteroverdrive/api/network/IMatterNetworkFilter.class",
        "matteroverdrive/items/NetworkFlashDrive.class",
        "matteroverdrive/matter_network/components/MatterNetworkComponentClient.class",
        "matteroverdrive/util/MatterNetworkHelper.class",
    }
    for jar_name in ("mo-1.2-dev.jar", "mo-1.2.jar"):
        jar_path = ROOT / "lib" / jar_name
        if not jar_path.is_file():
            raise AssertionError(f"Missing legacy base jar required for API audit: {jar_path.relative_to(ROOT)}")
        with ZipFile(jar_path) as archive:
            actual_classes = {
                name
                for name in archive.namelist()
                if name.endswith(".class") and "CONNECTIONS" in class_utf8_entries(archive.read(name))
            }
        if actual_classes != expected_classes:
            unexpected = sorted(actual_classes - expected_classes)
            missing = sorted(expected_classes - actual_classes)
            raise AssertionError(
                f"Unexpected {jar_name} Matter Network filter binary consumers; "
                f"unreviewed={unexpected}, expected-but-missing={missing}"
            )

    for overlay in (
        JAVA / "items/NetworkFlashDrive.java",
        JAVA / "matter_network/components/MatterNetworkComponentClient.java",
        JAVA / "util/MatterNetworkHelper.java",
    ):
        if not overlay.is_file():
            raise AssertionError(f"Missing source adapter for a legacy binary consumer: {overlay.relative_to(ROOT)}")


def main() -> None:
    verify_legacy_binary_filter_consumers()

    filter_helper_path = JAVA / "util/MatterNetworkFilterHelper.java"
    filter_helper = require(
        filter_helper_path,
        "Constants.NBT.TAG_INT_ARRAY",
        "filter.getIntArray(IMatterNetworkFilter.CONNECTIONS_TAG)",
        "filter.getTagList(IMatterNetworkFilter.CONNECTIONS_TAG, Constants.NBT.TAG_COMPOUND)",
        "filter.setIntArray(IMatterNetworkFilter.CONNECTIONS_TAG, packedPositions)",
        "((long) packedPositions[i] << 32) | (packedPositions[i + 1] & 0xFFFFFFFFL)",
        "packedPositions[i * 2] = (int) (packed >>> 32)",
        "packedPositions[i * 2 + 1] = (int) packed",
        "position.x & XZ_MASK",
        "position.z & XZ_MASK",
        "position.y & Y_MASK",
        "packed >> 38",
        "(packed >> 12) & XZ_MASK",
        "z >= (1 << 25)",
        "sameCoordinates(BlockPos first, BlockPos second)",
    )
    if "net.minecraft.util.math" in filter_helper:
        raise AssertionError("The filter adapter must compile against the 1.7.10 API")

    for coordinates in (
        (0, 0, 0),
        (123456, 255, -654321),
        (-1, 64, -1),
        (33554431, 4095, -33554432),
        (-33554432, 0, 33554431),
    ):
        packed = pack_coordinates(*coordinates)
        if unpack_coordinates(join_long(*split_long(packed))) != coordinates:
            raise AssertionError(f"Packed/int-array coordinate round-trip failed for {coordinates}")

    network_component = require(
        JAVA / "matter_network/components/MatterNetworkComponentClient.java",
        "MatterNetworkFilterHelper.contains(packet.getFilter(), getPosition())",
        "public void queuePacket(MatterNetworkPacket packet, ForgeDirection from)",
        "getPacketQueue(0).queue(packet)",
        "packetQueue.writeToNBT(nbt)",
    )
    can_perform = method_body(network_component, "public boolean canPreform(MatterNetworkPacket packet)")
    if "packet.getFilter() != null" not in can_perform:
        raise AssertionError("Unfiltered Matter Network packets must retain their previous pass-through behavior")

    network_helper = require(
        JAVA / "util/MatterNetworkHelper.java",
        "getFilterFromPositions(BlockPos... positions)",
        "addPositionsToFilter(NBTTagCompound filter, BlockPos... positions)",
        "MatterNetworkFilterHelper.writePositions(tagCompound, entries)",
        "MatterNetworkFilterHelper.writePositions(filter, entries)",
        "broadcastPacketInDirection(World world, MatterNetworkPacket packet",
        "if (c.canPreform(packet))",
        "c.queuePacket(packet, oppositeDirection)",
        "respondToRequest(World world, IMatterNetworkConnection sender",
    )
    if "getTagList(IMatterNetworkFilter.CONNECTIONS_TAG" in network_helper:
        raise AssertionError("Filter creation helpers should emit the compact legacy-compatible representation")

    flash_drive = require(
        JAVA / "items/NetworkFlashDrive.java",
        "extends FlashDrive implements IMatterNetworkFilter",
        "NetworkFlashDrive(String name, Color color)",
        "MatterNetworkFilterHelper.getPositions(itemStack.getTagCompound())",
        "MatterNetworkFilterHelper.writePositions(itemStack.getTagCompound(), positions)",
        "MatterNetworkFilterHelper.sameCoordinates",
        "public NBTTagCompound getFilter(ItemStack stack)",
    )
    if "net.minecraft.util.math" in flash_drive or "NBTTagLong" in flash_drive:
        raise AssertionError("Network Flash Drive must use the legacy-coordinate adapter, not 1.12-only types")

    decomposer = require(
        JAVA / "items/PortableDecomposer.java",
        "PortableDecomposer(String name, int capacity, int chargeSpeed,",
        "handler.fill(ForgeDirection.getOrientation(side), fluidStack, false)",
        "new FluidStack(MatterOverdriveFluids.matterPlasma, simulatedFill)",
        "handler.fill(ForgeDirection.getOrientation(side), committedFluid, true)",
        "Math.min(simulatedFill, filled)",
        "getStoredMatter(itemStack) - filled",
        "tag.hasKey(\"Matter\", Constants.NBT.TAG_FLOAT)",
        "tag.getInteger(\"Matter\")",
        "energyStored < energyPerItem",
        "float freeMatter = getMaxMatter(decomposer) - getStoredMatter(decomposer)",
        "int countByMatter = (int) Math.floor(freeMatter / matterPerItem)",
        "int countByEnergy = energyStored / energyPerItem",
        "Math.min(itemStack.stackSize, Math.min(countByMatter, countByEnergy))",
        "energyStored - itemsTaken * energyPerItem",
        "getStoredMatter(decomposer) + itemsTaken * matterPerItem",
        "itemStack.stackSize = Math.max(0, itemStack.stackSize - itemsTaken)",
    )
    fluid_use = method_body(decomposer, "public boolean onItemUse(ItemStack itemStack")
    if "world.isRemote" not in fluid_use:
        raise AssertionError("Portable Decomposer fluid transfer must remain server-authoritative")
    simulation_index = fluid_use.index("handler.fill(ForgeDirection.getOrientation(side), fluidStack, false)")
    commit_index = fluid_use.index("handler.fill(ForgeDirection.getOrientation(side), committedFluid, true)")
    consume_index = fluid_use.index("getStoredMatter(itemStack) - filled")
    if not simulation_index < commit_index < consume_index:
        raise AssertionError("Matter must only be deducted after the destination commits the simulated fluid amount")

    decomposer_cases = (
        ((0.5, 2, 0.5, 2, 1), 1),  # exactly sufficient RF and capacity
        ((0.5, 1, 0.5, 2, 1), 0),  # insufficient RF
        ((1.25, 20, 0.5, 2, 5), 2),  # capacity limit retains the fraction
        ((0.25, 20, 0.5, 2, 5), 0),  # less than one item's capacity
    )
    for arguments, expected in decomposer_cases:
        if count_affordable_items(*arguments) != expected:
            raise AssertionError(f"Portable Decomposer accounting case failed: {arguments}")

    wrench = require(
        JAVA / "items/Wrench.java",
        "import matteroverdrive.api.wrench.IWrenchable;",
        "block instanceof IWrenchable",
        "PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK",
        "event.useBlock == Event.Result.DENY",
        "event.useItem == Event.Result.DENY",
        "dismantleable.dismantleBlock(player, world, x, y, z, false)",
        "block.rotateBlock(world, x, y, z, ForgeDirection.getOrientation(side))",
        "TileEntityChest masterChest",
    )
    if "net.minecraft.util.math" in wrench:
        raise AssertionError("Wrench must stay on the legacy 1.7.10 interaction API")

    pylon = require(
        JAVA / "blocks/BlockPylon.java",
        "import matteroverdrive.api.wrench.IWrenchable;",
        "implements IWrenchable",
        "public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis)",
        "public boolean onWrenchHit(ItemStack stack, EntityPlayer player, World world,",
        "tryFormStructure(world, x, y, z)",
    )
    if "IDismantleable" in pylon:
        raise AssertionError("Pylon must not be made dismantleable as part of the wrench callback port")

    print(
        "Matter Network compact/legacy filter serialization and binary consumers, Portable Decomposer fluid "
        "and energy accounting, and the 1.7.10 wrench callback passed static regression checks."
    )


if __name__ == "__main__":
    main()
