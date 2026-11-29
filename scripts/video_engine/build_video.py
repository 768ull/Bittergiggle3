#!/usr/bin/env python3
"""Build the Bittergiggle video tour (MP4, 1080p, 60 FPS).

Pipeline:
  1. Prepare/locate assets (art, original track, reversed track).
  2. Synthesize every narration clip (neural pt-BR voice by default).
  3. Boot an Android emulator, install the APK and record each live demo.
  4. Compose all chapters with FFmpeg and concatenate the final MP4.
  5. Validate resolution and frame rate.

Usage:
  python3 scripts/video_engine/build_video.py \
      --repo-root . --apk app/build/outputs/apk/debug/app-debug.apk \
      --out dist/bittergiggle_tour_1080p60.mp4
"""

from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import traceback
from pathlib import Path

ENGINE_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(ENGINE_DIR))

import compose  # noqa: E402
from android_demo import Emulator, record_demos  # noqa: E402
from narration_script import SEGMENTS, demo_ids  # noqa: E402
from tts import audio_duration, synthesize  # noqa: E402


def log(message: str) -> None:
    print(message, flush=True)


def first_existing(paths):
    for path in paths:
        if path.exists() and path.stat().st_size > 0:
            return path
    return None


def locate_assets(repo_root: Path) -> dict:
    raw = repo_root / "app" / "src" / "main" / "res" / "raw"
    nodpi = repo_root / "app" / "src" / "main" / "res" / "drawable-nodpi"
    art = first_existing(sorted(nodpi.glob("bittergiggle_background.*")))
    art_inverted = first_existing([nodpi / "bittergiggle_background_inverted.png"])
    music_orig = first_existing(sorted(
        p for p in raw.glob("bittergiggle_theme.*") if not p.name.endswith("_reverse.mp3")))
    music_rev = first_existing([raw / "bittergiggle_theme_reverse.mp3"])
    return {
        "art": art,
        "art_inverted": art_inverted,
        "music_orig": music_orig,
        "music_rev": music_rev,
    }


def prepare_assets(repo_root: Path) -> None:
    """Run the repository extraction script so the res/ assets exist."""
    raw = repo_root / "app" / "src" / "main" / "res" / "raw"
    if not (raw.exists() and any(raw.iterdir())):
        log("Running scripts/extract_media.py to prepare assets...")
        subprocess.run([sys.executable, "scripts/extract_media.py"],
                       cwd=repo_root, check=True)


def synthesize_narration(segments, narr_dir: Path, voice: str, rate: str) -> dict:
    narr_dir.mkdir(parents=True, exist_ok=True)
    clips: dict = {}
    for seg in segments:
        entries: list = []
        parts = seg.get("parts") or [{"text": seg["narration"]}]
        for index, part in enumerate(parts):
            clip = narr_dir / (seg["id"] + "_" + str(index).zfill(2) + ".mp3")
            if not clip.exists():
                _, engine = synthesize(part["text"], clip, voice=voice, rate=rate)
                log("  narration " + clip.name + " via " + engine
                    + " (" + str(round(audio_duration(clip), 1)) + "s)")
            else:
                log("  narration " + clip.name + " cached")
            entries.append(clip)
        clips[seg["id"]] = entries
    return clips


def record_all_demos(args, out_dir: Path) -> dict:
    if args.skip_emulator:
        log("Emulator stage skipped (--skip-emulator).")
        return {}
    try:
        emu = Emulator(sdk_root=Path(args.sdk_root), avd_name=args.avd_name)
    except Exception as exc:  # noqa: BLE001
        log("WARNING: emulator unavailable (" + str(exc) + "); demos will be skipped.")
        return {}
    demos: dict = {}
    try:
        emu.start()
        emu.install(Path(args.apk))
        demos = record_demos(emu, out_dir, ids=demo_ids())
    except Exception as exc:  # noqa: BLE001
        log("WARNING: demo recording failed (" + str(exc) + "); continuing without screencasts.")
        traceback.print_exc()
    finally:
        try:
            emu.close()
        except Exception:  # noqa: BLE001
            pass
    return demos


