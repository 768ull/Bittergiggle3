# Bittergiggle for Googlebook — Linux edition

The Googlebook Android app is the adaptive APK built from the Android project. The Linux edition is a separate desktop app that runs inside the Debian Linux VM provided by the Googlebook Terminal.

## Choose the correct architecture

In the Googlebook Terminal, run:

```bash
dpkg --print-architecture
```

Use the matching package:

- `amd64`: Intel/x86-64 Googlebook. Install the `bittergiggle_2.1.0_amd64.deb` package.
- `arm64`: Qualcomm/Snapdragon Googlebook. Install the `bittergiggle_2.1.0_arm64.deb` package.

The build workflow also produces a portable TAR.GZ for each architecture. The ARM64 build targets glibc 2.39 or newer; the x86-64 build targets glibc 2.35 or newer.

## Install the Debian package

After downloading the artifact and making it available inside the Linux VM:

```bash
sudo apt update
sudo apt install ./bittergiggle_2.1.0_amd64.deb
```

For Snapdragon/ARM64, replace the filename with `bittergiggle_2.1.0_arm64.deb`.

Launch the app with:

```bash
bittergiggle
```

Googlebook's Terminal help describes graphical Linux programs as opening in its alternate graphics screen. In the Terminal window, select the computer icon to view GUI apps.

## Portable edition

Extract the matching TAR.GZ archive, open the extracted folder and run:

```bash
./Executar-Bittergiggle.sh
```

The portable bundle includes the application and its assets. It still requires the Linux graphics and audio libraries provided by the Debian VM.

## Keyboard, mouse and touchscreen

The Linux desktop app keeps its mouse context menus and adds larger touch targets. Qt is configured to translate unhandled touchscreen taps into normal widget clicks, so the existing buttons and menus work with touchscreens as well as a mouse.

Keyboard shortcuts:

- `Space`: pause or resume the soundtrack.
- `R`: switch between original and reversed soundtrack.
- `Ctrl+L`: open the browser and select its address bar.
- `Ctrl+D`: open the downloads manager.
- `Esc`: go back in the browser or return to the main screen.
- `X`: close the application.

Text fields, browser content, sliders and buttons keep their own keyboard interaction rather than being intercepted by the media shortcuts.

## Build and validation

Run **Actions → Build Bittergiggle Linux for Googlebook**. The workflow creates separate native builds on x86-64 and ARM64 runners, validates the bundled executable, and uploads a Debian package plus a portable archive for each architecture.

These packages are for the Googlebook Debian Linux VM. They are not Android APKs and do not replace the native Googlebook/Android version.


## Vídeos offline e personalização

O menu `⬇ Baixar mídia` inclui quatro vídeos MP4 prontos, empacotados no aplicativo. Eles cobrem todas as combinações: imagem normal + áudio original; imagem normal + áudio invertido; imagem espelhada horizontalmente + áudio original; imagem espelhada horizontalmente + áudio invertido.

A opção `PERSONALIZAR VÍDEO` permite escolher a imagem e o áudio separadamente e salvar a combinação correspondente sem internet, sem FFmpeg instalado e sem conversão durante o download.
