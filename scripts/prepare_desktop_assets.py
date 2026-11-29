#!/usr/bin/env python3
"""Extract original Vita media and generate a real time-reversed OGG using FFmpeg."""
from __future__ import annotations

import hashlib
import io
import json
import subprocess
import zipfile
from pathlib import Path

import imageio_ffmpeg
from PIL import Image, ImageOps

from prepare_cipher_cover import prepare_cipher_cover

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "bittergiggle (1).vpk"
ASSETS = ROOT / "desktop" / "assets"
ENTRIES = {
    "resources/bittergiggle.png": "229f34de44d301b11a7b51e6b75d32a810347d1a29058dc4f38fe77897fa2cad",
    "resources/music.ogg": "11d5bc3a9182a8e87ff37200ba6c17e9018d051aff4fed2e378b07abf47aa46a",
    "sce_sys/icon0.png": "3c53f6cf03d7ee7d9dfa0a91cdee8f2854849019b3c8bff2751858c768c62ced",
}


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def run_ffmpeg(ffmpeg: str, args: list[str], label: str) -> None:
    command = [ffmpeg, "-hide_banner", "-loglevel", "error", *args]
    try:
        result = subprocess.run(
            command,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=300,
            check=False,
        )
    except subprocess.TimeoutExpired as exc:
        raise SystemExit(f"FFmpeg timed out while {label}.") from exc
    except OSError as exc:
        raise SystemExit(f"Could not start FFmpeg while {label}: {exc}") from exc
    if result.returncode != 0:
        detail = (result.stderr or result.stdout or "no FFmpeg diagnostic").strip()
        raise SystemExit(f"FFmpeg failed while {label} (exit {result.returncode}): {detail[-5000:]}")


