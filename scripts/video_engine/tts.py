"""Text-to-speech for the video tour narration.

Primary engine: edge-tts (Microsoft neural voices, very natural pt-BR).
Fallback engine: gTTS (less natural, but usually reachable).
Last resort: silence with the estimated spoken duration, so the video still
builds end to end even with no network access to any TTS provider.
"""

from __future__ import annotations

import subprocess
import time
from pathlib import Path


class TTSError(RuntimeError):
    pass


def audio_duration(path: Path) -> float:
    """Duration in seconds, via ffprobe."""
    out = subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration",
         "-of", "default=nw=1:nk=1", str(path)],
        capture_output=True, text=True, timeout=60,
    )
    try:
        return float(out.stdout.strip())
    except ValueError as exc:
        raise TTSError(
            f"ffprobe could not read duration of {path}: {out.stderr.strip()[:300]}"
        ) from exc


def _edge_tts(text: str, out: Path, voice: str, rate: str) -> None:
    cmd = ["edge-tts", "--voice", voice, "--rate", rate,
           "--text", text, "--write-media", str(out)]
    result = subprocess.run(cmd, capture_output=True, text=True, timeout=240)
    if result.returncode != 0 or not out.exists() or out.stat().st_size < 2000:
        raise TTSError(f"edge-tts failed: {(result.stderr or result.stdout).strip()[:400]}")


def _gtts(text: str, out: Path) -> None:
    script = (
        "from gtts import gTTS; "
        "import sys; "
        f"gTTS({text!r}, lang='pt-br').save({str(out)!r})"
    )
    result = subprocess.run(["python3", "-c", script],
                            capture_output=True, text=True, timeout=240)
    if result.returncode != 0 or not out.exists() or out.stat().st_size < 2000:
        raise TTSError(f"gTTS failed: {(result.stderr or result.stdout).strip()[:400]}")


def _silence(text: str, out: Path) -> None:
    """Estimated silence for the text: ~2.6 words per second, minimum 3 s."""
    words = max(1, len(text.split()))
    seconds = max(3.0, words / 2.6)
    subprocess.run(
        ["ffmpeg", "-y", "-f", "lavfi",
         "-i", f"anullsrc=r=48000:cl=mono", "-t", f"{seconds:.2f}",
         "-c:a", "libmp3lame", "-q:a", "4", str(out)],
        capture_output=True, text=True, timeout=120, check=True,
    )


def synthesize(text: str, out: Path, voice: str = "pt-BR-ThalitaNeural",
               rate: str = "+0%") -> tuple[Path, str]:
    """Synthesize one narration clip. Returns (path, engine_name)."""
    out.parent.mkdir(parents=True, exist_ok=True)
    attempts: list[str] = []
    for attempt in range(1, 4):
        try:
            _edge_tts(text, out, voice, rate)
            return out, f"edge-tts:{voice}"
        except (TTSError, subprocess.SubprocessError, OSError) as exc:
            attempts.append(f"edge-tts attempt {attempt}: {exc}")
            time.sleep(3 * attempt)
    try:
        _gtts(text, out)
        return out, "gtts:pt-br"
    except (TTSError, subprocess.SubprocessError, OSError) as exc:
        attempts.append(f"gtts: {exc}")
    _silence(text, out)
    print("WARNING: narration synthesized as silence; attempts were:", flush=True)
    for line in attempts:
        print(f"  - {line}", flush=True)
    return out, "silence"
