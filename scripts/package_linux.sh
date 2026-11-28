#!/usr/bin/env bash
set -euo pipefail

ROOT="$(pwd)"
BUNDLE="$ROOT/dist/Bittergiggle"
PACKAGES="$ROOT/dist-packages/linux"
mkdir -p "$PACKAGES"
test -s "$BUNDLE/Bittergiggle"

# Portable PyInstaller directory.
tar -C "$ROOT/dist" -czf "$PACKAGES/Bittergiggle-for-the-Linux-Portable-x86_64.tar.gz" Bittergiggle

APPDIR="$RUNNER_TEMP/Bittergiggle.AppDir"
mkdir -p "$APPDIR/usr/lib/bittergiggle" \
         "$APPDIR/usr/share/applications" \
         "$APPDIR/usr/share/icons/hicolor/512x512/apps"
cp -a "$BUNDLE/." "$APPDIR/usr/lib/bittergiggle/"
install -m 0644 desktop/assets/Bittergiggle-icon.png "$APPDIR/bittergiggle.png"
install -m 0644 desktop/assets/Bittergiggle-icon.png \
  "$APPDIR/usr/share/icons/hicolor/512x512/apps/bittergiggle.png"

cat > "$APPDIR/AppRun" <<'EOF'
#!/bin/sh
HERE="$(dirname "$(readlink -f "$0")")"
exec "$HERE/usr/lib/bittergiggle/Bittergiggle" "$@"
EOF
chmod 0755 "$APPDIR/AppRun"

cat > "$APPDIR/bittergiggle.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=Bittergiggle for the Linux
Comment=Original Bittergiggle art, audio controls, internal Chromium browser and downloads
Exec=AppRun
Icon=bittergiggle
Terminal=false
Categories=Game;Utility;
StartupWMClass=Bittergiggle
EOF
cp "$APPDIR/bittergiggle.desktop" "$APPDIR/usr/share/applications/bittergiggle.desktop"
desktop-file-validate "$APPDIR/bittergiggle.desktop"

APPIMAGETOOL="$RUNNER_TEMP/appimagetool-x86_64.AppImage"
wget -q https://github.com/AppImage/appimagetool/releases/download/1.9.1/appimagetool-x86_64.AppImage -O "$APPIMAGETOOL"
chmod 0755 "$APPIMAGETOOL"
ARCH=x86_64 APPIMAGE_EXTRACT_AND_RUN=1 "$APPIMAGETOOL" "$APPDIR" \
  "$PACKAGES/Bittergiggle-for-the-Linux-x86_64.AppImage"
chmod 0755 "$PACKAGES/Bittergiggle-for-the-Linux-x86_64.AppImage"

STAGE="$RUNNER_TEMP/bittergiggle-linux-root"
mkdir -p "$STAGE/DEBIAN" "$STAGE/usr/lib/bittergiggle" "$STAGE/usr/bin" \
         "$STAGE/usr/share/applications" "$STAGE/usr/share/icons/hicolor/512x512/apps"
cp -a "$BUNDLE/." "$STAGE/usr/lib/bittergiggle/"
cat > "$STAGE/usr/bin/bittergiggle" <<'EOF'
#!/bin/sh
exec /usr/lib/bittergiggle/Bittergiggle "$@"
EOF
chmod 0755 "$STAGE/usr/bin/bittergiggle"
install -m 0644 "$APPDIR/bittergiggle.desktop" "$STAGE/usr/share/applications/bittergiggle.desktop"
sed -i 's|Exec=AppRun|Exec=/usr/bin/bittergiggle|' "$STAGE/usr/share/applications/bittergiggle.desktop"
install -m 0644 desktop/assets/Bittergiggle-icon.png \
  "$STAGE/usr/share/icons/hicolor/512x512/apps/bittergiggle.png"

cat > "$STAGE/DEBIAN/control" <<'EOF'
Package: bittergiggle
Version: 2.0.0
Section: games
Priority: optional
Architecture: amd64
Maintainer: Bittergiggle
Depends: libc6 (>= 2.35), libgl1, libegl1, libx11-6, libxext6, libxrandr2, libxcursor1, libxinerama1, libxi6, libxkbcommon-x11-0, libxcb-cursor0, libxcb-icccm4, libxcb-keysyms1, libxcb-shape0, libxcb-xinerama0, libxcb-randr0, libxcb-render-util0, libxcb-xfixes0, libnss3, libasound2 | libasound2t64
Description: Bittergiggle for the Linux
 Desktop edition with original console artwork, dual soundtrack, internal browser and downloads.
EOF
chmod 0755 "$STAGE/DEBIAN"
chmod 0644 "$STAGE/DEBIAN/control"
dpkg-deb --root-owner-group --build -Zxz "$STAGE" \
  "$PACKAGES/bittergiggle_2.0.0_amd64.deb"
dpkg-deb --info "$PACKAGES/bittergiggle_2.0.0_amd64.deb"

rm -rf "$STAGE/DEBIAN"
RPM_TOP="$RUNNER_TEMP/rpmbuild"
mkdir -p "$RPM_TOP/BUILD" "$RPM_TOP/BUILDROOT" "$RPM_TOP/RPMS" \
         "$RPM_TOP/SOURCES" "$RPM_TOP/SPECS" "$RPM_TOP/SRPMS"
cat > "$RPM_TOP/SPECS/bittergiggle.spec" <<'EOF'
Name: bittergiggle
Version: 2.0.0
Release: 1
Summary: Bittergiggle for the Linux
License: Proprietary
BuildArch: x86_64
Requires: glibc >= 2.35, alsa-lib, libX11, libXext, libXrandr, libXcursor, libXinerama, libXi, mesa-libGL, nss, libxkbcommon-x11, xcb-util-cursor
AutoReqProv: no

%description
Bittergiggle desktop application with original artwork, dual soundtrack, Chromium browser and download manager.

%install
rm -rf %{buildroot}
mkdir -p %{buildroot}
cp -a %{_stagepath}/. %{buildroot}/

%files
/usr/bin/bittergiggle
/usr/lib/bittergiggle
/usr/share/applications/bittergiggle.desktop
/usr/share/icons/hicolor/512x512/apps/bittergiggle.png
EOF
rpmbuild -bb --define "_topdir $RPM_TOP" --define "_stagepath $STAGE" \
  "$RPM_TOP/SPECS/bittergiggle.spec"
install -m 0644 "$RPM_TOP/RPMS/x86_64/bittergiggle-2.0.0-1.x86_64.rpm" \
  "$PACKAGES/bittergiggle-2.0.0-1.x86_64.rpm"

for package in "$PACKAGES"/*; do
  test -s "$package"
  echo "$(basename "$package"): $(stat -c '%s bytes' "$package")"
done