def main() -> None:
    print("Desktop asset preparation: starting.", flush=True)
    if not SOURCE.is_file():
        raise SystemExit(f"Missing original PS Vita VPK: {SOURCE}")

    try:
        ffmpeg = imageio_ffmpeg.get_ffmpeg_exe()
    except Exception as exc:
        raise SystemExit(f"Could not locate the platform FFmpeg executable: {exc}") from exc
    if not Path(ffmpeg).is_file():
        raise SystemExit(f"FFmpeg executable was not found: {ffmpeg}")
    print(f"Using FFmpeg executable: {ffmpeg}", flush=True)

    extracted: dict[str, bytes] = {}
    try:
        with zipfile.ZipFile(SOURCE) as archive:
            bad_entry = archive.testzip()
            if bad_entry:
                raise SystemExit(f"VPK archive CRC check failed at: {bad_entry}")
            names = set(archive.namelist())
            for entry, expected in ENTRIES.items():
                if entry not in names:
                    raise SystemExit(f"VPK is missing required original entry: {entry}")
                data = archive.read(entry)
                actual = digest(data)
                if actual != expected:
                    raise SystemExit(f"Hash mismatch for {entry}: expected {expected}, got {actual}")
                extracted[entry] = data
                print(f"Verified {entry}: {len(data):,} bytes, SHA-256 {actual}", flush=True)
    except zipfile.BadZipFile as exc:
        raise SystemExit(f"The original VPK is not a readable ZIP-compatible archive: {exc}") from exc

    print("Validating original image and icon.", flush=True)
    try:
        artwork = Image.open(io.BytesIO(extracted["resources/bittergiggle.png"]))
        artwork.load()
        if artwork.size != (960, 544):
            raise SystemExit(f"Original artwork must be 960x544, got {artwork.size}")
        icon = Image.open(io.BytesIO(extracted["sce_sys/icon0.png"])).convert("RGBA")
        if icon.size != (128, 128):
            raise SystemExit(f"Original PS Vita icon must be 128x128, got {icon.size}")
    except Exception as exc:
        raise SystemExit(f"Could not validate original Vita artwork/icon: {exc}") from exc

    ASSETS.mkdir(parents=True, exist_ok=True)
    artwork_path = ASSETS / "Bittergiggle.png"
    original_path = ASSETS / "Bittergiggle.ogg"
    reverse_path = ASSETS / "Bittergiggle-Reversed.ogg"
    download_original_path = ASSETS / "Bittergiggle-Cipher.mp3"
    download_reversed_path = ASSETS / "Bittergiggle-Cipher-Reversed.mp3"
    artwork_path.write_bytes(extracted["resources/bittergiggle.png"])
    inverted_artwork_path = ASSETS / "Bittergiggle-Inverted.png"
    with Image.open(artwork_path) as original_artwork:
        ImageOps.mirror(original_artwork.convert("RGBA")).save(
            inverted_artwork_path, format="PNG", optimize=True
        )
    original_path.write_bytes(extracted["resources/music.ogg"])
    icon.resize((512, 512), Image.Resampling.LANCZOS).save(
        ASSETS / "Bittergiggle-icon.png", format="PNG", optimize=True
    )
    icon.save(
        ASSETS / "Bittergiggle.ico", format="ICO",
        sizes=[(size, size) for size in (16, 24, 32, 48, 64, 128, 256)],
    )
    print("Original artwork, original OGG and icon saved.", flush=True)

    cover_path, inverted_cover_path = prepare_cipher_cover()
    cover_asset = ASSETS / "Cipher-Light-Electronic.jpg"
    inverted_cover_asset = ASSETS / "Cipher-Light-Electronic-Inverted.jpg"
    cover_asset.write_bytes(cover_path.read_bytes())
    inverted_cover_asset.write_bytes(inverted_cover_path.read_bytes())

    if original_path.read_bytes()[:4] != b"OggS":
        raise SystemExit("The original soundtrack is not a valid OGG container.")
    print("Generating the reversed soundtrack with FFmpeg.", flush=True)
    run_ffmpeg(
        ffmpeg,
        [
            "-y", "-i", str(original_path),
            "-map", "0:a:0", "-vn",
            "-af", "areverse",
            "-c:a", "libvorbis", "-q:a", "5",
            str(reverse_path),
        ],
        "reversing the original soundtrack",
    )
    if not reverse_path.is_file() or reverse_path.stat().st_size < 64:
        raise SystemExit("FFmpeg did not produce a complete reversed OGG file.")
    if reverse_path.read_bytes()[:4] != b"OggS":
        raise SystemExit("The reversed soundtrack does not have a valid OGG container header.")

    print("Decoding the reversed OGG for validation.", flush=True)
    run_ffmpeg(
        ffmpeg,
        ["-i", str(reverse_path), "-f", "null", "-"],
        "validating the reversed OGG soundtrack",
    )

    def create_tagged_download(source: Path, cover: Path, destination: Path, *, reverse: bool) -> None:
        args = [
            "-y", "-i", str(source), "-i", str(cover),
            "-map", "0:a:0", "-map", "1:v:0", "-map_metadata", "-1",
        ]
        if reverse:
            args.extend(["-af", "areverse"])
        args.extend([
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
        run_ffmpeg(ffmpeg, args, f"creating tagged audio download {destination.name}")
        tag_data = destination.read_bytes()[:2 * 1024 * 1024]
        if not tag_data.startswith(b"ID3") or b"APIC" not in tag_data:
            raise SystemExit(f"Tagged MP3 is missing its embedded cover: {destination}")

    create_tagged_download(original_path, cover_asset, download_original_path, reverse=False)
    create_tagged_download(original_path, inverted_cover_asset, download_reversed_path, reverse=True)

    def create_download_video(image: Path, audio: Path, destination: Path, description: str) -> None:
        run_ffmpeg(
            ffmpeg,
            [
                "-y", "-loop", "1", "-framerate", "1", "-i", str(image),
                "-i", str(audio), "-map", "0:v:0", "-map", "1:a:0", "-shortest",
                "-vf", "scale=960:544:force_original_aspect_ratio=decrease,"
                       "pad=960:544:(ow-iw)/2:(oh-ih)/2,format=yuv420p",
                "-r", "24", "-c:v", "libx264", "-preset", "veryfast",
                "-tune", "stillimage", "-crf", "27", "-c:a", "aac",
                "-b:a", "128k", "-movflags", "+faststart", str(destination),
            ],
            description,
        )
        if not destination.is_file() or destination.stat().st_size < 4096:
            raise SystemExit(f"FFmpeg did not create a complete MP4: {destination}")
        with destination.open("rb") as stream:
            if stream.read(8)[4:8] != b"ftyp":
                raise SystemExit(f"Generated file is not an MP4 container: {destination}")
        run_ffmpeg(
            ffmpeg, ["-i", str(destination), "-f", "null", "-"],
            f"validating {description}",
        )

    video_original = ASSETS / "Bittergiggle-Video-Original.mp4"
    video_reversed = ASSETS / "Bittergiggle-Video-Inverted.mp4"
    video_original_art_reversed_audio = ASSETS / "Bittergiggle-Video-Original-Art-Reversed-Audio.mp4"
    video_inverted_art_original_audio = ASSETS / "Bittergiggle-Video-Inverted-Art-Original-Audio.mp4"
    create_download_video(artwork_path, original_path, video_original, "creating normal-artwork/original-audio video")
    create_download_video(inverted_artwork_path, reverse_path, video_reversed, "creating mirrored-artwork/reversed-audio video")
    create_download_video(artwork_path, reverse_path, video_original_art_reversed_audio, "creating normal-artwork/reversed-audio video")
    create_download_video(inverted_artwork_path, original_path, video_inverted_art_original_audio, "creating mirrored-artwork/original-audio video")

    manifest = {
        "version": "2.1.0",
        "artwork": {
            "file": "Bittergiggle.png", "source": "resources/bittergiggle.png",
            "dimensions": "960x544", "sha256": digest(extracted["resources/bittergiggle.png"]),
            "byte_for_byte_original": True,
        },
        "soundtrack_original": {
            "file": "Bittergiggle.ogg", "source": "resources/music.ogg",
            "sha256": digest(extracted["resources/music.ogg"]), "byte_for_byte_original": True,
        },
        "soundtrack_reversed": {
            "file": "Bittergiggle-Reversed.ogg", "derived_from": "Bittergiggle.ogg",
            "method": "FFmpeg decoded audio frames reversed in time; re-encoded as OGG/Vorbis",
            "sha256": digest(reverse_path.read_bytes()),
        },
        "artwork_inverted": {
            "file": inverted_artwork_path.name,
            "method": "horizontal mirror of the original artwork",
            "sha256": digest(inverted_artwork_path.read_bytes()),
        },
        "video_downloads": {
            "original_art_original_audio": {
                "file": video_original.name, "sha256": digest(video_original.read_bytes())
            },
            "inverted_art_reversed_audio": {
                "file": video_reversed.name, "sha256": digest(video_reversed.read_bytes())
            },
            "original_art_reversed_audio": {
                "file": video_original_art_reversed_audio.name,
                "sha256": digest(video_original_art_reversed_audio.read_bytes())
            },
            "inverted_art_original_audio": {
                "file": video_inverted_art_original_audio.name,
                "sha256": digest(video_inverted_art_original_audio.read_bytes())
            },
        },
        "audio_downloads": {
            "original": {
                "file": download_original_path.name,
                "format": "MP3 with ID3v2.3/APIC embedded album artwork",
                "cover": cover_asset.name,
                "title": "Cipher",
                "artist": "Kevin MacLeod",
                "album": "Light Electronic",
                "sha256": digest(download_original_path.read_bytes()),
            },
            "reversed": {
                "file": download_reversed_path.name,
                "format": "MP3 with ID3v2.3/APIC embedded horizontally mirrored album artwork",
                "cover": inverted_cover_asset.name,
                "title": "Cipher (Reversed)",
                "artist": "Kevin MacLeod",
                "album": "Light Electronic",
                "sha256": digest(download_reversed_path.read_bytes()),
            },
        },
        "icon": {
            "source": "sce_sys/icon0.png", "source_dimensions": "128x128",
            "sha256": digest(extracted["sce_sys/icon0.png"]),
            "desktop_dimensions": "512x512", "full_frame_no_crop": True,
        },
    }
    (ASSETS / "asset-manifest.json").write_text(
        json.dumps(manifest, indent=2) + "\n", encoding="utf-8"
    )
    print(
        "PASS: desktop assets prepared; original art/audio preserved byte-for-byte, "
        "horizontally mirrored artwork generated, and reversed OGG plus all four MP4 variants decoded successfully.",
        flush=True,
    )


if __name__ == "__main__":
    main()