def build_segment(seg: dict, clips: list, assets: dict, demos: dict,
                  tmp: Path, font: str):
    kind = seg["kind"]
    seg_id = seg["id"]
    tmp.mkdir(parents=True, exist_ok=True)
    silent = tmp / (seg_id + "_silent.mp4")
    av = tmp / (seg_id + "_av.mp4")

    if kind in {"title", "text", "outro"}:
        narr = audio_duration(clips[0])
        if kind == "title":
            dur = max(10.0, narr + 3.2)
            compose.make_title_card(assets["art"], silent, dur, seg["heading"],
                                    seg.get("subheading", ""), font, tmp)
        else:
            dur = max(6.0, narr + 3.2)
            footer = "Gerado automaticamente pelo repositorio" if kind == "outro" else None
            compose.make_text_slide(silent, dur, seg["chapter"], seg["heading"],
                                    seg.get("lines", []), font, tmp, footer=footer)
        compose.mux_narration(silent, [(clips[0], 0.8)], dur, av)
        return av, dur

    if kind in {"art", "art_inverted", "art_mirrored"}:
        art = assets["art_inverted"] if kind == "art_inverted" else assets["art"]
        mode = "inverted" if kind == "art_inverted" else (
            "mirrored" if kind == "art_mirrored" else "normal")
        narr = audio_duration(clips[0])
        dur = max(8.0, narr + 3.2)
        if art:
            compose.make_art_showcase(art, silent, dur, mode, seg["heading"], font, tmp)
        else:
            compose.make_text_slide(silent, dur, seg["chapter"], seg["heading"],
                                    ["Arte indisponivel nesta execucao"], font, tmp)
        compose.mux_narration(silent, [(clips[0], 0.8)], dur, av)
        return av, dur

    if kind == "audio_listen":
        excerpt = assets["music_orig"] or assets["music_rev"]
        narr = audio_duration(clips[0])
        start = 0.8 + narr + 1.2
        length = compose._excerpt_length(excerpt)
        dur = start + length + 2.5
        if excerpt:
            compose.make_audio_listen(excerpt, silent, dur, start, seg["heading"], font, tmp)
        else:
            compose.make_text_slide(silent, dur, seg["chapter"], seg["heading"],
                                    ["Trilha indisponivel nesta execucao"], font, tmp)
        compose.mux_narration(silent, [(clips[0], 0.8)], dur, av)
        return av, dur

    if kind == "audio_compare":
        orig = assets["music_orig"]
        rev = assets["music_rev"]
        if not (orig and rev):
            compose.make_text_slide(silent, 10.0, seg["chapter"], seg["heading"],
                                    ["Trilhas indisponiveis nesta execucao"], font, tmp)
            compose.mux_narration(silent, [(clips[0], 0.8)], 10.0, av)
            return av, 10.0
        times = compose.make_audio_compare(orig, rev, silent, font, tmp)
        pairs = list(zip(clips, times))
        dur = times[-1] + audio_duration(clips[-1]) + 3.0
        compose.mux_narration(silent, pairs, dur, av)
        return av, dur

    if kind == "demo":
        narr = audio_duration(clips[0])
        dur = max(10.0, narr + 3.5)
        demo_video = demos.get(seg.get("demo"))
        if demo_video:
            try:
                compose.make_pip(demo_video, silent, dur, seg["heading"],
                                 seg.get("lines", []), font, tmp)
            except compose.ComposeError as exc:
                log("WARNING: PiP for " + seg_id + " failed (" + str(exc) + "); using text slide.")
                demo_video = None
        if not demo_video:
            lines = seg.get("lines", []) or ["Demonstracao ao vivo indisponivel nesta execucao"]
            compose.make_text_slide(silent, dur, seg["chapter"], seg["heading"],
                                    lines, font, tmp)
        compose.mux_narration(silent, [(clips[0], 0.8)], dur, av)
        return av, dur

    raise SystemExit("Unknown segment kind: " + str(kind))


