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

# The web/PWA icon is the full square source artwork. Use that exact same
# artwork for native legacy/round launcher bitmaps. Do not generate an
# edge-to-edge adaptive foreground: Android's adaptive mask was cropping it.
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
    "Generated native Android launcher icons from the exact full-square "
    "128x128 PWA source; no adaptive foreground crop is used."
)
