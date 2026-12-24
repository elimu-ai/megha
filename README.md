# Megha (`ai.elimu.megha`)

An offline Android game for learning to read Hindi syllables by blending two sounds, e.g. म + आ = मा.

- Levels: म न स ल र, each with आ ई ऊ ए ओ.
- Each level: blend the two sounds, find the syllable you hear, then read a syllable and pick its sound.
- An astronaut's mouth follows each sound and syllable.
- Progress is stored on the device only. It is not yet connected to the Content Provider or analytics.

## Build

Ubuntu 24.04:

    sudo apt-get install default-jdk aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
    sh build.sh

The APK is written to `build/megha-0.4.apk`, signed with a throwaway debug key. It is not for release.

## Regenerating assets

Needs `espeak-ng`, `ffmpeg`, and Python with Pillow, NumPy and OpenCV.

    python3 make_audio.py   # assets/audio/*.ogg
    python3 make_mouth.py   # assets/mouth.js and assets/astronaut_nomouth.png (run after make_audio.py)
    python3 make_art.py     # assets/bg.jpg and res/drawable/icon.png

## Before release

- **Audio** is synthetic. Have a Hindi speaker check it, or replace it with recordings (same file names).
- **Astronaut illustration** (`assets/astronaut*.png`, and the icon made from it): the source and license are not yet confirmed. Do not assume the MIT license covers it.
- **Font** `assets/font.ttf` is Noto Sans Devanagari, under the SIL Open Font License (`assets/OFL.txt`).
