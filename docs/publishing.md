# Publishing

This document covers preparing the Android app for a store submission.

The store-package workflow **prepares artifacts only**. It never creates a release or uploads to a store.

## Workflow

`.github/workflows/store-package.yml` (run it by hand) offers three formats:

- `signed-apk`: a signed release APK.
- `play-bundle`: a signed Android App Bundle (`.aab`).
- `fdroid-unsigned`: an unsigned universal release APK.

It builds and tests the `:app` module, copies the package to `dist/store/`, writes `SHA256SUMS.txt` and uploads the folder as an artifact.

Signed formats require the repository secrets `PLADIO_KEYSTORE_BASE64`, `PLADIO_KEYSTORE_PASSWORD`, `PLADIO_KEY_ALIAS` and `PLADIO_KEY_PASSWORD`. No signing key is included in artifacts. Never substitute a new signing key for an already-distributed app.

## Local commands

```bash
python scripts/prepare-store-package.py --commit FULL_40_CHARACTER_COMMIT_SHA
./gradlew :app:assembleRelease
./gradlew :app:assembleRelease -PunsignedRelease=true -PuniversalOnly=true
./gradlew :app:bundleRelease
```

`prepare-store-package.py` validates listing lengths and exports metadata under `build/store-package`. The APK and AAB commands place binaries in Gradle's normal output directories.

## Listing metadata

Metadata source: `fastlane/metadata/android/en-US`. Update the changelog matching `versionCode`, keep the app ID `com.pladio`, increment `versionCode` for releases and describe only shipped features. Review each store's privacy and data declarations against the actual code, including optional connected services.

## Signing

An F-Droid signing certificate normally differs from GitHub's. Cross-store updates require matching signatures, or an approved reproducible-build arrangement. Keep store channels clear for users.
