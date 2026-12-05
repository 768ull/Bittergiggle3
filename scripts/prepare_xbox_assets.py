#!/usr/bin/env python3
"""Prepare Xbox UWP tile and splash assets from the verified desktop artwork."""
from __future__ import annotations

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "desktop" / "assets"
TARGET = ROOT / "xbox" / "Assets"
BACKGROUND = (8, 11, 9, 255)


def fit(source: Image.Image, size: tuple[int, int], background=BACKGROUND) -> Image.Image:
    canvas = Image.new("RGBA", size, background)
    image = source.convert("RGBA")
    image.thumbnail(size, Image.Resampling.LANCZOS)
    x = (size[0] - image.width) // 2
    y = (size[1] - image.height) // 2
    canvas.alpha_composite(image, (x, y))
    return canvas


def main() -> None:
    icon_path = SOURCE / "Bittergiggle-icon.png"
    artwork_path = SOURCE / "Bittergiggle.png"
    required = [
        SOURCE / "Bittergiggle.ogg",
        SOURCE / "Bittergiggle-Reversed.ogg",
        SOURCE / "Bittergiggle-Cipher.mp3",
        SOURCE / "Bittergiggle-Cipher-Reversed.mp3",
        SOURCE / "Bittergiggle-Video-Original.mp4",
        SOURCE / "Bittergiggle-Video-Original-Art-Reversed-Audio.mp4",
        SOURCE / "Bittergiggle-Video-Inverted.mp4",
        SOURCE / "Bittergiggle-Video-Inverted-Art-Original-Audio.mp4",
    ]
    for path in [icon_path, artwork_path, *required]:
        if not path.is_file() or path.stat().st_size == 0:
            raise SystemExit(f"Required Xbox media asset is missing: {path}")

    for path in required[:2]:
        if path.read_bytes()[:4] != b"OggS":
            raise SystemExit(f"Invalid OGG audio resource: {path.name}")
    for path in required[2:4]:
        data = path.read_bytes()[:2 * 1024 * 1024]
        if not data.startswith(b"ID3") or b"APIC" not in data:
            raise SystemExit(f"MP3 resource is missing ID3/APIC cover art: {path.name}")
    for path in required[4:]:
        with path.open("rb") as stream:
            if stream.read(8)[4:8] != b"ftyp":
                raise SystemExit(f"Invalid MP4 video resource: {path.name}")

    TARGET.mkdir(parents=True, exist_ok=True)
    with Image.open(icon_path) as icon:
        icon = icon.convert("RGBA")
        for name, size in (
            ("Square44x44Logo.png", (44, 44)),
            ("Square150x150Logo.png", (150, 150)),
            ("Square310x310Logo.png", (310, 310)),
            ("Wide310x150Logo.png", (310, 150)),
            ("StoreLogo.png", (50, 50)),
        ):
            fit(icon, size).save(TARGET / name, format="PNG", optimize=True)

    with Image.open(artwork_path) as artwork:
        fit(artwork, (620, 300)).save(
            TARGET / "SplashScreen.png", format="PNG", optimize=True
        )

    print(
        "PASS: Xbox tile/splash graphics prepared; original media, reversed audio, "
        "tagged MP3 files and all four MP4 combinations validated.",
        flush=True,
    )


if __name__ == "__main__":
    main()
