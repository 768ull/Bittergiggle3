#!/usr/bin/env python3
"""Transcode and import the 55 pre-rendered VoiceChanger tracks as compact AAC-LC M4A resources."""
from __future__ import annotations

import argparse
import json
import math
import re
import shutil
import subprocess
import tempfile
import unicodedata
import zipfile
from pathlib import Path

EXPECTED = {
    "Hélio": "helium",
    "Hexafluoreto": "hexafluoride",
    "Robô": "robot",
    "Grande robô": "big_robot",
    "Caverna": "cave",
    "Voz grave": "deep_voice",
    "Monstro": "monster",
    "Criaturinha": "little_creature",
    "Optimus Robô": "optimus_robot",
    "Telefone": "telephone",
    "Nervoso": "nervous",
    "Extraterrestre": "extraterrestrial",
    "Catedral": "cathedral",
    "Cyborg": "cyborg",
    "Poltergeist": "poltergeist",
    "Esquilos cantores": "singing_squirrels",
    "Android": "android",
    "Máscara de caveira": "skull_mask",
    "Bêbado": "drunk",
    "Gigante": "giant",
    "Esquilo": "squirrel",
    "Ciborgue das trevas": "dark_cyborg",
    "Grand Canyon": "grand_canyon",
    "Rádio antigo": "old_radio",
    "Zumbi": "zombie",
    "Criança": "child",
    "Soldado galáctico": "galactic_soldier",
    "Debaixo d'água": "underwater",
    "Pato": "duck",
    "Vocoder": "vocoder",
    "Bateria fraca": "weak_battery",
    "Retração": "retraction",
    "Diabo": "devil",
    "Megafone": "megaphone",
    "Ventilador": "fan",
    "Robô sarcástico": "sarcastic_robot",
    "8-bit": "8bit",
    "Alien": "alien",
    "Pequeno alien": "small_alien",
    "Vilão": "villain",
    "Ovelha": "sheep",
    "Homem": "man",
    "Mulher": "woman",
    "Morte": "death",
    "Robô eliminador": "eliminator_robot",
    "Tudo está girando": "dizzy",
    "Senhor das Trevas": "dark_lord",
    "Summer Rhythms": "summer_rhythms",
    "Synthwave Chords": "synthwave_chords",
    "Electrifying Beats": "electrifying_beats",
    "Time-Twist Tunes": "time_twist_tunes",
    "Cyber Hip-Hop": "cyber_hip_hop",
    "Infinite Party": "infinite_party",
    "Astral Sunset Joyride": "astral_sunset_joyride",
    "Happy Dance": "happy_dance",
}

MUSIC_STYLE_IDS = {
    "summer_rhythms",
    "synthwave_chords",
    "electrifying_beats",
    "time_twist_tunes",
    "cyber_hip_hop",
    "infinite_party",
    "astral_sunset_joyride",
    "happy_dance",
}

def normalize(value: str) -> str:
    value = unicodedata.normalize("NFKD", value)
    value = "".join(ch for ch in value if not unicodedata.combining(ch))
    value = value.casefold().replace("&", " and ")
    value = re.sub(r"[^a-z0-9]+", " ", value)
    return " ".join(value.split())

NORMALIZED = {normalize(name): (name, resource_id) for name, resource_id in EXPECTED.items()}

def identify_title(title: str) -> tuple[str, str]:
    normalized = normalize(title)
    exact = [value for key, value in NORMALIZED.items() if normalized == key]
    if len(exact) == 1:
        return exact[0]
    candidates = [
        (len(key), value)
        for key, value in NORMALIZED.items()
        if normalized.startswith(key + " ")
    ]
    if candidates:
        longest = max(length for length, _ in candidates)
        best = [value for length, value in candidates if length == longest]
        if len(best) == 1:
            return best[0]
    raise RuntimeError(f"ID3 title não reconhecido ou ambíguo: {title!r}")

def run_json(command: list[str]) -> dict:
    result = subprocess.run(command, check=True, capture_output=True, text=True)
    return json.loads(result.stdout or "{}")

def read_title(mp3_path: Path, ffprobe: str) -> str:
    metadata = run_json([
        ffprobe, "-v", "error", "-show_entries", "format_tags=title",
        "-of", "json", str(mp3_path)
    ])
    tags = metadata.get("format", {}).get("tags", {}) or {}
    for key, value in tags.items():
        if key.casefold() == "title" and str(value).strip():
            return str(value).strip()
    raise RuntimeError(f"MP3 sem metadado ID3 Title: {mp3_path.name}")

