#!/usr/bin/env python3
"""Validate legacy texture overrides and their animation sidecars."""

from __future__ import annotations

import json
import struct
import zlib
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
TEXTURE_ROOT = ROOT / "src/main/resources/assets/mo/textures"
ANIMATION_EXPECTATIONS = {
    "blocks/analyzer_front_anim.png": ((16, 96), 4),
    "blocks/recycler_side_anim.png": ((16, 64), 4),
}
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def inspect_png(path: Path) -> tuple[int, int]:
    """Check PNG chunk CRCs and the compressed image stream without Pillow."""
    with path.open("rb") as image:
        if image.read(8) != PNG_SIGNATURE:
            raise ValueError("invalid PNG signature")

        width = height = None
        saw_ihdr = saw_idat = saw_iend = False
        idat_finished = False
        decompressor = zlib.decompressobj()
        decoded_bytes = 0

        while not saw_iend:
            chunk_length = image.read(4)
            if len(chunk_length) != 4:
                raise ValueError("truncated PNG chunk length")
            length = struct.unpack(">I", chunk_length)[0]
            chunk_type = image.read(4)
            if len(chunk_type) != 4:
                raise ValueError("truncated PNG chunk type")
            chunk_data = image.read(length)
            if len(chunk_data) != length:
                raise ValueError(f"truncated {chunk_type.decode('ascii', 'replace')} chunk")
            checksum = image.read(4)
            if len(checksum) != 4:
                raise ValueError("truncated PNG chunk checksum")
            expected_crc = struct.unpack(">I", checksum)[0]
            actual_crc = zlib.crc32(chunk_data, zlib.crc32(chunk_type)) & 0xFFFFFFFF
            if actual_crc != expected_crc:
                raise ValueError(f"bad CRC in {chunk_type.decode('ascii', 'replace')} chunk")

            if not saw_ihdr:
                if chunk_type != b"IHDR" or length != 13:
                    raise ValueError("IHDR must be the first 13-byte chunk")
                width, height = struct.unpack(">II", chunk_data[:8])
                if width == 0 or height == 0:
                    raise ValueError("zero-sized PNG")
                saw_ihdr = True
            elif chunk_type == b"IHDR":
                raise ValueError("duplicate IHDR chunk")

            if chunk_type == b"IDAT":
                if idat_finished:
                    raise ValueError("IDAT chunks must be consecutive")
                saw_idat = True
                decoded_bytes += len(decompressor.decompress(chunk_data))
            else:
                if saw_idat:
                    idat_finished = True
                if chunk_type == b"IEND":
                    if length != 0:
                        raise ValueError("IEND must be empty")
                    saw_iend = True

        decoded_bytes += len(decompressor.flush())
        if not saw_ihdr or not saw_idat or not decompressor.eof or decoded_bytes == 0:
            raise ValueError("incomplete PNG image data")
        if decompressor.unused_data or image.read(1):
            raise ValueError("data found after PNG image stream")

    return width, height


def validate_animation_metadata() -> int:
    checked = 0
    for metadata_path in sorted(TEXTURE_ROOT.rglob("*.png.mcmeta")):
        texture_path = Path(str(metadata_path)[: -len(".mcmeta")])
        if not texture_path.is_file():
            raise ValueError(f"{metadata_path.relative_to(TEXTURE_ROOT)} has no PNG")
        try:
            metadata = json.loads(metadata_path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as error:
            raise ValueError(f"invalid metadata: {metadata_path.relative_to(TEXTURE_ROOT)}: {error}") from error
        animation = metadata.get("animation") if isinstance(metadata, dict) else None
        if not isinstance(animation, dict):
            raise ValueError(f"missing animation object: {metadata_path.relative_to(TEXTURE_ROOT)}")
        frame_time = animation.get("frametime", 1)
        if type(frame_time) is not int or frame_time < 1:
            raise ValueError(f"invalid animation frametime: {metadata_path.relative_to(TEXTURE_ROOT)}")
        checked += 1
    return checked


def main() -> None:
    if not TEXTURE_ROOT.is_dir():
        raise SystemExit(f"Texture root not found: {TEXTURE_ROOT}")

    png_paths = sorted(TEXTURE_ROOT.rglob("*.png"))
    if not png_paths:
        raise SystemExit("No texture PNGs found")

    for path in png_paths:
        try:
            inspect_png(path)
        except (OSError, ValueError, zlib.error, struct.error) as error:
            raise SystemExit(f"Invalid texture {path.relative_to(ROOT)}: {error}") from error

    metadata_count = validate_animation_metadata()
    for relative_path, (expected_dimensions, expected_frametime) in ANIMATION_EXPECTATIONS.items():
        texture = TEXTURE_ROOT / relative_path
        metadata_path = Path(str(texture) + ".mcmeta")
        if not texture.is_file() or not metadata_path.is_file():
            raise SystemExit(f"Missing CE animation resource: {relative_path}")
        try:
            dimensions = inspect_png(texture)
            metadata = json.loads(metadata_path.read_text(encoding="utf-8"))
        except (OSError, ValueError, json.JSONDecodeError, zlib.error, struct.error) as error:
            raise SystemExit(f"Invalid CE animation resource {relative_path}: {error}") from error
        frametime = metadata.get("animation", {}).get("frametime", 1)
        if dimensions != expected_dimensions or frametime != expected_frametime:
            raise SystemExit(
                f"Unexpected animation data for {relative_path}: "
                f"dimensions={dimensions}, frametime={frametime}"
            )

    print(
        f"Validated {len(png_paths)} PNG textures and {metadata_count} animation sidecars; "
        "Analyzer/Recycler CE sheets use a 4-tick frame time."
    )


if __name__ == "__main__":
    main()
