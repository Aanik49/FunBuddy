# Fun Buddy

Android app for making stickers, memes and GIFs. Kotlin, Jetpack Compose, fully offline.
Permissions: vibration, for the small buzz on taps, and on Android 8 and 9 storage, asked when a meme or GIF is
saved to the gallery.

## Build

Open the folder in Android Studio, or run from a terminal:

    set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
    gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug

Needs Android SDK platform 37.1. Runs on Android 8.0 (API 26) and up.

If Gradle stops with `Unable to establish loopback connection`, Java cannot open a socket in the temp
folder. Point it at another one: `set JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=F:/`

## Release

Create `keystore.properties` in the project root (git ignores it) with `storeFile`, `storePassword`,
`keyAlias` and `keyPassword`, then run `gradlew.bat :app:assembleRelease`. Without it the APK is unsigned.

## Art

- `art/` holds the sources: the original icon and mock, and the sheets made with Gemini.
- `tools/make_brand_assets.py` cuts the logo and launcher icon out of `art/icon_source.png`.
- `tools/cut_sticker_sheet.py` cuts a green-screen sheet into 512x512 stickers.

Both need Python with Pillow. The plan, UI system and status are in [docs/PLAN.md](docs/PLAN.md).
