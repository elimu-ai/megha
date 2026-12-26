# Megha (`ai.elimu.megha`)

An offline Android game for learning to read syllables by blending two sounds, e.g. म + ा = मा or a + t = at. The syllables, and their language, come from the Content Provider. Spoken instructions follow the device locale (English, or Hindi for any other language).

- Syllables are the pairs of adjacent letter-sounds within the words of the [Content Provider](https://github.com/elimu-ai/content-provider), taught in order of how often they occur (the usage counts of the words, as in [Kukariri](https://github.com/elimu-ai/kukariri)).
- A pair is taught once the child has mastered both letter-sounds (the two most recent letter identification assessments in [Analytics](https://github.com/elimu-ai/analytics) were correct). Five syllables per level.
- Each level: blend the two sounds, find the syllable you hear, then read a syllable and pick its sound.
- An astronaut's mouth follows each sound and syllable.
- Progress is stored on the device. Each blend is reported to Analytics as a literacy learning event, and first answers to listening questions and reading checks as assessment events.

## Requirements

The Content Provider and Analytics apps. Until two syllables can be read, the game stays locked. Syllables without a bundled clip need a Hindi or English text-to-speech voice (install it for offline use).

## Build

Kotlin and Jetpack Compose. Needs JDK 17 and the Android SDK (platform 36).

    ./gradlew build

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Releases

Every merge to `main` runs the `Release` workflow. It tags the version in `app/build.gradle`, moves `main` on to the next `-SNAPSHOT` version, and attaches a signed APK to the GitHub release.

It needs the secrets `SIGN_ANDROID_KEY` (the keystore, base64 encoded), `SIGN_ANDROID_ALIAS`, `SIGN_ANDROID_KEY_STORE_PASSWORD` and `SIGN_ANDROID_KEY_PASSWORD`.

## Regenerating assets

The text and sound of each bundled clip are listed in `app/src/main/assets/clips.json`. Regenerating needs `espeak-ng`, `ffmpeg`, and Python with Pillow, NumPy and OpenCV.

    python3 make_audio.py   # app/src/main/assets/audio/*.ogg
    python3 make_mouth.py   # mouth timings and the mouthless astronaut (run after make_audio.py)
    python3 make_art.py     # background and icon

## Before release

- **Audio** is synthetic. Have Hindi and English speakers check it, or replace it with recordings (same file names).
- **Astronaut illustration** (`app/src/main/res/drawable-nodpi/astronaut*.png`, and the icon made from it): the source and license are not yet confirmed. Do not assume the MIT license covers it.
- **Font** `app/src/main/res/font/noto_sans_devanagari_bold.ttf` is Noto Sans Devanagari, under the SIL Open Font License (`app/src/main/assets/OFL.txt`).
