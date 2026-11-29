"""FFmpeg composition of the Bittergiggle video tour (1080p, 60 FPS).

Every segment is rendered as an intermediate MP4 with identical parameters
(1920x1080, 60 fps, H.264 + AAC 48 kHz stereo) and then concatenated into the
final file, optionally with a low-volume music bed under the narration.
"""

from __future__ import annotations

import subprocess
from pathlib import Path

from tts import audio_duration

WIDTH, HEIGHT, FPS = 1920, 1080, 60
BG = "0x0d1017"
FG = "0xf2f5fa"
ACCENT = "0x7ee8fa"
MUTED = "0x8fa3bf"
VCODEC = ["-c:v", "libx264", "-preset", "medium", "-crf", "18",
          "-r", str(FPS), "-pix_fmt", "yuv420p"]
ACODEC = ["-c:a", "aac", "-b:a", "192k", "-ar", "48000", "-ac", "2"]

FONT_CANDIDATES = [
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
]


class ComposeError(RuntimeError):
    pass


def find_font() -> str:
    for candidate in FONT_CANDIDATES:
        if Path(candidate).exists():
            return candidate
    result = subprocess.run(["fc-match", "-f", "%{file}", "DejaVuSans-Bold"],
                            capture_output=True, text=True, timeout=30)
    if result.returncode == 0 and result.stdout.strip():
        return result.stdout.strip()
    raise ComposeError("No usable TTF font found (install fonts-dejavu-core).")


def run(cmd: list, desc: str) -> None:
    result = subprocess.run([str(c) for c in cmd], capture_output=True, text=True)
    if result.returncode != 0:
        raise ComposeError(f"{desc} failed:\n{(result.stderr or result.stdout).strip()[-1500:]}")


def has_audio(path: Path) -> bool:
    result = subprocess.run(
        ["ffprobe", "-v", "error", "-select_streams", "a",
         "-show_entries", "stream=codec_type", "-of", "csv=p=0", str(path)],
        capture_output=True, text=True, timeout=60)
    return bool(result.stdout.strip())


def _textfile(tmp: Path, name: str, text: str) -> Path:
    path = tmp / (name + ".txt")
    path.write_text(text.replace("\n", " ").strip(), encoding="utf-8")
    return path


def _drawtext(font: str, textfile: Path, size: int, x: str, y: str, color: str = FG) -> str:
    return (f"drawtext=fontfile={font}:textfile={textfile}:fontsize={size}:"
            f"fontcolor={color}:x={x}:y={y}")


def _encode_video(args: list, out: Path) -> None:
    run(["ffmpeg", "-y", *args, *VCODEC, "-an", "-movflags", "+faststart", str(out)],
        "render " + out.name)


def make_text_slide(out: Path, dur: float, chapter: str, heading: str,
                    lines: list, font: str, tmp: Path,
                    footer: str | None = None) -> None:
    args = ["-f", "lavfi", "-i",
            "color=c=" + BG + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
            + ":d=" + format(dur, ".2f") + ":r=" + str(FPS)]
    filters = [
        "drawbox=x=100:y=170:w=12:h=110:color=" + ACCENT + ":t=fill",
        _drawtext(font, _textfile(tmp, "chapter", chapter), 38, "150", "95", MUTED),
        _drawtext(font, _textfile(tmp, "heading", heading), 68, "150", "175", ACCENT),
    ]
    y = 430.0
    for i, line in enumerate(lines or []):
        filters.append(_drawtext(font, _textfile(tmp, "line" + str(i), line),
                                 44, "150", str(int(y)), FG))
        y += 92
    if footer:
        filters.append(_drawtext(font, _textfile(tmp, "footer", footer), 30, "150", "990", MUTED))
    _encode_video(args + ["-vf", ",".join(filters)], out)


