# Building Pladio

Back to the [README](../README.md).

Pladio has two builds: the Android app (`:app` with `:core` and `:shared`) and the Windows desktop app (`:desktop`).

## Requirements

- JDK 21 (JDK 17 or newer works for the desktop build)
- Android SDK with platform 37, build-tools 36.0.0, NDK 27.2.12479018 and CMake 3.22.1, set through `ANDROID_HOME` or `local.properties`
- MinGW `gcc` on `PATH` for the Windows sound output (without it, the desktop falls back to Java Sound)

## Android

```bash
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/
./gradlew :app:assembleRelease      # app/build/outputs/apk/release/
./gradlew :app:testDebugUnitTest    # unit tests
./gradlew :core:testDebugUnitTest
./gradlew :shared:jvmTest
./gradlew :app:lintDebug            # lint
```

Each build makes one APK per processor type (`arm64-v8a` for most phones,
`armeabi-v7a`, `x86_64`) and a `universal` one that runs anywhere. Release
builds go through R8, which only removes unused code: nothing is renamed,
so crash logs stay readable (see `app/proguard-rules.pro`).

The Android release APK needs TDLib for Telegram. Build it first with
`third_party/tdlib/build-android.sh` (see `third_party/tdlib/README.md`).

## Windows desktop

```bash
./gradlew :desktop:test                        # unit tests
./gradlew :desktop:compileKotlin               # compile only
./gradlew :desktop:packageMsi                  # MSI installer
./gradlew :desktop:packageExe                  # EXE installer
./gradlew :desktop:createDistributable         # app image for the portable zip
```

The installers go to `desktop/build/compose/binaries/main/`.

## CI and releases

GitHub Actions builds and tests every push (`.github/workflows/ci.yml`).
Pushing a tag such as `v0.2.0` builds signed Android APKs and publishes them
as a GitHub release (`.github/workflows/release.yml`). Release signing uses
the repository secrets `PLADIO_KEYSTORE_BASE64`, `PLADIO_KEYSTORE_PASSWORD`,
`PLADIO_KEY_ALIAS` and `PLADIO_KEY_PASSWORD` when they are set, and the
debug key otherwise. Set the secrets before the first release: the in-app
updater can only install a release signed with the same key as the copy
already on the phone.

The Windows installers and portable zip are attached by
`.github/workflows/desktop-release.yml`.

## Project layout

```
app/src/main/java/com/pladio/
  data/innertube/   Innertube client and parser, StreamResolver (engine switch),
                    InnerTubeXResolver, PoToken WebView
  data/             account, downloads, library, history, lyrics, loudness, settings
  playback/         PlaybackService (ExoPlayer, cache, loudness, upgrade, sleep timer),
                    Crossfade, DSP
  ui/               Compose screens: home, explore, search, library, player, settings
core/src/main/java/com/pladio/   shared Android library
shared/                          Kotlin Multiplatform models, lyrics and room crypto
desktop/src/main/kotlin/com/pladio/desktop/   Windows desktop app
desktop/native/                  C helpers for audio and Windows media controls
third_party/                     TDLib, FFmpeg Dolby, miniaudio and fonts
docs/                            screenshots, banners and guides
```

The README's screenshots are drawn from the app's own screens by
`ReadmeScreenshotTest`, which runs when `PLADIO_SHOT_ART` points at a
folder of cover images (they aren't kept in the repository).
