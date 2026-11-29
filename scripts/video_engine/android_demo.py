"""Android emulator control and in-app demo recording for the video tour.

Boots a headless emulator, installs the Bittergiggle APK, drives the UI through
uiautomator dumps (so taps land on the right buttons without hardcoded
coordinates) and records each demo with adb screenrecord.
"""

from __future__ import annotations

import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.bittergiggle.android"
ACTIVITY = f"{PACKAGE}/.MainActivity"

# Candidate text/content-desc fragments used to locate each control in the
# uiautomator dump. The first fragment found wins.
UI_KEYS = {
    "reverse": ["⏪", "Inverter", "inverter", "Reverse", "reverse", "rewind"],
    "camera": ["📷", "Câmera", "camera", "Salvar arte", "salvar"],
    "settings": ["⚙", "Configurações", "configurações", "Settings"],
    "speed": ["⏱", "Velocidade", "velocidade", "speed"],
    "pause": ["⏸", "Pausar", "pausar", "Pause"],
    "play": ["▶", "Reproduzir", "reproduzir", "Play"],
    "downloads": ["⬇", "Download", "download", "Downloads"],
    "links": ["🔗", "Links", "links", "criador"],
    "browser": ["🌐", "Navegador", "navegador", "Browser"],
    "image_inversion": ["inversão da imagem", "Inverter imagem", "imagem junto", "invertida"],
    "address_bar": ["Pesquisar ou digitar", "endereço", "Pesquise", "Buscar"],
}

# Each scenario: list of ("tap", key) / ("key", keycode) / ("wait", seconds).
SCENARIOS: dict[str, list[tuple]] = {
    "demo_open": [
        ("wait", 12.0),
        ("wait", 6.0),
    ],
    "demo_reverse": [
        ("wait", 8.0),
        ("tap", "reverse"),
        ("wait", 7.0),
        ("tap", "reverse"),
        ("wait", 6.0),
    ],
    "demo_settings": [
        ("wait", 8.0),
        ("tap", "settings"),
        ("wait", 5.0),
        ("tap", "image_inversion"),
        ("wait", 4.0),
        ("key", 4),   # BACK
        ("wait", 3.0),
    ],
    "demo_speed_pause": [
        ("wait", 8.0),
        ("tap", "speed"),
        ("wait", 5.0),
        ("key", 4),
        ("wait", 2.0),
        ("tap", "pause"),
        ("wait", 5.0),
        ("tap", "play"),
        ("wait", 5.0),
    ],
    "demo_camera": [
        ("wait", 8.0),
        ("tap", "camera"),
        ("wait", 6.0),
        ("key", 4),
        ("wait", 3.0),
    ],
    "demo_downloads": [
        ("wait", 8.0),
        ("tap", "downloads"),
        ("wait", 7.0),
        ("key", 4),
        ("wait", 3.0),
    ],
    "demo_links": [
        ("wait", 8.0),
        ("tap", "links"),
        ("wait", 6.0),
        ("key", 4),
        ("wait", 2.0),
        ("tap", "browser"),
        ("wait", 8.0),
        ("key", 4),
        ("wait", 3.0),
    ],
}


class AndroidDemoError(RuntimeError):
    pass