def make_title_card(art, out: Path, dur: float, heading: str,
                    subheading: str, font: str, tmp: Path) -> None:
    head_t = _textfile(tmp, "title", heading)
    sub_t = _textfile(tmp, "subtitle", subheading)
    overlays = [
        _drawtext(font, head_t, 96, "(w-text_w)/2", "430", FG),
        _drawtext(font, sub_t, 42, "(w-text_w)/2", "580", ACCENT),
    ]
    if art and Path(art).exists():
        frames = int(dur * FPS) + 10
        chain = (
            "scale=2560:1440:force_original_aspect_ratio=increase,"
            "crop=2560:1440,"
            "zoompan=z='min(1+0.00010*on,1.15)':x='iw/2-(iw/zoom)/2':"
            "y='ih/2-(ih/zoom)/2':d=" + str(frames) + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
            + ":fps=" + str(FPS) + ","
            "eq=brightness=-0.20:saturation=1.05,"
            + ",".join(overlays)
        )
        _encode_video(["-i", str(art), "-vf", chain, "-t", format(dur, ".2f")], out)
    else:
        args = ["-f", "lavfi", "-i",
                "color=c=" + BG + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
                + ":d=" + format(dur, ".2f") + ":r=" + str(FPS)]
        _encode_video(args + ["-vf", ",".join(overlays)], out)


def make_art_showcase(art: Path, out: Path, dur: float, mode: str,
                      label: str, font: str, tmp: Path) -> None:
    frames = int(dur * FPS) + 10
    chain = "scale=2560:1440:force_original_aspect_ratio=increase,crop=2560:1440,"
    if mode == "inverted":
        chain += "negate,"
    elif mode == "mirrored":
        chain += "hflip,"
    chain += (
        "zoompan=z='min(1+0.00006*on,1.12)':x='iw/2-(iw/zoom)/2':"
        "y='ih/2-(ih/zoom)/2':d=" + str(frames) + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
        + ":fps=" + str(FPS) + ","
        "drawbox=x=0:y=" + str(HEIGHT - 130) + ":w=" + str(WIDTH) + ":h=130:color=black@0.55:t=fill,"
        + _drawtext(font, _textfile(tmp, "artlabel", label), 44,
                    "(w-text_w)/2", str(HEIGHT - 95), FG)
    )
    _encode_video(["-i", str(art), "-vf", chain, "-t", format(dur, ".2f")], out)


def _excerpt_length(path: Path, cap: float = 12.0) -> float:
    try:
        return max(2.0, min(cap, audio_duration(path) - 0.5))
    except Exception:  # noqa: BLE001
        return 12.0


def make_audio_listen(excerpt: Path, out: Path, dur: float, excerpt_start: float,
                      label: str, font: str, tmp: Path) -> None:
    """Waveform of one audio excerpt, played once, over the dark background."""
    ms = int(excerpt_start * 1000)
    graph = (
        "[1:a]atrim=0:" + format(dur - excerpt_start, ".2f")
        + ",asetpts=PTS-STARTPTS,adelay=" + str(ms) + "|" + str(ms) + "[ax];"
        "[ax]showwaves=s=1720x460:mode=cline:colors=" + ACCENT + ":rate=" + str(FPS) + "[wv];"
        "[0:v][wv]overlay=x=(W-w)/2:y=(H-h)/2:shortest=0[bgv];"
        "[bgv]" + _drawtext(font, _textfile(tmp, "au", label), 44,
                            "(w-text_w)/2", "150", MUTED) + "[vout];"
        "[ax]apad=whole_dur=" + format(dur, ".2f") + "[aout]"
    )
    run(["ffmpeg", "-y",
         "-f", "lavfi", "-i",
         "color=c=" + BG + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
         + ":d=" + format(dur, ".2f") + ":r=" + str(FPS),
         "-i", str(excerpt),
         "-filter_complex", graph,
         "-map", "[vout]", "-map", "[aout]",
         "-t", format(dur, ".2f"),
         *VCODEC, *ACODEC, "-movflags", "+faststart", str(out)],
        "render " + out.name)


