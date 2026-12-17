# Pladio

A free, open-source music player for YouTube Music, with no ads, no account requirement and no subscription.

Pladio builds for **Android** and **Windows**.

- **Android app**: `app/` — built on shared code in `core/` and `shared/`.
- **Windows desktop app**: `desktop/` — built with Compose Desktop.

## Features

- Crossfade and Automix, Remix (slowed + reverb, nightcore, vaporwave and more)
- Lossless addon support (FLAC)
- 15-band equalizer and AutoEq
- Word-by-word synced lyrics, also offline
- Listen Together rooms
- Live radio, podcasts and audiobooks
- Song recognition, library import (Spotify and YouTube playlists), Last.fm and ListenBrainz
- Subsonic server support and local downloads

See [docs/features.md](docs/features.md) for the full feature list.

## Download

- **Android**: the APK from the [latest release](https://github.com/Thecodercomau/Pladio/releases/latest). Requires Android 8.0 or newer.
- **Windows**: the `.msi` installer, `.exe` installer or portable zip from the [latest release](https://github.com/Thecodercomau/Pladio/releases/latest).

## Build from source

Requires JDK 17 or newer. For the Android build you also need the Android SDK (platform 37, build-tools 36, NDK 27.2.12479018, CMake 3.22.1). For the Windows desktop build you need MinGW gcc on your `PATH` to compile the sound output.

```bash
# Android APK (debug)
./gradlew :app:assembleDebug

# Android release APK
./gradlew :app:assembleRelease

# Windows desktop tests and installers
./gradlew :desktop:test :desktop:packageMsi :desktop:packageExe
```

Android outputs are in `app/build/outputs/apk/`. Windows installers are in `desktop/build/compose/binaries/main/`.

The Android Telegram source uses TDLib. Build it first with `third_party/tdlib/build-android.sh` (see `third_party/tdlib/README.md`).

More build details are in [docs/building.md](docs/building.md).

## Author

Pladio is authored by **Thecodercomau**.

## License

Pladio is licensed under the GNU General Public License v3.0 (GPL-3.0). See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
