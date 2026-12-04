# Third-party software notices

## VoiceChanger 2.1.0 — neboyang

- Source: https://github.com/neboyang/VoiceChanger
- Project/API wrapper: Apache License 2.0. See `licenses/VoiceChanger-APACHE-2.0.txt`.
- The Bittergiggle app uses its Java-callable `SoundTouch` JNI API for pitch, tempo and rate processing.
- Maven artifact: `com.github.neboyang:VoiceChanger:2.1.0` from JitPack.

## SoundTouch 2.4.1

- Source: https://codeberg.org/soundtouch/soundtouch
- License: GNU Lesser General Public License, version 2.1. See `licenses/SoundTouch-COPYING.TXT`.
- VoiceChanger packages SoundTouch as a dynamically linked native `libsoundtouch.so`.
- The Bittergiggle application does not modify the SoundTouch source. Its additional robot, echo, radio, reverb, bit-crush, tremolo, flanger, megaphone and stereo effects are independently implemented in `SmartMediaExporter.java`.

The visible effect names and preset parameters are independently implemented in `BittergiggleVoiceEffects.java`; no Baviux source code, artwork, recordings or proprietary effect files are included. When redistributing this APK, retain these notices and comply with the respective licenses. The LGPL-covered SoundTouch source is publicly available from the upstream repository linked above.
