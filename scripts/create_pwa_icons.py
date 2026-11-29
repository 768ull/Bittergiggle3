#!/usr/bin/env python3
"""Create the official original Bittergiggle icon for PWA and Android APK."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "launcher-source" / "console_icon_vita.png"
PWA_OUTPUT = ROOT / "web" / "icons"
ANDROID_RES = ROOT / "pwa-android" / "app" / "src" / "main" / "res"

if not SOURCE.is_file():
    raise SystemExit(
        "Original icon was not extracted. Run scripts/extract_console_launcher_icon.py first."
    )

with Image.open(SOURCE) as source:
    original = source.convert("RGBA")

if original.size != (128, 128):
    raise SystemExit(f"Expected original 128x128 console icon, found {original.size}")

PWA_OUTPUT.mkdir(parents=True, exist_ok=True)
for size in (192, 512):
    original.resize((size, size), Image.Resampling.LANCZOS).save(
        PWA_OUTPUT / f"pwa-{size}.png", format="PNG", optimize=True
    )

for density, size in {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}.items():
    folder = ANDROID_RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = original.resize((size, size), Image.Resampling.LANCZOS)
    icon.save(folder / "ic_launcher.png", format="PNG", optimize=True)
    icon.save(folder / "ic_launcher_round.png", format="PNG", optimize=True)

print("Verified original Bittergiggle icon and generated PWA + Android mipmap icons.")
