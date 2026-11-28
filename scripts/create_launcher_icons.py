#!/usr/bin/env python3
"""Generate full-frame Android launcher icons from the original PS Vita icon."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "launcher-source/console_icon_vita.png"
RES = ROOT / "app/src/main/res"

if not SOURCE.is_file():
    raise SystemExit(f"Missing original PS Vita icon: {SOURCE}")

original = Image.open(SOURCE).convert("RGBA")
if original.size != (128, 128):
    raise SystemExit(f"Expected 128x128 Vita icon, found {original.size}")


def full_frame(size: int) -> Image.Image:
    # No artificial inset: render the complete console icon edge-to-edge.
    return original.resize((size, size), Image.Resampling.LANCZOS)


for density, size in {
    "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192
}.items():
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = full_frame(size)
    icon.save(folder / "ic_launcher.png", format="PNG", optimize=True)
    icon.save(folder / "ic_launcher_round.png", format="PNG", optimize=True)

folder = RES / "mipmap-xxxhdpi"
full_frame(432).save(folder / "ic_launcher_foreground.png", format="PNG", optimize=True)

print("Generated Android launcher icons from the full 128x128 PS Vita icon with no added inset.")
