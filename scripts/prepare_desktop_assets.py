#!/usr/bin/env python3
"""Extract the byte-for-byte original Vita media and derive the reverse track."""
from __future__ import annotations

import hashlib
import io
import json
import zipfile
from pathlib import Path

import numpy as np
import soundfile as sf
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "bittergiggle (1).vpk"
ASSETS = ROOT / "desktop" / "assets"
ENTRIES = {
    "resources/bittergiggle.png": "229f34de44d301b11a7b51e6b75d32a810347d1a29058dc4f38fe77897fa2cad",
    "resources/music.ogg": "11d5bc3a9182a8e87ff37200ba6c17e9018d051aff4fed2e378b07abf47aa46a",
    "sce_sys/icon0.png": "3c53f6cf03d7ee7d9dfa0a91cdee8f2854849019b3c8bff2751858c768c62ced",
}


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def main() -> None:
    if not SOURCE.is_file():
        raise SystemExit(f"Missing original PS Vita VPK: {SOURCE}")

    extracted: dict[str, bytes] = {}
    with zipfile.ZipFile(SOURCE) as archive:
        names = set(archive.namelist())
        for entry, expected in ENTRIES.items():
            if entry not in names:
                raise SystemExit(f"VPK is missing required original entry: {entry}")
            data = archive.read(entry)
            actual = digest(data)
            if actual != expected:
                raise SystemExit(f"Hash mismatch for {entry}: expected {expected}, got {actual}")
            extracted[entry] = data
            print(f"Verified {entry}: {len(data):,} bytes, SHA-256 {actual}")

    artwork = Image.open(io.BytesIO(extracted["resources/bittergiggle.png"]))
    artwork.load()
    if artwork.size != (960, 544):
        raise SystemExit(f"Original artwork must be 960x544, got {artwork.size}")
    icon = Image.open(io.BytesIO(extracted["sce_sys/icon0.png"])).convert("RGBA")
    if icon.size != (128, 128):
        raise SystemExit(f"Original PS Vita icon must be 128x128, got {icon.size}")

    ASSETS.mkdir(parents=True, exist_ok=True)
    artwork_path = ASSETS / "Bittergiggle.png"
    original_path = ASSETS / "Bittergiggle.ogg"
    reverse_path = ASSETS / "Bittergiggle-Reversed.ogg"
    artwork_path.write_bytes(extracted["resources/bittergiggle.png"])
    original_path.write_bytes(extracted["resources/music.ogg"])
    icon.resize((512, 512), Image.Resampling.LANCZOS).save(
        ASSETS / "Bittergiggle-icon.png", format="PNG", optimize=True
    )
    icon.save(
        ASSETS / "Bittergiggle.ico", format="ICO",
        sizes=[(size, size) for size in (16, 24, 32, 48, 64, 128, 256)],
    )

    # Reverse complete decoded audio frames, not the compressed OGG bytes.
    samples, sample_rate = sf.read(str(original_path), dtype="float32", always_2d=True)
    if samples.size == 0 or sample_rate <= 0:
        raise SystemExit("The original OGG soundtrack could not be decoded")
    reversed_samples = np.ascontiguousarray(samples[::-1, :])
    sf.write(str(reverse_path), reversed_samples, sample_rate, format="OGG", subtype="VORBIS")
    reverse_info = sf.info(str(reverse_path))
    if reverse_info.frames <= 0 or reverse_info.samplerate != sample_rate:
        raise SystemExit("The inverted OGG soundtrack failed its validation")

    manifest = {
        "version": "2.0.0",
        "artwork": {
            "file": "Bittergiggle.png", "source": "resources/bittergiggle.png",
            "dimensions": "960x544", "sha256": digest(extracted["resources/bittergiggle.png"]),
            "byte_for_byte_original": True,
        },
        "soundtrack_original": {
            "file": "Bittergiggle.ogg", "source": "resources/music.ogg",
            "sha256": digest(extracted["resources/music.ogg"]), "byte_for_byte_original": True,
        },
        "soundtrack_reversed": {
            "file": "Bittergiggle-Reversed.ogg", "derived_from": "Bittergiggle.ogg",
            "method": "decoded audio frames reversed in time; re-encoded as OGG/Vorbis",
            "sample_rate": int(sample_rate), "channels": int(reverse_info.channels),
            "frames": int(reverse_info.frames), "sha256": digest(reverse_path.read_bytes()),
        },
        "icon": {
            "source": "sce_sys/icon0.png", "source_dimensions": "128x128",
            "sha256": digest(extracted["sce_sys/icon0.png"]),
            "desktop_dimensions": "512x512", "full_frame_no_crop": True,
        },
    }
    (ASSETS / "asset-manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print("Desktop assets prepared. Original artwork and soundtrack are byte-for-byte copies; reverse soundtrack created by reversing decoded audio frames.")


if __name__ == "__main__":
    main()
