#!/usr/bin/env python3
"""Create square PWA icons from the web edition's generated artwork."""
from pathlib import Path
from PIL import Image, ImageOps, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "web" / "assets" / "bittergiggle_background.png"
OUTPUT = ROOT / "web" / "icons"


def make_icon(size: int) -> None:
    if not SOURCE.is_file():
        raise SystemExit(f"Missing PWA icon source: {SOURCE}")

    OUTPUT.mkdir(parents=True, exist_ok=True)
    with Image.open(SOURCE) as source:
        image = ImageOps.exif_transpose(source).convert("RGB")

    # Keep the artwork centered and square so Android can apply its icon mask.
    icon = ImageOps.fit(
        image,
        (size, size),
        method=Image.Resampling.LANCZOS,
        centering=(0.5, 0.5),
    )
    icon.save(OUTPUT / f"pwa-{size}.png", format="PNG", optimize=True)


if __name__ == "__main__":
    make_icon(192)
    make_icon(512)
    print("Created PWA icons: 192x192 and 512x512")
