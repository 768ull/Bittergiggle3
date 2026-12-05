# Bittergiggle for Xbox — Developer Mode

**Target consoles:** Xbox One (original model), Xbox One S, Xbox One X, Xbox Series S and Xbox Series X.

**Package:** signed x64 UWP `.appx`, built for the `Windows.Xbox` device family. This is a Developer Mode test app, not a retail Microsoft Store submission, Xbox GDK title, or modified console firmware.

## Features in this Xbox edition

- Full-screen native Xbox UWP interface, designed for the Xbox controller.
- D-pad and left-stick focus navigation; A selects and B goes back.
- Original Bittergiggle artwork and looping original/reversed soundtrack.
- Audio speed control from 0.5× through 2×, plus the option to mirror the artwork with reversed audio.
- Save original or horizontally mirrored artwork.
- Download original/reversed MP3 audio files with embedded cover metadata.
- Four offline MP4 combinations, packaged with the app:
  - Normal image + original audio.
  - Normal image + reversed audio.
  - Mirrored image + original audio.
  - Mirrored image + reversed audio.
- `PERSONALIZAR VÍDEO` selects image orientation and audio direction independently.
- Built-in UWP WebView browser, creator links and a session download manager.
- Direct downloadable file links can be saved through the Xbox file picker. Protected streams, DRM, temporary blob URLs and HLS/DASH playlists are not converted into ordinary files.

The bundled video choices are generated during CI. Saving a video on the console copies the selected MP4 from the installed package; no internet connection or FFmpeg installation is needed for those four videos.

## Activate Developer Mode on a retail console

1. On the Xbox, install and open Microsoft's **Dev Mode Activation** app from the Xbox Store.
2. Follow the activation flow shown by the app and complete the console registration.
3. Switch the console into Developer Mode and open **Dev Home**.
4. Enable **Device Portal** in Dev Home. Note the console's displayed address and use its pairing/login instructions.
5. Keep the Xbox and the computer used for installation on the same local network.

Developer Mode is separate from Retail Mode. Use **Leave developer mode** in Dev Home to restart the console in Retail Mode when you want to return to ordinary Xbox use. Some retail experiences and services are unavailable while Developer Mode is active.

## Install the Bittergiggle package

The Xbox release bundle contains:
- `Bittergiggle-Xbox-DevMode-1.0.0.appx` — the signed application package.
- `Bittergiggle-Xbox-DevMode.cer` — the public signing certificate used for this build.
- `LEIA-ME-XBOX.txt` — a compact copy of these installation notes.

1. Open the Xbox Device Portal from a browser on your computer using the address shown in Dev Home.
2. Sign in using the Device Portal credentials configured on the console and open its app sideload/install area (the Xbox Device Portal Home tab provides manual app sideloading).
3. Import/install the included public `.cer` certificate as a trusted package certificate, using the certificate controls provided by the portal or the console's developer settings.
4. Select the `.appx` file and install the package.
5. Return to Dev Home and launch Bittergiggle.

The package is signed with a Developer Mode test certificate. The certificate is public; never import a private `.pfx` signing key onto the console. CI creates the signing key on an ephemeral runner and keeps it out of the repository. Each preview build receives a new test certificate, so installing a later preview may require removing the previous app package first.

## Important test status

The GitHub workflow validates the UWP package structure, signing, source assets and build output. It cannot emulate a physical Xbox console. Controller behavior, WebView rendering, codec playback and installation must still be tested on an actual Xbox One S/X or Series S/X before calling this build hardware-verified.

The workflow creates a preview release for Developer Mode sideloading. It does not submit the app to the Microsoft Store.