def probe_audio(path: Path, ffprobe: str) -> tuple[int, int, int, float, str]:
    metadata = run_json([
        ffprobe, "-v", "error", "-select_streams", "a:0",
        "-show_entries", "stream=codec_name,channels,sample_rate,bit_rate:format=duration,bit_rate",
        "-of", "json", str(path)
    ])
    streams = metadata.get("streams") or []
    if not streams:
        raise RuntimeError(f"Nenhuma faixa de áudio foi encontrada: {path.name}")
    stream = streams[0]
    fmt = metadata.get("format") or {}
    channels = max(1, min(2, int(stream.get("channels") or 2)))
    sample_rate = int(stream.get("sample_rate") or 44100)
    duration = float(fmt.get("duration") or 0.0)
    bitrate = int(stream.get("bit_rate") or fmt.get("bit_rate") or 0)
    if bitrate <= 0 and duration > 0:
        bitrate = int(path.stat().st_size * 8 / duration)
    return channels, sample_rate, bitrate, duration, str(stream.get("codec_name") or "")

def measure_loudness(path: Path, ffmpeg: str) -> dict[str, float] | None:
    """Measure integrated loudness and true peak for a two-pass, low-distortion encode."""
    result = subprocess.run([
        ffmpeg, "-hide_banner", "-nostats", "-i", str(path),
        "-map", "0:a:0", "-af",
        "loudnorm=I=-18:TP=-1.5:LRA=11:print_format=json",
        "-f", "null", "-"
    ], check=True, capture_output=True, text=True)
    match = re.search(r'\{\s*"input_i".*?\}', result.stderr, re.DOTALL)
    if not match:
        raise RuntimeError(f"FFmpeg não retornou medições de loudness para {path.name}")
    data = json.loads(match.group(0))

    def finite_number(key: str) -> float | None:
        raw = data.get(key)
        if key == "input_lra" and str(raw).casefold() in {"-inf", "inf", "nan"}:
            return 0.0
        try:
            value = float(raw)
        except (TypeError, ValueError):
            return None
        return value if math.isfinite(value) else None

    measured = {
        "input_i": finite_number("input_i"),
        "input_tp": finite_number("input_tp"),
        "input_lra": finite_number("input_lra"),
        "input_thresh": finite_number("input_thresh"),
        "target_offset": finite_number("target_offset"),
    }
    if any(value is None for value in measured.values()):
        # Completely silent or malformed source: avoid introducing artificial gain.
        return None
    return {key: float(value) for key, value in measured.items()}


def target_aac_bitrate(resource_id: str, channels: int, source_bitrate: int) -> int:
    """Use a higher AAC bitrate to avoid the audible artefacts of the earlier low-rate encode."""
    is_music = resource_id in MUSIC_STYLE_IDS
    if is_music:
        return 192_000 if channels == 2 else 160_000
    return 160_000 if channels == 2 else 128_000