def make_audio_compare(orig: Path, rev: Path, out: Path,
                       font: str, tmp: Path) -> list[float]:
    """Two labeled waveforms played in sequence.

    Returns the narration anchor times [intro, after_first, after_second].
    The rendered video is intentionally long; the caller trims it to the
    final duration when mixing the narration.
    """
    l1 = _excerpt_length(orig)
    l2 = _excerpt_length(rev)
    t_intro = 0.8
    t_ex1 = 6.0
    t_after1 = t_ex1 + l1 + 1.0
    t_ex2 = t_after1 + 1.0
    t_after2 = t_ex2 + l2 + 1.0
    ms1 = int(t_ex1 * 1000)
    ms2 = int(t_ex2 * 1000)
    top = _textfile(tmp, "cmp_top", "Trilha original")
    bottom = _textfile(tmp, "cmp_bottom", "Trilha invertida")
    render_dur = t_after2 + 180.0
    graph = (
        "[1:a]atrim=0:" + format(l1, ".2f") + ",asetpts=PTS-STARTPTS,adelay="
        + str(ms1) + "|" + str(ms1) + "[a1];"
        "[2:a]atrim=0:" + format(l2, ".2f") + ",asetpts=PTS-STARTPTS,adelay="
        + str(ms2) + "|" + str(ms2) + "[a2];"
        "[a1]showwaves=s=1720x400:mode=cline:colors=" + ACCENT + ":rate=" + str(FPS) + "[w1];"
        "[a2]showwaves=s=1720x400:mode=cline:colors=0xff9ecb:rate=" + str(FPS) + "[w2];"
        "[0:v][w1]overlay=x=(W-w)/2:y=170:shortest=0[b1];"
        "[b1][w2]overlay=x=(W-w)/2:y=640:shortest=0[b2];"
        "[b2]" + _drawtext(font, top, 36, "(w-text_w)/2", "120", ACCENT) + ","
        + _drawtext(font, bottom, 36, "(w-text_w)/2", "590", "0xff9ecb") + "[vout];"
        "[a1][a2]amix=inputs=2:duration=longest:normalize=0,"
        "apad=whole_dur=" + format(render_dur, ".2f") + "[aout]"
    )
    run(["ffmpeg", "-y",
         "-f", "lavfi", "-i",
         "color=c=" + BG + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
         + ":d=" + format(render_dur, ".2f") + ":r=" + str(FPS),
         "-i", str(orig), "-i", str(rev),
         "-filter_complex", graph,
         "-map", "[vout]", "-map", "[aout]",
         *VCODEC, *ACODEC, "-movflags", "+faststart", str(out)],
        "render " + out.name)
    return [t_intro, t_after1, t_after2]


def make_pip(demo_video: Path, out: Path, dur: float, heading: str,
             lines: list, font: str, tmp: Path) -> None:
    """Recorded emulator screen as a phone-shaped panel beside the narration."""
    head_t = _textfile(tmp, "pip_head", heading)
    graph = (
        "[1:v]tpad=stop_mode=clone:stop_duration=600,fps=" + str(FPS) + ","
        "scale=-2:940:flags=lanczos,trim=duration=" + format(dur, ".2f") + ","
        "setpts=PTS-STARTPTS[pip];"
        "[0:v][pip]overlay=x=W-w-140:y=(H-h)/2:shortest=0[bgv];"
        "[bgv]" + _drawtext(font, head_t, 60, "140", "160", ACCENT)
    )
    y = 380.0
    for i, line in enumerate(lines or ["Demonstracao ao vivo no emulador Android"]):
        graph += "," + _drawtext(font, _textfile(tmp, "pip" + str(i), line),
                                 42, "140", str(int(y)), FG)
        y += 88
    graph += "[vout]"
    run(["ffmpeg", "-y",
         "-f", "lavfi", "-i",
         "color=c=" + BG + ":s=" + str(WIDTH) + "x" + str(HEIGHT)
         + ":d=" + format(dur, ".2f") + ":r=" + str(FPS),
         "-i", str(demo_video),
         "-filter_complex", graph,
         "-map", "[vout]", "-t", format(dur, ".2f"),
         *VCODEC, "-an", "-movflags", "+faststart", str(out)],
        "render " + out.name)


