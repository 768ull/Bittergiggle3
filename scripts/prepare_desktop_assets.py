#!/usr/bin/env python3
"""Extract original Vita media and generate a real time-reversed OGG using FFmpeg."""
from __future__ import annotations

import hashlib
import io
import json
import subprocess
import zipfile
from pathlib import Path

import imageio_ffmpeg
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


def run_ffmpeg(ffmpeg: str, args: list[str], label: str) -> None:
    command = [ffmpeg, "-hide_banner", "-loglevel", "error", *args]
    try:
        result = subprocess.run(
            command,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=300,
            check=False,
        )
    except subprocess.TimeoutExpired as exc:
        raise SystemExit(f"FFmpeg timed out while {label}.") from exc
    except OSError as exc:
        raise SystemExit(f"Could not start FFmpeg while {label}: {exc}") from exc
    if result.returncode != 0:
        detail = (result.stderr or result.stdout or "no FFmpeg diagnostic").strip()
        raise SystemExit(f"FFmpeg failed while {label} (exit {result.returncode}): {detail[-5000:]}")


def main() -> None:
    print("Desktop asset preparation: starting.", flush=True)
    if not SOURCE.is_file():
        raise SystemExit(f"Missing original PS Vita VPK: {SOURCE}")

    try:
        ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
    except Exception as exc:
        raise SystemExit(f"Could not locate the platform FFmpeg executable: {exc}") from exc
    if not Path(ffmpeg).is_file():
        raise SystemExit(f"FFmpeg executable was not found: {ffmpeg}")
    print(f"Using FFmpeg executable: {ffmpeg}", flush=True)

    extracted: dict[str, bytes] = {}
    try:
        with zipfile.ZipFile(SOURCE) as archive:
            bad_entry = archive.testzip()
            if bad_entry:
                raise SystemExit(f"VPK archive CRC check failed at: {bad_entry}")
            names = set(archive.namelist())
            for entry, expected in ENTRIES.items():
                if entry not in names:
                    raise SystemExit(f"VPK is missing required original entry: {entry}")
                data = archive.read(entry)
                actual = digest(data)
                if actual != expected:
                    raise SystemExit(f"Hash mismatch for {entry}: expected {expected}, got {actual}")
                extracted[entry] = data
                print(f"Verified {entry}: {len(data):,} bytes, SHA-256 {actual}", flush=True)
    except zipfile.BadZipFile as exc:
        raise SystemExit(f"The original VPK is not a readable ZIP-compatible archive: {exc}") from exc

    print("Validating original image and icon.", flush=True)
    try:
        artwork = Image.open(io.BytesIO(extracted["resources/bittergiggle.png"]))
        artwork.load()
        if artwork.size != (960, 544):
            raise SystemExit(f"Original artwork must be 960x544, got {artwork.size}")
        icon = Image.open(io.BytesIO(extracted["sce_sys/icon0.png"])).convert("RGBA")
        if icon.size != (128, 128):
            raise SystemExit(f"Original PS Vita icon must be 128x128, got {icon.size}")
    except Exception as exc:
        raise SystemExit(f"Could not validate original Vita artwork/icon: {exc}") from exc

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
    print("Original artwork, original OGG and icon saved.", flush=True)

    if original_path.read_bytes()[:4] != b"OggS":
        raise SystemExit("The original soundtrack is not a valid OGG container.")
    print("Generating the reversed soundtrack with FFmpeg.", flush=True)
    run_ffmpeg(
        ffmpeg,
        [
            "-y", "-i", str(original_path),
            "-map", "0:a:0", "-vn",
            "-af", "areverse",
            "-c:a", "libvorbis", "-q:a", "5",
            str(reverse_path),
        ],
        "reversing the original soundtrack",
    )
    if not reverse_path.is_file() or reverse_path.stat().st_size < 64:
        raise SystemExit("FFmpeg did not produce a complete reversed OGG file.")
    if reverse_path.read_bytes()[:4] != b"OggS":
        raise SystemExit("The reversed soundtrack does not have a valid OGG container header.")

    print("Decoding the reversed OGG for validation.", flush=True)
    run_ffmpeg(
        ffmpeg,
        ["-i", str(reverse_path), "-f", "null", "-"],
        "validating the reversed OGG soundtrack",
    )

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
            "method": "FFmpeg decoded audio frames reversed in time; re-encoded as OGG/Vorbis",
            "sha256": digest(reverse_path.read_bytes()),
        },
        "icon": {
            "source": "sce_sys/icon0.png", "source_dimensions": "128x128",
            "sha256": digest(extracted["sce_sys/icon0.png"]),
            "desktop_dimensions": "512x512", "full_frame_no_crop": True,
        },
    }
    (ASSETS / "asset-manifest.json").write_text(
        json.dumps(manifest, indent=2) + "\n", encoding="utf-8"
    )
    print(
        "PASS: desktop assets prepared; original art/audio preserved byte-for-byte "
        "and reversed OGG generated and decoded successfully.",
        flush=True,
    )


if __name__ == "__main__":
    main()
