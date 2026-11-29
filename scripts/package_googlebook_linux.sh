#!/usr/bin/env bash
set -euo pipefail

ROOT="$(pwd)"
BUNDLE="$ROOT/dist/Bittergiggle"
VERSION="2.0.9"
PACKAGES="$ROOT/dist-packages/googlebook-linux"
mkdir -p "$PACKAGES"
test -x "$BUNDLE/Bittergiggle"

case "$(uname -m)" in
  x86_64)
    DEB_ARCH="amd64"
    PACKAGE_ARCH="x86_64"
    GLIBC_MIN="2.35"
    ;;
  aarch64|arm64)
    DEB_ARCH="arm64"
    PACKAGE_ARCH="aarch64"
    GLIBC_MIN="2.39"
    ;;
  *)
    echo "Unsupported Linux build architecture: $(uname -m)" >&2
    exit 1
    ;;
esac

# Add an obvious launcher to the portable package.
cat > "$BUNDLE/Executar-Bittergiggle.sh" <<'EOF'
#!/bin/sh
set -eu
HERE="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
exec "$HERE/Bittergiggle" "$@"
EOF
chmod 0755 "$BUNDLE/Executar-Bittergiggle.sh"

cat > "$BUNDLE/LEIA-ME-GOOGLEBOOK.txt" <<EOF
BITTERGIGGLE DESKTOP $VERSION — GOOGLEBOOK LINUX VM

Arquitetura: $PACKAGE_ARCH
Instalacao Debian: sudo apt install ./bittergiggle_${VERSION}_${DEB_ARCH}.deb
Depois, execute: bittergiggle

Pacote portatil:
1. Extraia o arquivo TAR.GZ.
2. Abra a pasta extraida.
3. Execute ./Executar-Bittergiggle.sh

O aplicativo grafico e executado dentro da VM Debian do Terminal do Googlebook.
EOF

# Portable bundle: includes the app, assets and a launcher script.
tar -C "$ROOT/dist" -czf   "$PACKAGES/Bittergiggle-Googlebook-Linux-${PACKAGE_ARCH}-${VERSION}.tar.gz"   Bittergiggle

STAGE="$RUNNER_TEMP/bittergiggle-googlebook-linux-root"
rm -rf "$STAGE"
mkdir -p "$STAGE/DEBIAN" "$STAGE/usr/lib/bittergiggle" "$STAGE/usr/bin" \
         "$STAGE/usr/share/applications" "$STAGE/usr/share/icons/hicolor/512x512/apps"
cp -a "$BUNDLE/." "$STAGE/usr/lib/bittergiggle/"
cat > "$STAGE/usr/bin/bittergiggle" <<'EOF'
#!/bin/sh
exec /usr/lib/bittergiggle/Bittergiggle "$@"
EOF
chmod 0755 "$STAGE/usr/bin/bittergiggle"

cat > "$STAGE/usr/share/applications/bittergiggle.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=Bittergiggle
Comment=Bittergiggle desktop edition for the Googlebook Linux VM
Exec=/usr/bin/bittergiggle
Icon=bittergiggle
Terminal=false
Categories=Game;Utility;
StartupWMClass=Bittergiggle
EOF
install -m 0644 desktop/assets/Bittergiggle-icon.png \
  "$STAGE/usr/share/icons/hicolor/512x512/apps/bittergiggle.png"

cat > "$STAGE/DEBIAN/control" <<EOF
Package: bittergiggle
Version: $VERSION
Section: games
Priority: optional
Architecture: $DEB_ARCH
Maintainer: Bittergiggle
Depends: libc6 (>= $GLIBC_MIN), libgl1, libegl1, libx11-6, libx11-xcb1, libxext6, libxrender1, libxrandr2, libxcursor1, libxinerama1, libxi6, libxkbcommon0, libxkbcommon-x11-0, libxcb-cursor0, libxcb-icccm4, libxcb-keysyms1, libxcb-image0, libxcb-shape0, libxcb-xinerama0, libxcb-randr0, libxcb-render-util0, libxcb-xfixes0, libxcb-sync1, libxcb-xkb1, libnss3, libasound2 | libasound2t64, libpulse0, libminizip1 | libminizip1t64, libopus0, libevent-2.1-7 | libevent-2.1-7t64, libdbus-1-3, libfontconfig1, libfreetype6, libglib2.0-0
Description: Bittergiggle desktop edition for Googlebook Linux
 Desktop interface with Chromium browser, downloads, media viewer and original/reversed music.
EOF
chmod 0755 "$STAGE/DEBIAN"
chmod 0644 "$STAGE/DEBIAN/control"

DEB="$PACKAGES/bittergiggle_${VERSION}_${DEB_ARCH}.deb"
dpkg-deb --root-owner-group --build -Zxz "$STAGE" "$DEB"
test -s "$DEB"
dpkg-deb --info "$DEB"
dpkg-deb -f "$DEB" Architecture | grep -Fxq "$DEB_ARCH"
dpkg-deb -f "$DEB" Version | grep -Fxq "$VERSION"

for package in "$PACKAGES"/*; do
  test -s "$package"
  echo "$(basename "$package"): $(stat -c '%s bytes' "$package")"
done