def main() -> int:
    parser = argparse.ArgumentParser(description="Build the Bittergiggle video tour.")
    parser.add_argument("--repo-root", default=".")
    parser.add_argument("--apk", default="app/build/outputs/apk/debug/app-debug.apk")
    parser.add_argument("--out", default="dist/bittergiggle_tour_1080p60.mp4")
    parser.add_argument("--voice", default="pt-BR-ThalitaNeural")
    parser.add_argument("--rate", default="+0%")
    parser.add_argument("--sdk-root",
                        default=os.environ.get("ANDROID_HOME", "/usr/local/lib/android/sdk"))
    parser.add_argument("--avd-name", default="bittergiggle-tour")
    parser.add_argument("--skip-emulator", action="store_true")
    parser.add_argument("--music-bed-volume", type=float, default=0.10)
    parser.add_argument("--work-dir", default="build/video_tour")
    args = parser.parse_args()

    repo_root = Path(args.repo_root).resolve()
    out = Path(args.out).resolve()
    work = repo_root / args.work_dir
    tmp = work / "segments"
    narr_dir = work / "narration"
    demos_dir = work / "demos"
    out.parent.mkdir(parents=True, exist_ok=True)
    tmp.mkdir(parents=True, exist_ok=True)

    log("== Stage 1/4: assets ==")
    prepare_assets(repo_root)
    assets = locate_assets(repo_root)
    for key, value in assets.items():
        log("  " + key + ": " + (str(value) if value else "MISSING (fallbacks will be used)"))

    log("== Stage 2/4: narration (TTS) ==")
    clips = synthesize_narration(SEGMENTS, narr_dir, args.voice, args.rate)

    log("== Stage 3/4: live demos on the Android emulator ==")
    if not Path(args.apk).exists():
        log("WARNING: APK not found at " + args.apk + "; skipping emulator demos.")
        demos = {}
    else:
        demos = record_all_demos(args, demos_dir)
    log("  demos recorded: " + str(sorted(demos) if demos else "none"))

    log("== Stage 4/4: composition ==")
    font = compose.find_font()
    segment_files: list = []
    total = 0.0
    for seg in SEGMENTS:
        path, dur = build_segment(seg, clips[seg["id"]], assets, demos, tmp, font)
        segment_files.append(path)
        total += dur
        log("  segment " + seg["id"] + ": " + str(round(dur, 1)) + "s")
    log("Total before music bed: " + str(round(total, 1)) + "s ("
        + str(round(total / 60.0, 1)) + " min)")

    bed = assets["music_orig"]
    final_raw = out.with_name(out.stem + "_raw.mp4")
    compose.concat_segments(segment_files, final_raw, total,
                            bed=bed, bed_volume=args.music_bed_volume)

    # Final standardization pass: guaranteed 1920x1080, 60 fps, H.264/AAC.
    run_final = subprocess.run(
        ["ffmpeg", "-y", "-i", str(final_raw),
         "-vf", "scale=" + str(compose.WIDTH) + ":" + str(compose.HEIGHT)
                + ",fps=" + str(compose.FPS),
         "-c:v", "libx264", "-preset", "fast", "-crf", "17",
         "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "192k", "-ar", "48000",
         "-movflags", "+faststart", str(out)],
        capture_output=True, text=True)
    if run_final.returncode != 0:
        log("WARNING: standardization pass failed (" + run_final.stderr[-600:]
            + "); keeping the pre-standardized file.")
        final_raw.replace(out)
    else:
        final_raw.unlink(missing_ok=True)

    info = compose.probe_video(out)
    summary = {
        "output": str(out),
        "width": info.get("width"),
        "height": info.get("height"),
        "fps": info.get("fps"),
        "duration_seconds": info.get("duration"),
        "demos_recorded": sorted(demos),
        "voice": args.voice,
    }
    (out.parent / "video_summary.json").write_text(
        json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    log("Summary: " + json.dumps(summary, ensure_ascii=False))
    if info.get("width") != str(compose.WIDTH) or info.get("height") != str(compose.HEIGHT):
        log("ERROR: output is not 1080p.")
        return 1
    if info.get("fps") != compose.FPS:
        log("WARNING: output frame rate is not exactly 60 fps.")
    log("Done.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