def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--zip", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--ffmpeg", default="ffmpeg")
    parser.add_argument("--ffprobe", default="ffprobe")
    args = parser.parse_args()

    if not args.zip.is_file():
        raise SystemExit(f"Arquivo ZIP não encontrado: {args.zip}")
    args.output.mkdir(parents=True, exist_ok=True)
    for pattern in ("voice_*.mp3", "voice_*.m4a"):
        for old in args.output.glob(pattern):
            old.unlink()

    with zipfile.ZipFile(args.zip) as archive:
        mp3_entries = [
            entry for entry in archive.infolist()
            if not entry.is_dir() and entry.filename.casefold().endswith(".mp3")
        ]
        if len(mp3_entries) != len(EXPECTED):
            raise SystemExit(
                f"Esperados {len(EXPECTED)} MP3 no ZIP; encontrados {len(mp3_entries)}."
            )

        imported: dict[str, str] = {}
        source_bytes = 0
        output_bytes = 0

        with tempfile.TemporaryDirectory(prefix="voicechanger-aac-import-") as tmp:
            temp_dir = Path(tmp)
            source_path = temp_dir / "source.mp3"
            converted_path = temp_dir / "converted.m4a"

            for index, entry in enumerate(mp3_entries, start=1):
                with archive.open(entry) as source, source_path.open("wb") as target:
                    shutil.copyfileobj(source, target, length=1024 * 1024)

                title = read_title(source_path, args.ffprobe)
                display_name, resource_id = identify_title(title)
                if resource_id in imported:
                    raise SystemExit(
                        f"Efeito duplicado: {display_name!r} e {imported[resource_id]!r}"
                    )

                channels, sample_rate, source_bitrate, source_duration, source_codec = probe_audio(
                    source_path, args.ffprobe
                )
                target_bitrate = target_aac_bitrate(resource_id, channels, source_bitrate)
                safe_sample_rate = min(48000, max(8000, sample_rate or 44100))
                converted_path.unlink(missing_ok=True)

                # A fixed gain is measured for the whole track, then applied in a
                # second pass. This levels the preset-to-preset volume without
                # real-time pumping or aggressive dynamic compression.
                loudness = measure_loudness(source_path, args.ffmpeg)
                if loudness is None:
                    audio_filter = "alimiter=limit=0.841395:level=false"
                    print(f"WARNING: {display_name} has no usable loudness measurement; limiting peaks only.")
                else:
                    audio_filter = (
                        "loudnorm=I=-18:TP=-1.5:LRA=11:"
                        f"measured_I={loudness['input_i']:.2f}:"
                        f"measured_TP={loudness['input_tp']:.2f}:"
                        f"measured_LRA={loudness['input_lra']:.2f}:"
                        f"measured_thresh={loudness['input_thresh']:.2f}:"
                        f"offset={loudness['target_offset']:.2f}:"
                        "linear=true:print_format=summary"
                    )

                subprocess.run([
                    args.ffmpeg, "-hide_banner", "-loglevel", "error", "-y",
                    "-i", str(source_path), "-map", "0:a:0", "-vn",
                    "-af", audio_filter,
                    "-c:a", "aac", "-profile:a", "aac_low",
                    "-b:a", str(target_bitrate),
                    "-ac", str(channels), "-ar", str(safe_sample_rate),
                    "-map_metadata", "0",
                    "-metadata", f"title={display_name}",
                    "-metadata", "artist=Muda voz com efeitos - https://thevoicechanger.com",
                    "-metadata", "album=VoiceChanger Pre-rendered Effects",
                    "-movflags", "+faststart", "-f", "ipod", str(converted_path)
                ], check=True, capture_output=True, text=True)

                out_channels, _, _, output_duration, output_codec = probe_audio(
                    converted_path, args.ffprobe
                )
                if output_codec != "aac":
                    raise RuntimeError(
                        f"{display_name}: esperado AAC-LC, recebido codec {output_codec!r}"
                    )
                if out_channels != channels:
                    raise RuntimeError(
                        f"{display_name}: canais alterados ({channels} -> {out_channels})"
                    )
                if source_duration > 0 and abs(output_duration - source_duration) > 0.35:
                    raise RuntimeError(
                        f"{display_name}: duração mudou de {source_duration:.3f}s "
                        f"para {output_duration:.3f}s"
                    )

                destination = args.output / f"voice_{resource_id}.m4a"
                shutil.copyfile(converted_path, destination)
                source_size = entry.file_size
                converted_size = destination.stat().st_size
                source_bytes += source_size
                output_bytes += converted_size
                imported[resource_id] = display_name
                print(
                    f"[{index:02d}/{len(mp3_entries)}] {display_name}: "
                    f"{source_size:,} -> {converted_size:,} bytes; "
                    f"AAC-LC {target_bitrate // 1000} kbps, {channels}ch; "
                    f"-18 LUFS / -1.5 dBTP"
                )

    missing = sorted(set(EXPECTED.values()) - set(imported))
    if missing:
        raise SystemExit("Faltam efeitos no ZIP: " + ", ".join(missing))
    saved = source_bytes - output_bytes
    percentage = (saved / source_bytes * 100.0) if source_bytes else 0.0
    print(
        f"Importados {len(imported)} arquivos AAC-LC M4A. "
        f"Original: {source_bytes:,} bytes; compactado: {output_bytes:,} bytes; "
        f"redução: {saved:,} bytes ({percentage:.1f}%)."
    )

if __name__ == "__main__":
    main()