def mux_narration(video_in: Path, parts: list, dur: float, out: Path) -> None:
    """Mix timed narration clips (and any existing segment audio) into the video.

    parts: list of (clip_path, start_seconds).
    """
    args: list = ["-i", str(video_in)]
    chains: list = []
    inputs_for_mix: list = []
    if has_audio(video_in):
        chains.append("[0:a]apad=whole_dur=" + format(dur, ".2f") + "[base]")
        inputs_for_mix.append("[base]")
    for i, (clip, at) in enumerate(parts, start=1):
        args += ["-i", str(clip)]
        ms = max(0, int(at * 1000))
        chains.append("[" + str(i) + ":a]adelay=" + str(ms) + "|" + str(ms)
                      + ",apad=whole_dur=" + format(dur, ".2f") + "[n" + str(i) + "]")
        inputs_for_mix.append("[n" + str(i) + "]")
    if not inputs_for_mix:
        args += ["-f", "lavfi", "-i", "anullsrc=r=48000:cl=stereo:d=1"]
        chains.append("[1:a]apad=whole_dur=" + format(dur, ".2f") + "[base]")
        inputs_for_mix.append("[base]")
    n = len(inputs_for_mix)
    if n == 1:
        mix = inputs_for_mix[0] + "anull[aout]"
    else:
        mix = ("".join(inputs_for_mix)
               + "amix=inputs=" + str(n) + ":duration=first:normalize=0,"
               "loudnorm=I=-16:TP=-1.5,atrim=0:" + format(dur, ".2f")
               + ",asetpts=PTS-STARTPTS[aout]")
    run(["ffmpeg", "-y", *args, "-filter_complex", ";".join(chains) + ";" + mix,
         "-map", "0:v", "-map", "[aout]", "-t", format(dur, ".2f"),
         "-c:v", "copy", *ACODEC, "-movflags", "+faststart", str(out)],
        "mix narration into " + out.name)


def concat_segments(segments: list, out: Path, total_dur: float,
                    bed=None, bed_volume: float = 0.10) -> None:
    listing = out.parent / "concat_list.txt"
    listing.write_text(
        "".join("file '" + str(s.resolve()) + "'\n" for s in segments), encoding="utf-8")
    if bed and Path(bed).exists():
        fade_start = max(1.0, total_dur - 3.0)
        graph = (
            "[1:a]volume=" + str(bed_volume) + ",atrim=0:" + format(total_dur, ".2f")
            + ",asetpts=PTS-STARTPTS,afade=t=in:d=2,afade=t=out:st="
            + format(fade_start, ".2f") + ":d=3[bedv];"
            "[0:a][bedv]amix=inputs=2:duration=first:normalize=0,"
            "alimiter=limit=0.95[aout]"
        )
        run(["ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
             "-stream_loop", "-1", "-i", str(bed),
             "-filter_complex", graph, "-map", "0:v", "-map", "[aout]",
             "-c:v", "copy", *ACODEC, "-movflags", "+faststart", str(out)],
            "concat with music bed")
    else:
        run(["ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", str(listing),
             "-c", "copy", "-movflags", "+faststart", str(out)],
            "concat segments")


def probe_video(path: Path) -> dict:
    result = subprocess.run(
        ["ffprobe", "-v", "error", "-select_streams", "v:0",
         "-show_entries", "stream=width,height,r_frame_rate:format=duration",
         "-of", "default=nw=1", str(path)],
        capture_output=True, text=True, timeout=120)
    info: dict = {}
    for line in result.stdout.splitlines():
        key, _, value = line.partition("=")
        info[key.strip()] = value.strip()
    if "/" in info.get("r_frame_rate", ""):
        num, _, den = info["r_frame_rate"].partition("/")
        try:
            info["fps"] = round(int(num) / int(den), 2)
        except (ValueError, ZeroDivisionError):
            info["fps"] = None
    return info
