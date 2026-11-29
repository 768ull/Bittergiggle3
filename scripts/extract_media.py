#!/usr/bin/env python3
"""Find and package the original Bittergiggle artwork and background music."""

from __future__ import annotations

import hashlib
import io
import math
import os
import shutil
import struct
import subprocess
import sys
import tempfile
import zipfile
from xml.sax.saxutils import escape
from pathlib import Path

from prepare_cipher_cover import prepare_cipher_cover

try:
    from PIL import Image, ImageOps, ImageDraw
except ImportError as exc:
    raise SystemExit("Pillow is required: python -m pip install Pillow") from exc

ROOT = Path(__file__).resolve().parents[1]
WORK = ROOT / "build" / "bittergiggle_asset_scan"
CANDIDATE_DIR = WORK / "candidates"
REPORT: list[str] = []
IMAGES: list[dict] = []
AUDIOS: list[dict] = []
SEEN_ARCHIVES: set[str] = set()
MAX_MEMBER = 160 * 1024 * 1024

IMAGE_EXTS = {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif", ".tif", ".tiff", ".tga"}
AUDIO_EXTS = {".mp3", ".ogg", ".oga", ".wav", ".m4a", ".aac", ".flac", ".opus", ".wma", ".aiff", ".aif"}


def note(message: str) -> None:
    REPORT.append(message)
    print(message, flush=True)


def detect_kind(data: bytes, name: str) -> str | None:
    ext = Path(name).suffix.lower()
    if data.startswith(b"\x89PNG\r\n\x1a\n") or ext == ".png":
        return "image"
    if data.startswith(b"\xff\xd8\xff") or ext in {".jpg", ".jpeg"}:
        return "image"
    if data.startswith(b"RIFF") and data[8:12] == b"WEBP" or ext == ".webp":
        return "image"
    if data.startswith(b"BM") or ext == ".bmp":
        return "image"
    if ext in {".gif"} and data.startswith((b"GIF87a", b"GIF89a")):
        return "image"
    if ext in {".tif", ".tiff", ".tga"}:
        return "image"

    if data.startswith(b"OggS") or ext in {".ogg", ".oga", ".opus"}:
        return "audio"
    if data.startswith(b"RIFF") and data[8:12] == b"WAVE" or ext == ".wav":
        return "audio"
    if data.startswith(b"fLaC") or ext == ".flac":
        return "audio"
    if data.startswith(b"ID3") or ext == ".mp3":
        return "audio"
    if data.startswith(b"FORM") and data[8:12] in {b"AIFF", b"AIFC"} or ext in {".aiff", ".aif"}:
        return "audio"
    if data[4:8] == b"ftyp" or ext in {".m4a", ".aac", ".wma"}:
        return "audio"
    if len(data) > 2 and data[0] == 0xFF and (data[1] & 0xE0) == 0xE0 and ext in {".mp3", ".aac"}:
        return "audio"
    return None


def save_candidate(name: str, data: bytes) -> None:
    if not data or len(data) > MAX_MEMBER:
        return
    kind = detect_kind(data, name)
    if kind is None:
        return
    digest = hashlib.sha1((name + str(len(data))).encode("utf-8", "ignore") + data[:64]).hexdigest()[:12]
    safe_name = "".join(ch if ch.isalnum() or ch in "._-" else "_" for ch in Path(name).name)[:90]
    target = CANDIDATE_DIR / f"{digest}_{safe_name}"
    if target.exists():
        return
    target.write_bytes(data)
    candidate = {
        "path": target,
        "name": name,
        "size": len(data),
        "kind": kind,
        "sha256": hashlib.sha256(data).hexdigest(),
    }
    (IMAGES if kind == "image" else AUDIOS).append(candidate)
    note(
        f"  media: {kind:5s} | {len(data):>9,} bytes | "
        f"sha256={candidate['sha256']} | {name}"
    )


def read_cstring(buf: bytes, pos: int, limit: int) -> tuple[str, int]:
    end = buf.find(b"\0", pos, limit)
    if end < 0:
        raise ValueError("VPK string terminator missing")
    return buf[pos:end].decode("utf-8", "replace"), end + 1


def extract_vpk(data: bytes, label: str, companions: dict[str, bytes] | None = None) -> None:
    if len(data) < 12 or data[:4] != struct.pack("<I", 0x55AA1234):
        return
    companions = companions or {}
    version, tree_size = struct.unpack_from("<II", data, 4)
    if version not in (1, 2):
        note(f"VPK ignored (unsupported version {version}): {label}")
        return
    header_size = 12 if version == 1 else 28
    if len(data) < header_size or header_size + tree_size > len(data):
        note(f"VPK appears truncated: {label}")
        return

    cursor = header_size
    tree_end = header_size + tree_size
    inline_base = tree_end
    count = 0
    try:
        while cursor < tree_end:
            extension, cursor = read_cstring(data, cursor, tree_end)
            if not extension:
                break
            while cursor < tree_end:
                folder, cursor = read_cstring(data, cursor, tree_end)
                if not folder:
                    break
                while cursor < tree_end:
                    filename, cursor = read_cstring(data, cursor, tree_end)
                    if not filename:
                        break
                    if cursor + 18 > tree_end:
                        raise ValueError("VPK entry header truncated")
                    crc, preload_len, archive_index, entry_offset, entry_length, terminator = struct.unpack_from(
                        "<IHHIIH", data, cursor
                    )
                    cursor += 18
                    if terminator != 0xFFFF:
                        raise ValueError("VPK entry terminator invalid")
                    preload = data[cursor:cursor + preload_len]
                    cursor += preload_len
                    if extension == " ":
                        full_name = filename
                    else:
                        full_name = filename + "." + extension
                    if folder not in (" ", " ", "") and folder != " ":
                        full_name = folder.replace("\\", "/") + "/" + full_name

                    payload = b""
                    if archive_index == 0x7FFF:
                        start = inline_base + entry_offset
                        payload = data[start:start + entry_length]
                    else:
                        stem = Path(label).stem
                        companion_names = [
                            f"{stem}_{archive_index:03d}.vpk",
                            f"{stem}_dir_{archive_index:03d}.vpk",
                        ]
                        companion = next((companions[n] for n in companion_names if n in companions), None)
                        if companion is not None:
                            payload = companion[entry_offset:entry_offset + entry_length]
                    if len(payload) == entry_length:
                        save_candidate(f"{label}!/{full_name}", preload + payload)
                        count += 1
    except Exception as exc:
        note(f"VPK parser note for {label}: {exc}")
    note(f"VPK indexed: {label} (v{version}, {count} inline/available files)")


def extract_wad(data: bytes, label: str) -> None:
    if len(data) < 12 or data[:4] not in (b"IWAD", b"PWAD"):
        return
    count, directory_offset = struct.unpack_from("<ii", data, 4)
    if count < 0 or count > 250000 or directory_offset < 0 or directory_offset + count * 16 > len(data):
        note(f"WAD directory invalid: {label}")
        return
    found = 0
    for index in range(count):
        offset, size, raw_name = struct.unpack_from("<ii8s", data, directory_offset + index * 16)
        if offset < 0 or size < 0 or offset + size > len(data) or size == 0:
            continue
        lump_name = raw_name.split(b"\0", 1)[0].decode("ascii", "replace")
        lump = data[offset:offset + size]
        before = len(IMAGES) + len(AUDIOS)
        save_candidate(f"{label}!/{lump_name}", lump)
        found += (len(IMAGES) + len(AUDIOS) > before)
    note(f"WAD indexed: {label} ({count} lumps, {found} standard image/audio lumps detected)")


def scan_embedded_media(data: bytes, label: str) -> None:
    """Recover common media streams embedded in nonstandard containers."""
    markers = [
        (b"\x89PNG\r\n\x1a\n", "image", ".png"),
        (b"\xff\xd8\xff", "image", ".jpg"),
        (b"OggS", "audio", ".ogg"),
        (b"ID3", "audio", ".mp3"),
        (b"fLaC", "audio", ".flac"),
        (b"RIFF", "container", ".riff"),
    ]
    positions = []
    for marker, kind, extension in markers:
        start = 0
        while True:
            position = data.find(marker, start)
            if position < 0:
                break
            positions.append((position, kind, extension, marker))
            start = position + len(marker)
    positions.sort(key=lambda item: item[0])
    recovered = 0
    for index, (position, kind, extension, marker) in enumerate(positions):
        end = positions[index + 1][0] if index + 1 < len(positions) else len(data)
        payload = data[position:end]
        if kind == "container":
            if len(payload) < 12 or payload[8:12] != b"WAVE":
                continue
            declared = struct.unpack_from("<I", payload, 4)[0] + 8
            payload = payload[:min(len(payload), declared)]
            extension = ".wav"
        elif extension == ".png":
            terminal = payload.find(b"IEND")
            if terminal >= 0:
                payload = payload[:terminal + 8]
        elif extension == ".jpg":
            terminal = payload.find(b"\xff\xd9")
            if terminal >= 0:
                payload = payload[:terminal + 2]
        if len(payload) >= 4096:
            save_candidate(f"{label}!/embedded_{position}{extension}", payload)
            recovered += 1
    if recovered:
        note(f"Embedded media recovered from {label}: {recovered} stream(s)")


def process_blob(name: str, data: bytes, depth: int = 0, companions: dict[str, bytes] | None = None) -> None:
    if not data:
        return
    lower = name.lower()
    if lower.endswith((".zip", ".pk3")) or data.startswith(b"PK\x03\x04"):
        if depth <= 3:
            process_zip(data, name, depth + 1)
        return
    if data[:4] in (b"IWAD", b"PWAD") or lower.endswith(".wad"):
        extract_wad(data, name)
        if data[:4] not in (b"IWAD", b"PWAD"):
            scan_embedded_media(data, name)
        return
    if data.startswith(struct.pack("<I", 0x55AA1234)):
        extract_vpk(data, name, companions)
        return
    if lower.endswith(".iso") and shutil.which("7z") and depth <= 2:
        extract_iso(data, name, depth)
        return
    save_candidate(name, data)


def process_zip(data: bytes, label: str, depth: int) -> None:
    digest = hashlib.sha1(data[:4096] + str(len(data)).encode()).hexdigest()
    if digest in SEEN_ARCHIVES:
        return
    SEEN_ARCHIVES.add(digest)
    try:
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            members = [m for m in archive.infolist() if not m.is_dir()]
            note(f"ZIP indexed: {label} ({len(members)} files)")
            companion_data: dict[str, bytes] = {}
            for member in members:
                note(
                    f"  archive member: {member.filename} | "
                    f"{member.file_size:,} bytes | compressed={member.compress_size:,} | "
                    f"crc32={member.CRC:08x}"
                )
                if member.file_size > MAX_MEMBER:
                    note(f"  skipped oversized archive member: {member.filename}")
                    continue
                try:
                    payload = archive.read(member)
                except Exception as exc:
                    note(f"  unreadable member {member.filename}: {exc}")
                    continue
                companion_data[Path(member.filename).name] = payload
                if depth <= 3:
                    process_blob(f"{label}!/{member.filename}", payload, depth, companion_data)
            # Revisit VPK directory files after all companion archives have been indexed.
            for member in members:
                if member.filename.lower().endswith(".vpk"):
                    try:
                        payload = archive.read(member)
                        extract_vpk(payload, member.filename, companion_data)
                    except Exception:
                        pass
    except zipfile.BadZipFile:
        note(f"Not a readable ZIP archive: {label}")


def extract_iso(data: bytes, label: str, depth: int) -> None:
    temp = WORK / ("iso_" + hashlib.sha1(label.encode()).hexdigest()[:10])
    temp.mkdir(parents=True, exist_ok=True)
    iso_path = temp / "source.iso"
    iso_path.write_bytes(data)
    try:
        subprocess.run(
            ["7z", "x", "-y", f"-o{temp / 'files'}", str(iso_path)],
            check=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True
        )
        for path in (temp / "files").rglob("*"):
            if path.is_file() and path.stat().st_size <= MAX_MEMBER:
                process_blob(f"{label}!/{path.relative_to(temp / 'files')}", path.read_bytes(), depth + 1)
        note(f"ISO indexed: {label}")
    except Exception as exc:
        note(f"ISO extraction unavailable for {label}: {exc}")


def inspect_image(candidate: dict) -> tuple[int, int] | None:
    try:
        with Image.open(candidate["path"]) as image:
            image.load()
            width, height = image.size
            if width < 120 or height < 120:
                return None
            candidate["width"] = width
            candidate["height"] = height
            candidate["format"] = image.format
            return width, height
    except Exception:
        return None


def name_score(name: str, keywords: list[str], negatives: list[str]) -> int:
    lower = name.lower().replace("\\", "/")
    score = 0
    for word in keywords:
        if word in lower:
            score += 45 if word in Path(lower).name else 25
    for word in negatives:
        if word in lower:
            score -= 70
    return score


def create_tagged_download_mp3(
    source: Path, cover: Path, destination: Path, *, reverse: bool = False
) -> None:
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        raise SystemExit("FFmpeg is required to embed the Cipher album cover.")

    command = [
        ffmpeg, "-hide_banner", "-loglevel", "error", "-y",
        "-i", str(source), "-i", str(cover),
        "-map", "0:a:0", "-map", "1:v:0", "-map_metadata", "-1",
    ]
    if reverse:
        command.extend(["-af", "areverse"])
    command.extend([
        "-c:a", "libmp3lame", "-b:a", "192k",
        "-c:v", "copy", "-id3v2_version", "3", "-write_id3v1", "1",
        "-metadata", "title=" + ("Cipher (Reversed)" if reverse else "Cipher"),
        "-metadata", "artist=Kevin MacLeod",
        "-metadata", "album=Light Electronic",
        "-metadata", "album_artist=Kevin MacLeod",
        "-metadata", "genre=Electronica",
        "-metadata", "date=2014",
        "-metadata", (
            'comment=Music: "Cipher" Kevin MacLeod (incompetech.com). '
            "Licensed under Creative Commons: By Attribution 4.0 License. "
            "http://creativecommons.org/licenses/by/4.0/"
        ),
        "-metadata:s:v:0", "title=Light Electronic - Album Cover",
        "-metadata:s:v:0", "comment=Cover (front)",
        "-disposition:v:0", "attached_pic",
        str(destination),
    ])
    result = subprocess.run(
        command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf-8", errors="replace", timeout=300, check=False
    )
    if result.returncode != 0 or not destination.is_file() or destination.stat().st_size < 4096:
        destination.unlink(missing_ok=True)
        raise SystemExit(
            "Could not create tagged MP3 with embedded album art: "
            + result.stdout[-4000:]
        )
    tag_data = destination.read_bytes()[:2 * 1024 * 1024]
    if not tag_data.startswith(b"ID3") or b"APIC" not in tag_data:
        destination.unlink(missing_ok=True)
        raise SystemExit("The exported MP3 does not contain an embedded ID3/APIC cover.")
    note(
        f"Tagged audio created: {destination.name} "
        f"({destination.stat().st_size:,} bytes; embedded cover verified)"
    )


def audio_duration(path: Path) -> float:
    if not shutil.which("ffprobe"):
        return 0.0
    try:
        result = subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration",
             "-of", "default=noprint_wrappers=1:nokey=1", str(path)],
            stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True, timeout=20
        )
        return float(result.stdout.strip()) if result.returncode == 0 and result.stdout.strip() else 0.0
    except Exception:
        return 0.0


