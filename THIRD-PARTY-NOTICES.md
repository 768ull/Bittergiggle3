# Third-party software notices

## VoiceChanger JNI bridge — neboyang

- Source: https://github.com/neboyang/VoiceChanger
- The JNI bridge in `app/src/main/cpp/soundtouch-jni.cpp` is based on the upstream VoiceChanger project and is provided under Apache License 2.0. See `licenses/VoiceChanger-APACHE-2.0.txt`.
- The Java JNI API used by Bittergiggle is a small local wrapper in `app/src/main/java/io/github/neboyang/voicechanger/SoundTouch.java`; it is not downloaded as a Maven/JitPack dependency.
- Upstream JitPack is not required by the Bittergiggle Android build.

## SoundTouch 2.4.1

- Source: https://codeberg.org/soundtouch/soundtouch
- License: GNU Lesser General Public License, version 2.1. See `app/src/main/cpp/soundtouch/COPYING.TXT` and `licenses/SoundTouch-COPYING.TXT`.
- SoundTouch C++ sources are bundled in `app/src/main/cpp/soundtouch/` and compiled into `libsoundtouch.so` by the Android NDK/CMake for armeabi-v7a, arm64-v8a, x86 and x86_64.
- The upstream NOTICE is preserved at `licenses/NOTICE-SoundTouch.txt`.
- The Bittergiggle application does not change the SoundTouch source. Its additional robot, echo, radio, reverb, bit-crush, tremolo, flanger, megaphone and stereo effects are independently implemented in `SmartMediaExporter.java`.

The visible effect names and preset parameters are independently implemented in `BittergiggleVoiceEffects.java`; no Baviux source code, artwork, recordings or proprietary effect files are included. When redistributing this APK, retain these notices and comply with the respective licenses. The LGPL-covered SoundTouch source is included in the repository and must remain available under LGPL v2.1.
