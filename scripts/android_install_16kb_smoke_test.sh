#!/usr/bin/env bash
set -euo pipefail

APK="app/build/outputs/apk/release/app-release.apk"
PACKAGE="com.bittergiggle.android"

test -s "$APK"
page_size="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
if [[ "$page_size" != "16384" ]]; then
  echo "::error::Expected the 16 KB Android emulator image, got page size: $page_size"
  exit 1
fi
echo "Verified Android runtime page size: $page_size"

adb install --no-incremental -r "$APK"
adb shell cmd package list packages | grep -Fx "package:$PACKAGE"
adb shell monkey -p "$PACKAGE" 1

launched=0
for attempt in $(seq 1 20); do
  if adb shell pidof "$PACKAGE" | grep -Eq '[0-9]'; then
    launched=1
    break
  fi
  sleep 1
done

if [ "$launched" -ne 1 ]; then
  adb logcat -d -s AndroidRuntime:E PackageManager:E
  echo "::error::Bittergiggle did not stay alive after installation on the 16 KB Android image."
  exit 1
fi

if adb logcat -d -s AndroidRuntime:E | grep -Fq 'FATAL EXCEPTION'; then
  adb logcat -d -s AndroidRuntime:E
  echo "::error::Bittergiggle crashed immediately after installation on the 16 KB Android image."
  exit 1
fi

echo "ANDROID_15_16KB_INSTALL_AND_LAUNCH_OK"