def make_launcher_icons(source: Path) -> None:
    res = ROOT / "app" / "src" / "main" / "res"
    with Image.open(source) as original:
        image = ImageOps.exif_transpose(original).convert("RGB")
        side = min(image.size)
        left = (image.width - side) // 2
        top = (image.height - side) // 2
        square = image.crop((left, top, left + side, top + side))
        for density, size in {
            "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192
        }.items():
            folder = res / f"mipmap-{density}"
            folder.mkdir(parents=True, exist_ok=True)
            square.resize((size, size), Image.Resampling.LANCZOS).save(folder / "ic_launcher.png")
            square.resize((size, size), Image.Resampling.LANCZOS).save(folder / "ic_launcher_round.png")

        foreground = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
        icon_piece = square.resize((300, 300), Image.Resampling.LANCZOS).convert("RGBA")
        foreground.alpha_composite(icon_piece, (66, 66))
        folder = res / "mipmap-xxxhdpi"
        foreground.save(folder / "ic_launcher_foreground.png")
        folder = res / "mipmap-anydpi-v26"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "ic_launcher.xml").write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/ic_launcher_background" />\n'
            '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
            '</adaptive-icon>\n', encoding="utf-8"
        )
        (folder / "ic_launcher_round.xml").write_text(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/ic_launcher_background" />\n'
            '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
            '</adaptive-icon>\n', encoding="utf-8"
        )


