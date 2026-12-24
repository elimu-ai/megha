# Megha (`ai.elimu.megha`)

An offline Android game for learning to read Hindi syllables by blending two sounds, e.g. म + आ = मा.

- Levels: म न स ल र, each with आ ई ऊ ए ओ.
- Each level: blend the two sounds, find the syllable you hear, then read a syllable and pick its sound.
- An astronaut's mouth follows each sound and syllable.
- Progress is stored on the device only. It is not yet connected to the Content Provider or analytics.

## Build

Kotlin and Jetpack Compose. Needs JDK 17 and the Android SDK (platform 36).

    ./gradlew build

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Regenerating assets

Needs `espeak-ng`, `ffmpeg`, and Python with Pillow, NumPy and OpenCV.

    python3 make_audio.py   # app/src/main/assets/audio/*.ogg
    python3 make_mouth.py   # mouth timings and the mouthless astronaut (run after make_audio.py)
    python3 make_art.py     # background and icon

## Before release

- **Audio** is synthetic. Have a Hindi speaker check it, or replace it with recordings (same file names).
- **Astronaut illustration** (`app/src/main/res/drawable-nodpi/astronaut*.png`, and the icon made from it): the source and license are not yet confirmed. Do not assume the MIT license covers it.
- **Font** `app/src/main/res/font/noto_sans_devanagari_bold.ttf` is Noto Sans Devanagari, under the SIL Open Font License (`app/src/main/assets/OFL.txt`).