class Emulator:
    """Headless Android emulator bound to one AVD, with UI automation helpers."""

    def __init__(self, sdk_root: Path, avd_name: str = "bittergiggle-tour",
                 system_image: str = "system-images;android-31;google_apis;x86_64",
                 boot_timeout: int = 900):
        self.sdk_root = Path(sdk_root)
        self.avd_name = avd_name
        self.system_image = system_image
        self.boot_timeout = boot_timeout
        self.adb = self.sdk_root / "platform-tools" / "adb"
        self.emulator_bin = self.sdk_root / "emulator" / "emulator"
        self.avdmanager = self.sdk_root / "cmdline-tools" / "latest" / "bin" / "avdmanager"
        self._proc: subprocess.Popen | None = None
        self._recording: subprocess.Popen | None = None

    def _sh(self, cmd: list[str], **kwargs) -> subprocess.CompletedProcess:
        return subprocess.run([str(c) for c in cmd], capture_output=True, text=True, **kwargs)

    def adb_shell(self, args: list[str], timeout: int = 60) -> str:
        result = self._sh([self.adb, "shell", *args], timeout=timeout)
        return result.stdout

    # ---- lifecycle -------------------------------------------------

    def start(self) -> None:
        if not self.emulator_bin.exists():
            raise AndroidDemoError(f"emulator binary not found at {self.emulator_bin}")
        self._sh([self.adb, "start-server"], timeout=60)
        if not self._avd_exists():
            self._create_avd()
        cmd = [
            self.emulator_bin, "-avd", self.avd_name,
            "-no-window", "-gpu", "swiftshader_indirect",
            "-no-snapshot", "-no-boot-anim", "-no-audio",
            "-memory", "3072", "-cores", "4", "-camera-back", "none",
        ]
        self._proc = subprocess.Popen([str(c) for c in cmd],
                                      stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        self._wait_for_boot()
        for setting in ("window_animation_scale", "transition_animation_scale",
                        "animator_duration_scale"):
            self.adb_shell(["settings", "put", "global", setting, "0"])
        print("Emulator booted.", flush=True)

    def _avd_exists(self) -> bool:
        result = self._sh([self.emulator_bin, "-list-avds"], timeout=60)
        return self.avd_name in result.stdout.split()

    def _create_avd(self) -> None:
        image_dir = self.sdk_root / "system-images"
        if not any(image_dir.rglob("*")):
            raise AndroidDemoError(f"system image missing under {image_dir}")
        creation = subprocess.run(
            ["bash", "-c",
             f'echo no | "{self.avdmanager}" create avd -n {self.avd_name} '
             f'-k "{self.system_image}" -d pixel_6 --force'],
            capture_output=True, text=True, timeout=300,
        )
        if creation.returncode != 0:
            raise AndroidDemoError(f"avdmanager failed: {creation.stderr.strip()[:400]}")

    def _wait_for_boot(self) -> None:
        deadline = time.monotonic() + self.boot_timeout
        self._sh([self.adb, "wait-for-device"], timeout=self.boot_timeout)
        while time.monotonic() < deadline:
            out = self.adb_shell(["getprop", "sys.boot_completed"], timeout=30).strip()
            if out == "1":
                return
            time.sleep(5)
        raise AndroidDemoError("Emulator did not finish booting in time.")

    def install(self, apk: Path) -> None:
        result = self._sh([self.adb, "install", "-r", "-g", str(apk)], timeout=600)
        if "Success" not in result.stdout:
            raise AndroidDemoError(f"APK install failed: {(result.stderr or result.stdout)[:400]}")

    def launch_app(self) -> None:
        self.adb_shell(["am", "force-stop", PACKAGE])
        time.sleep(1.5)
        result = self._sh([self.adb, "shell", "am", "start", "-n", ACTIVITY], timeout=60)
        if "Error" in result.stdout:
            raise AndroidDemoError(f"am start failed: {result.stdout[:300]}")
        time.sleep(4)

    def stop_app(self) -> None:
        self.adb_shell(["am", "force-stop", PACKAGE])

    def close(self) -> None:
        if self._recording:
            self.stop_screenrecord()
        if self._proc:
            self._sh([self.adb, "emu", "kill"], timeout=30)
            try:
                self._proc.wait(timeout=60)
            except subprocess.TimeoutExpired:
                self._proc.kill()

    # ---- UI automation ---------------------------------------------

    def dump_ui(self) -> str:
        self.adb_shell(["uiautomator", "dump", "/sdcard/bittergiggle_ui.xml"], timeout=60)
        time.sleep(1.0)
        result = self._sh([self.adb, "exec-out", "cat", "/sdcard/bittergiggle_ui.xml"], timeout=60)
        return result.stdout

    def tap_element(self, key: str) -> bool:
        candidates = UI_KEYS.get(key, [key])
        xml = self.dump_ui()
        if not xml.strip():
            return False
        try:
            root = ET.fromstring(xml)
        except ET.ParseError:
            return False
        for node in root.iter("node"):
            haystack = " ".join(filter(None, [
                node.get("text", ""), node.get("content-desc", ""),
            ]))
            if not haystack:
                continue
            for candidate in candidates:
                if candidate in haystack:
                    bounds = node.get("bounds", "")
                    center = _bounds_center(bounds)
                    if center:
                        x, y = center
                        self.adb_shell(["input", "tap", str(x), str(y)], timeout=30)
                        time.sleep(1.5)
                        return True
        return False

    # ---- screen recording -------------------------------------------

    def start_screenrecord(self, name: str, max_seconds: int = 170) -> None:
        remote = f"/sdcard/{name}.mp4"
        self._recording = subprocess.Popen(
            [str(self.adb), "shell",
             f"screenrecord --size 1080x2340 --bit-rate 12000000 "
             f"--time-limit {max_seconds} {remote}"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        )
        time.sleep(2.0)

    def stop_screenrecord(self) -> None:
        if not self._recording:
            return
        pid = self.adb_shell(["pidof", "screenrecord"], timeout=30).strip()
        if pid:
            self.adb_shell(["kill", "-2", pid.split()[0]], timeout=30)
        try:
            self._recording.wait(timeout=30)
        except subprocess.TimeoutExpired:
            self._recording.kill()
        self._recording = None
        time.sleep(3.0)

    def pull(self, remote: str, local: Path) -> None:
        local.parent.mkdir(parents=True, exist_ok=True)
        self._sh([self.adb, "pull", remote, str(local)], timeout=300)


def _bounds_center(bounds: str) -> tuple[int, int] | None:
    try:
        parts = bounds.replace("][", "|").strip("[]").split("|")
        x1, y1 = (int(v) for v in parts[0].split(","))
        x2, y2 = (int(v) for v in parts[1].split(","))
    except (ValueError, IndexError):
        return None
    if x2 <= x1 or y2 <= y1:
        return None
    return (x1 + x2) // 2, (y1 + y2) // 2


def record_demos(emu: Emulator, out_dir: Path,
                 ids: list[str] | None = None) -> dict[str, Path]:
    """Record every requested demo scenario; failures are logged, not fatal."""
    results: dict[str, Path] = {}
    wanted = ids or list(SCENARIOS)
    out_dir = Path(out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    for demo_id in wanted:
        steps = SCENARIOS.get(demo_id)
        if not steps:
            print(f"Demo {demo_id}: unknown scenario, skipping.", flush=True)
            continue
        estimated = sum(s[1] for s in steps if s[0] == "wait") + 30.0
        limit = min(170, max(60, int(estimated)))
        print(f"Demo {demo_id}: recording ({limit}s budget)...", flush=True)
        try:
            emu.launch_app()
            emu.start_screenrecord(demo_id, max_seconds=limit)
            missed: list[str] = []
            for kind, value in steps:
                if kind == "tap":
                    if not emu.tap_element(value):
                        missed.append(value)
                elif kind == "key":
                    emu.adb_shell(["input", "keyevent", str(value)], timeout=30)
                    time.sleep(2.0)
                elif kind == "wait":
                    time.sleep(float(value))
            emu.stop_screenrecord()
            local = out_dir / f"{demo_id}.mp4"
            emu.pull(f"/sdcard/{demo_id}.mp4", local)
            if local.exists() and local.stat().st_size > 50_000:
                results[demo_id] = local
                print(f"Demo {demo_id}: recorded {local.stat().st_size} bytes.", flush=True)
            else:
                print(f"Demo {demo_id}: recording missing or too small.", flush=True)
            if missed:
                print(f"Demo {demo_id}: elements not found: {missed}", flush=True)
        except Exception as exc:  # noqa: BLE001 - demos must never break the build
            print(f"Demo {demo_id}: FAILED ({exc}); continuing.", flush=True)
            try:
                emu.stop_screenrecord()
            except Exception:  # noqa: BLE001
                pass
    return results
