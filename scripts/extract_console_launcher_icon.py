#!/usr/bin/env python3
"""Copy the exact square launcher icon embedded in the original PS Vita VPK."""

from __future__ import annotations

import hashlib
import io
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = ROOT / "bittergiggle (1).vpk"
ENTRY = "sce_sys/icon0.png"
TARGET = ROOT / "launcher-source" / "console_icon_vita.png"
EXPECTED_SHA256 = "3c53f6cf03d7ee7d9dfa0a91cdee8f2854849019b3c8bff2751858c768c62ced"


def main() -> None:
    if not PACKAGE.is_file():
        raise SystemExit(f"Missing original console package: {PACKAGE}")

    with zipfile.ZipFile(PACKAGE) as archive:
        try:
            icon_bytes = archive.read(ENTRY)
        except KeyError as exc:
            raise SystemExit(f"VPK does not contain the expected {ENTRY}") from exc

    digest = hashlib.sha256(icon_bytes).hexdigest()
    if digest != EXPECTED_SHA256:
        raise SystemExit(
            "The PS Vita icon has changed from the audited source. "
            f"Expected {EXPECTED_SHA256}, found {digest}; review the new candidate before using it."
        )

    with Image.open(io.BytesIO(icon_bytes)) as icon:
        icon.verify()
    with Image.open(io.BytesIO(icon_bytes)) as icon:
        if icon.size != (128, 128):
            raise SystemExit(f"Expected a 128x128 square Vita icon, found {icon.size}")

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    TARGET.write_bytes(icon_bytes)
    print(
        f"Extracted original PS Vita launcher icon: {ENTRY} -> "
        f"{TARGET.relative_to(ROOT)} | 128x128 | {len(icon_bytes)} bytes | sha256={digest}"
    )


if __name__ == "__main__":
    main()
