#!/usr/bin/env python3
"""Import the 55 pre-rendered VoiceChanger tracks as Android raw MP3 resources."""
from __future__ import annotations

import argparse
import json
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

def normalize(value: str) -> str:
    value = unicodedata.normalize("NFKD", value)
    value = "".join(ch for ch in value if not unicodedata.combining(ch))
    value = value.casefold().replace("&", " and ")
    value = re.sub(r"[^a-z0-9]+", " ", value)
    return " ".join(value.split())

NORMALIZED = {normalize(name): (name, resource_id) for name, resource_id in EXPECTED.items()}

def identify_title(title: str) -> tuple[str, str]:
    normalized = normalize(title)

    # Prefer an exact match. Some VoiceChanger MP3 tags append a timestamp
    # after the effect name (for example, "Robô sarcástico 04/12/2026 16:06").
    exact = [value for key, value in NORMALIZED.items() if normalized == key]
    if len(exact) == 1:
        return exact[0]

    # Several valid names share a prefix ("Robô" / "Robô sarcástico").
    # Choose the longest matching catalog name so the longer effect wins.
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

def read_title(mp3_path: Path, ffprobe: str) -> str:
    result = subprocess.run(
        [ffprobe, "-v", "error", "-show_entries", "format_tags=title",
         "-of", "json", str(mp3_path)],
        check=True, capture_output=True, text=True
    )
    metadata = json.loads(result.stdout or "{}")
    tags = metadata.get("format", {}).get("tags", {}) or {}
    for key, value in tags.items():
        if key.casefold() == "title" and str(value).strip():
            return str(value).strip()
    raise RuntimeError(f"MP3 sem metadado ID3 Title: {mp3_path.name}")

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--zip", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--ffprobe", default="ffprobe")
    args = parser.parse_args()

    if not args.zip.is_file():
        raise SystemExit(f"Arquivo ZIP não encontrado: {args.zip}")
    args.output.mkdir(parents=True, exist_ok=True)
    for old in args.output.glob("voice_*.mp3"):
        old.unlink()

    with zipfile.ZipFile(args.zip) as archive:
        mp3_entries = [entry for entry in archive.infolist()
                       if not entry.is_dir() and entry.filename.casefold().endswith(".mp3")]
        if len(mp3_entries) != len(EXPECTED):
            raise SystemExit(
                f"Esperados {len(EXPECTED)} MP3 no ZIP; encontrados {len(mp3_entries)}."
            )

        imported: dict[str, str] = {}
        with tempfile.TemporaryDirectory(prefix="voicechanger-import-") as tmp:
            temp_path = Path(tmp) / "effect.mp3"
            for index, entry in enumerate(mp3_entries, start=1):
                with archive.open(entry) as source, temp_path.open("wb") as target:
                    shutil.copyfileobj(source, target, length=1024 * 1024)
                title = read_title(temp_path, args.ffprobe)
                display_name, resource_id = identify_title(title)
                if resource_id in imported:
                    raise SystemExit(
                        f"Efeito duplicado: {display_name!r} e {imported[resource_id]!r}"
                    )
                destination = args.output / f"voice_{resource_id}.mp3"
                shutil.copyfile(temp_path, destination)
                imported[resource_id] = display_name
                print(f"[{index:02d}/{len(mp3_entries)}] {display_name} -> {destination.name}")

    missing = sorted(set(EXPECTED.values()) - set(imported))
    if missing:
        raise SystemExit("Faltam efeitos no ZIP: " + ", ".join(missing))
    total_bytes = sum((args.output / f"voice_{resource_id}.mp3").stat().st_size
                      for resource_id in EXPECTED.values())
    print(f"Importados {len(imported)} MP3; tamanho total: {total_bytes:,} bytes.")

if __name__ == "__main__":
    main()
