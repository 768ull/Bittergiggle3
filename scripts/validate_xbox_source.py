#!/usr/bin/env python3
"""Static source checks for the Xbox Developer Mode UWP project."""
from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PROJECT = ROOT / "xbox" / "BittergiggleXbox.csproj"
MANIFEST = ROOT / "xbox" / "Package.appxmanifest"
APP_XAML = ROOT / "xbox" / "App.xaml"
MAIN_XAML = ROOT / "xbox" / "MainPage.xaml"
MAIN_CS = ROOT / "xbox" / "MainPage.xaml.cs"

for path in (PROJECT, MANIFEST, APP_XAML, MAIN_XAML):
    ET.parse(path)

project = PROJECT.read_text(encoding="utf-8")
manifest = MANIFEST.read_text(encoding="utf-8")
xaml = MAIN_XAML.read_text(encoding="utf-8")
code = MAIN_CS.read_text(encoding="utf-8")

if 'Name="Windows.Xbox"' not in manifest:
    raise SystemExit("Package manifest must target Windows.Xbox.")
if 'MinVersion="10.0.14393.0"' not in manifest:
    raise SystemExit("Xbox target must meet the documented minimum API version.")
if 'Publisher="CN=Bittergiggle Xbox DevMode"' not in manifest:
    raise SystemExit("Manifest publisher must match the CI signing certificate.")
if "mp:PhoneIdentity" not in manifest or "PhoneProductId=" not in manifest or "PhonePublisherId=" not in manifest:
    raise SystemExit("Appx manifest must include the PhoneIdentity element required by the packaging target.")
if 'Platform Condition=" \'$(Platform)\' == \'\' ">x64</Platform>' not in project:
    raise SystemExit("Xbox package must default to x64.")
if "<PlatformTarget>x64</PlatformTarget>" not in project:
    raise SystemExit("UWP CoreRuntime must receive PlatformTarget=x64.")
if any(token in xaml for token in ("XYFocusKeyboardNavigation", "ColumnSpacing", " Spacing=")):
    raise SystemExit("XAML uses a member newer than the declared Xbox minimum API contract.")
if "WebView2" in code or "PySide6" in code:
    raise SystemExit("Xbox app must use the UWP WebView and UWP APIs, not the desktop stack.")
for unsupported in ("IsWebGLSupported", "operation.Cancel()", "args.Handled"):
    if unsupported in code:
        raise SystemExit(f"Unsupported UWP API usage found: {unsupported}")
# Xbox UWP supplies directional focus navigation for focusable controls.
# Keep the initial focus explicit and B/Back handling wired in code below.
# These are not valid UWP members on the specified controls. Catch them
# before invoking the Windows XAML compiler, which otherwise fails late.
root_xaml = ET.parse(MAIN_XAML).getroot()
for element in root_xaml.iter():
    local_name = element.tag.rsplit("}", 1)[-1]
    if local_name == "Grid" and "TabNavigation" in element.attrib:
        raise SystemExit("Grid.TabNavigation is not a supported UWP property; use XYFocusKeyboardNavigation.")
    if local_name == "WebView" and "IsTabStop" in element.attrib:
        raise SystemExit("WebView.IsTabStop is not a supported UWP property.")
if "CoreWindow_KeyDown" not in code or "VirtualKey.GamepadB" not in code:
    raise SystemExit("Controller B/Back handling is missing.")
if "definitely-not-a-real-video" in code:
    raise SystemExit("Unexpected placeholder token found.")

videos = (
    "Bittergiggle-Video-Original.mp4",
    "Bittergiggle-Video-Original-Art-Reversed-Audio.mp4",
    "Bittergiggle-Video-Inverted.mp4",
    "Bittergiggle-Video-Inverted-Art-Original-Audio.mp4",
)
for video in videos:
    if video not in project or video not in code:
        raise SystemExit(f"Xbox project does not package/use required video: {video}")

for method in (
    "ShowVideoCustomizationAsync",
    "SaveVideoAsync",
    "ShowDownloadsAsync",
    "DownloadBrowserFileAsync",
    "ShowCreatorLinksAsync",
):
    if method not in code:
        raise SystemExit(f"Required Xbox feature method missing: {method}")

handlers = re.findall(r'Click="([A-Za-z0-9_]+)"', xaml)
for handler in handlers:
    if not re.search(r"\b" + re.escape(handler) + r"\s*\(", code):
        raise SystemExit(f"XAML click handler is not implemented: {handler}")

print(
    "PASS: Xbox UWP manifest, XAML, x64 target, gamepad navigation, "
    "download actions and four video combinations validated.",
    flush=True,
)
