#!/usr/bin/env python3
"""Fetch and prepare the Light Electronic album artwork used for Cipher."""
from __future__ import annotations

import io
from pathlib import Path
from urllib.request import Request, urlopen

from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "build" / "cipher_cover"
ORIGINAL = OUTPUT / "Light-Electronic-Cover.jpg"
INVERTED = OUTPUT / "Light-Electronic-Cover-Inverted.jpg"
COVER_URL = (
    "https://is1-ssl.mzstatic.com/image/thumb/Music115/v4/25/16/cb/"
    "2516cbdd-2bf8-aa89-cb5e-2604ef7316a7/5054316131878_cover.jpg/"
    "1425x1425bb.jpg"
)


def prepare_cipher_cover() -> tuple[Path, Path]:
    OUTPUT.mkdir(parents=True, exist_ok=True)
    request = Request(
        COVER_URL,
        headers={"User-Agent": "Bittergiggle-Asset-Builder/1.0"},
    )
    try:
        with urlopen(request, timeout=45) as response:
            content_type = response.headers.get("Content-Type", "").lower()
            data = response.read(12 * 1024 * 1024 + 1)
    except Exception as exc:
        raise SystemExit(f"Could not download the Cipher album artwork: {exc}") from exc

    if len(data) < 4096 or len(data) > 12 * 1024 * 1024:
        raise SystemExit("The downloaded Cipher album artwork has an invalid size.")
    if content_type and "image/" not in content_type:
        raise SystemExit(f"Unexpected album artwork content type: {content_type}")

    try:
        with Image.open(io.BytesIO(data)) as source:
            source.load()
            image = ImageOps.exif_transpose(source).convert("RGB")
    except Exception as exc:
        raise SystemExit(f"The Cipher album artwork is not a readable image: {exc}") from exc

    if image.width != image.height or image.width < 640:
        raise SystemExit(f"Album artwork must be square and at least 640px; got {image.size}.")

    image.save(ORIGINAL, format="JPEG", quality=96, optimize=True, progressive=True)
    ImageOps.mirror(image).save(INVERTED, format="JPEG", quality=96, optimize=True, progressive=True)
    print(
        f"PASS: Light Electronic artwork prepared ({image.width}x{image.height}); "
        "horizontally mirrored artwork generated for reversed audio.",
        flush=True,
    )
    return ORIGINAL, INVERTED


if __name__ == "__main__":
    prepare_cipher_cover()
