#!/usr/bin/env python3
"""Generate dedicated non-adaptive Bittergiggle launcher bitmaps.

These resource names intentionally differ from ic_launcher so Android cannot
resolve an older mipmap-anydpi-v26 adaptive icon ahead of the square PWA art.
"""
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
    icon.save(folder / "bittergiggle_launcher.png", format="PNG", optimize=True)
    icon.save(folder / "bittergiggle_launcher_round.png", format="PNG", optimize=True)

    # Keep legacy bitmap resources populated for older launchers, but the
    # manifest deliberately points only at the dedicated new resource names.
    icon.save(folder / "ic_launcher.png", format="PNG", optimize=True)
    icon.save(folder / "ic_launcher_round.png", format="PNG", optimize=True)

print(
    "Generated dedicated non-adaptive launcher PNGs from the exact original "
    "128x128 PWA artwork at every Android density."
)