def main() -> None:
    WORK.mkdir(parents=True, exist_ok=True)
    CANDIDATE_DIR.mkdir(parents=True, exist_ok=True)
    sources = [
        ROOT / "BITTERGIGGLE.zip",
        ROOT / "Bittergiggle - BITG.wad",
        ROOT / "BittergigglePSP.zip (1)",
        ROOT / "bittergiggle (1).vpk",
        ROOT / "bittergigglePS3 (1).pkg",
    ]

    note("BITTERGIGGLE ANDROID — asset audit")
    for source in sources:
        if not source.exists():
            note(f"Missing repository source: {source.name}")
            continue
        data = source.read_bytes()
        note(f"Source file: {source.name} ({len(data):,} bytes; magic={data[:8].hex()})")
        lower = source.name.lower()
        if data.startswith(b"\x7fPKG"):
            note(f"PS3 PKG container recognized: {source.name}")
            note(f"PS3 PKG header (first 64 bytes): {data[:64].hex()}")
            if shutil.which("7z"):
                listing = subprocess.run(
                    ["7z", "l", "-slt", str(source)],
                    stdout=subprocess.PIPE,
                    stderr=subprocess.STDOUT,
                    text=True,
                    timeout=30,
                )
                if listing.returncode == 0:
                    entries = [
                        line for line in listing.stdout.splitlines()
                        if line.startswith(("Path = ", "Size = ", "Encrypted = "))
                    ]
                    note("7-Zip PS3 PKG listing:")
                    for entry in entries:
                        note(f"  {entry}")
                else:
                    note("7-Zip could not enumerate the PS3 PKG payload; no inner files are claimed as inspected.")
            note("PS3 PKG payload is not decrypted or modified by this Android asset extractor.")
        else:
            # Determine the actual container format from its bytes, not the filename.
            # Some repository uploads have a ZIP payload but names such as ".vpk" or ".zip (1)".
            process_blob(source.name, data, 0)

    # Remove media generated by an earlier local build before scanning source files.
    drawable_output = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
    raw_output = ROOT / "app" / "src" / "main" / "res" / "raw"
    for folder, pattern in (
        (drawable_output, "bittergiggle_background.*"),
        (drawable_output, "bittergiggle_background_inverted.png"),
        (raw_output, "bittergiggle_theme.*"),
        (raw_output, "bittergiggle_video_*.mp4"),
        (raw_output, "bittergiggle_theme_reverse.*"),
        (raw_output, "bittergiggle_download_*.mp3"),
    ):
        if folder.exists():
            for stale in folder.glob(pattern):
                stale.unlink()

    # Also inspect source media stored directly in the repository, not generated Android resources.
    for path in ROOT.rglob("*"):
        if not path.is_file() or "build" in path.parts or ".git" in path.parts:
            continue
        relative_parts = path.relative_to(ROOT).parts
        if relative_parts[:4] == ("app", "src", "main", "res"):
            continue
        if path.suffix.lower() in IMAGE_EXTS | AUDIO_EXTS:
            try:
                save_candidate(str(path.relative_to(ROOT)), path.read_bytes())
            except OSError:
                pass

    valid_images = []
    for candidate in IMAGES:
        dimensions = inspect_image(candidate)
        if dimensions:
            width, height = dimensions
            score = name_score(
                candidate["name"],
                ["bittergiggle", "bitg", "wallpaper", "background", "backdrop",
                 "poster", "cover", "splash", "title", "menu"],
                ["thumbnail", "thumb", "preview", "icon", "cursor", "mask", "normal"]
            )
            score += min(45, int(math.log2(max(1, width * height)) * 1.5))
            if width >= 640 and height >= 360:
                score += 20
            candidate["score"] = score
            valid_images.append(candidate)

    if not valid_images:
        raise SystemExit("No usable artwork was found in the repository archives.")

    note("")
    note("IMAGE CANDIDATES (all inspected packages):")
    for candidate in sorted(valid_images, key=lambda item: (item["score"], item["width"] * item["height"]), reverse=True):
        note(
            f"  {candidate['width']}x{candidate['height']} | {candidate['size']:,} bytes | "
            f"score={candidate['score']} | sha256={candidate['sha256']} | {candidate['name']}"
        )

    valid_audio = []
    for candidate in AUDIOS:
        duration = audio_duration(candidate["path"])
        candidate["duration"] = duration
        score = name_score(
            candidate["name"],
            ["bittergiggle", "bitg", "soundtrack", "background", "bgm",
             "music", "theme", "menu", "title", "ost"],
            ["sfx", "effect", "voice", "dialog", "footstep", "click"]
        )
        score += min(90, int(duration / 8)) if duration else 0
        candidate["score"] = score
        valid_audio.append(candidate)

    if not valid_audio:
        raise SystemExit("No background music/audio track was found in the repository archives.")

    note("")
    note("AUDIO CANDIDATES (all inspected packages):")
    for candidate in sorted(valid_audio, key=lambda item: (item["score"], item["duration"], item["size"]), reverse=True):
        note(
            f"  {candidate['duration']:.2f}s | {candidate['size']:,} bytes | "
            f"score={candidate['score']} | sha256={candidate['sha256']} | {candidate['name']}"
        )

    best_image = max(valid_images, key=lambda item: (item["score"], item["width"] * item["height"]))
    # Prefer the soundtrack packaged alongside the selected console artwork.
    image_container = best_image["name"].split("!/", 1)[0]
    matching_audio = [
        candidate for candidate in valid_audio
        if candidate["name"].startswith(image_container + "!/")
    ]
    best_audio = max(
        matching_audio or valid_audio,
        key=lambda item: (item["score"], item["duration"], item["size"])
    )
    if matching_audio:
        note(f"Pairing artwork and soundtrack from the same console package: {image_container}")
    else:
        note("No soundtrack found in the artwork package; using the best matching soundtrack from other inspected packages.")

    drawable = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
    raw = ROOT / "app" / "src" / "main" / "res" / "raw"
    drawable.mkdir(parents=True, exist_ok=True)
    raw.mkdir(parents=True, exist_ok=True)

    # Preserve original console artwork bytes where Android supports the format.
    image_suffix = best_image["path"].suffix.lower()
    if image_suffix in {".png", ".jpg", ".jpeg", ".webp"}:
        image_target = drawable / f"bittergiggle_background{image_suffix}"
        shutil.copy2(best_image["path"], image_target)
    else:
        image_target = drawable / "bittergiggle_background.png"
        with Image.open(best_image["path"]) as original:
            image = ImageOps.exif_transpose(original).convert("RGBA")
            image.save(image_target, "PNG", optimize=True)
    make_launcher_icons(best_image["path"])

    inverted_artwork_target = drawable / "bittergiggle_background_inverted.png"
    with Image.open(image_target) as original_artwork:
        inverted_artwork = ImageOps.mirror(original_artwork.convert("RGBA"))
        inverted_artwork.save(inverted_artwork_target, format="PNG", optimize=True)
    note(f"Mirrored artwork generated: {inverted_artwork_target.name}")

    source_extension = best_audio["path"].suffix.lower()
    native_android_audio = {".mp3", ".ogg", ".oga", ".wav", ".m4a", ".aac", ".flac", ".opus"}
    if source_extension in native_android_audio:
        music_target = raw / f"bittergiggle_theme{source_extension}"
        shutil.copy2(best_audio["path"], music_target)
        note(f"Keeping Android-supported source audio format: {source_extension}")
    else:
        music_target = raw / "bittergiggle_theme.mp3"
        converted = False
        if shutil.which("ffmpeg"):
            conversion = subprocess.run(
                ["ffmpeg", "-y", "-i", str(best_audio["path"]), "-vn",
                 "-ac", "2", "-ar", "44100", "-codec:a", "libmp3lame",
                 "-b:a", "192k", str(music_target)],
                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True
            )
            converted = conversion.returncode == 0 and music_target.exists() and music_target.stat().st_size > 0
            if not converted:
                note("FFmpeg conversion failed; will package the source audio format when Android supports it.")
        if not converted:
            extension = best_audio["path"].suffix.lower()
            if extension not in AUDIO_EXTS:
                raise SystemExit(f"Unsupported source audio extension: {extension}")
            music_target = raw / f"bittergiggle_theme{extension}"
            shutil.copy2(best_audio["path"], music_target)


    # Generate a second version with the decoded audio samples in reverse order.
    # This file is bundled in the APK and plays offline.
    reverse_target = raw / "bittergiggle_theme_reverse.mp3"
    if not shutil.which("ffmpeg"):
        raise SystemExit("FFmpeg is required to generate the reversed Bittergiggle soundtrack.")
    reverse_conversion = subprocess.run(
        [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
            "-i", str(music_target),
            "-map", "0:a:0", "-vn",
            "-af", "areverse",
            "-ac", "2", "-ar", "44100",
            "-codec:a", "libmp3lame", "-b:a", "192k",
            str(reverse_target),
        ],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
    )
    if reverse_conversion.returncode != 0 or not reverse_target.exists() or reverse_target.stat().st_size == 0:
        reverse_target.unlink(missing_ok=True)
        raise SystemExit(
            "Could not create the reversed soundtrack with FFmpeg: "
            + reverse_conversion.stdout[-4000:]
        )
    note(
        f"Reversed soundtrack generated: {reverse_target.name} "
        f"({reverse_target.stat().st_size:,} bytes; reverse samples)"
    )

    # Create MP3 downloads with ID3/APIC art; keep playback resources separate.
    cover_path, inverted_cover_path = prepare_cipher_cover()
    download_original = raw / "bittergiggle_download_original.mp3"
    download_reversed = raw / "bittergiggle_download_reverse.mp3"
    create_tagged_download_mp3(music_target, cover_path, download_original)
    create_tagged_download_mp3(music_target, inverted_cover_path, download_reversed, reverse=True)

    def create_download_video(
        image_source: Path, audio_source: Path, destination: Path, description: str
    ) -> None:
        command = [
            "ffmpeg", "-hide_banner", "-loglevel", "error", "-y",
            "-loop", "1", "-framerate", "1", "-i", str(image_source),
            "-i", str(audio_source),
            "-map", "0:v:0", "-map", "1:a:0", "-shortest",
            "-vf", "scale=960:544:force_original_aspect_ratio=decrease,"
                  "pad=960:544:(ow-iw)/2:(oh-ih)/2,format=yuv420p",
            "-r", "24", "-c:v", "libx264", "-preset", "veryfast",
            "-tune", "stillimage", "-crf", "27",
            "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart",
            str(destination),
        ]
        result = subprocess.run(
            command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, encoding="utf-8", errors="replace", timeout=600, check=False
        )
        if result.returncode != 0 or not destination.is_file() or destination.stat().st_size < 4096:
            destination.unlink(missing_ok=True)
            raise SystemExit(
                f"Could not create {description}: " + (result.stdout or "")[-4000:]
            )
        with destination.open("rb") as stream:
            if stream.read(8)[4:8] != b"ftyp":
                raise SystemExit(f"Generated video is not a valid MP4 container: {destination}")
        validation = subprocess.run(
            ["ffmpeg", "-hide_banner", "-loglevel", "error", "-i", str(destination),
             "-f", "null", "-"],
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
            encoding="utf-8", errors="replace", timeout=600, check=False
        )
        if validation.returncode != 0:
            raise SystemExit(f"Generated video failed decoding ({description}): {validation.stdout[-4000:]}")
        note(f"Video created and decoded: {destination.name} ({destination.stat().st_size:,} bytes)")

    create_download_video(
        image_target, music_target, raw / "bittergiggle_video_original.mp4",
        "the original-artwork/original-audio MP4"
    )
    create_download_video(
        inverted_artwork_target, reverse_target, raw / "bittergiggle_video_reversed.mp4",
        "the horizontally mirrored-artwork/reversed-audio MP4"
    )
    create_download_video(
        image_target, reverse_target,
        raw / "bittergiggle_video_original_art_reversed_audio.mp4",
        "the original-artwork/reversed-audio MP4"
    )
    create_download_video(
        inverted_artwork_target, music_target,
        raw / "bittergiggle_video_inverted_art_original_audio.mp4",
        "the horizontally mirrored-artwork/original-audio MP4"
    )

    # The download button exports MP3 with embedded cover art and four offline MP4 variants.
    # Both artwork directions and audio directions are bundled in the APK.
    audio_extension = "mp3"
    audio_mime_type = "audio/mpeg"
    values_dir = ROOT / "app" / "src" / "main" / "res" / "values"
    values_dir.mkdir(parents=True, exist_ok=True)
    media_info = values_dir / "bittergiggle_media.xml"
    media_info.write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<resources>\n'
        f'    <string name="bittergiggle_audio_file_extension" translatable="false">{escape(audio_extension)}</string>\n'
        f'    <string name="bittergiggle_audio_mime_type" translatable="false">{escape(audio_mime_type)}</string>\n'
        '</resources>\n',
        encoding="utf-8"
    )

    note("")
    note(f"Selected artwork: {best_image['name']}")
    note(f"Artwork dimensions: {best_image['width']}x{best_image['height']}")
    note(f"Selected soundtrack: {best_audio['name']}")
    note(f"Soundtrack duration: {best_audio['duration']:.2f} seconds")
    note(f"Packaged playback music: {music_target.name} ({music_target.stat().st_size:,} bytes)")
    note(f"Tagged MP3 downloads: {download_original.name}, {download_reversed.name}")
    note("Packaged videos: bittergiggle_video_original.mp4, bittergiggle_video_reversed.mp4, bittergiggle_video_original_art_reversed_audio.mp4, bittergiggle_video_inverted_art_original_audio.mp4")
    note(f"Packaged artwork: {image_target.relative_to(ROOT).as_posix()} (source preserved when natively supported)")
    note(f"Other valid images: {len(valid_images) - 1}; other audio files: {len(valid_audio) - 1}")

    report_path = ROOT / "media-report.txt"
    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text("\n".join(REPORT) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
