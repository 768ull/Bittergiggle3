#!/usr/bin/env python3
"""Generate native Android launcher bitmaps from the exact original PWA icon."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "launcher-source/console_icon_vita.png"
RES = ROOT / "app/src/main/res"

if not SOURCE.is_file():
    raise SystemExit(f"Missing original PS Vita icon: {SOURCE}")

with Image.open(SOURCE) as handle:
    original = handle.convert("RGBA")

if original.size != (128, 128):
    raise SystemExit(f"Expected 128x128 Vita icon, found {original.size}")

# The PWA uses this full-square source artwork directly. Use that same
# square bitmap for Android's standard and round launcher resources.
# Do not generate an adaptive foreground: Android's adaptive mask cropped it.
for density, size in {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}.items():
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = original.resize((size, size), Image.Resampling.LANCZOS)
    icon.save(folder / "ic_launcher.png", format="PNG", optimize=True)
    icon.save(folder / "ic_launcher_round.png", format="PNG", optimize=True)

print(
    "Generated standard and round native icons from the exact full-square "
    "PWA source; no adaptive foreground is generated."
)
