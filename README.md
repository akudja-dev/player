# Koel Player (Android)

[![Release](https://github.com/akudja-dev/player/actions/workflows/release.yml/badge.svg)](https://github.com/akudja-dev/player/actions/workflows/release.yml)

An Android app for [Koel](https://koel.dev), the self-hosted music streaming server. It offers the
full mobile experience that the in-browser player's
[limitations](https://docs.koel.dev/#mobile-support-and-limitation) cannot, without any web view.

This repository is a fork of [koel/player](https://github.com/koel/player) that holds the
**Android** app only. The iOS app lives in the upstream repository.

## Differences from upstream

Functional changes:

- Lyrics support is removed from both the shared layer and the UI.
- Songs can be deleted from the library straight from the app.
- The server's media folder can be rescanned, and the app asks for a scan when it starts.

Android UI and behaviour:

- A floating dock whose mini player slides out and folds back into it.
- Track rows show their length and a favorite heart, sort by length, and scroll smoothly.
- The home header mesh fades out cleanly instead of being painted over.
- The player's action buttons are evened out and the caption row under them is dropped.
- The home-screen widget has a working skip button (from 3 cells and up), keeps its covers, and
  routes playback through an invisible activity so it never pollutes the recent-tasks list.
- One motion language (`KoelMotion`) holds every spring, easing and fixed timing, so the player's
  animation is tuned from a single place.

## Download

The latest installable APK is published on the
[Releases](https://github.com/akudja-dev/player/releases) page. You can also build and install it
yourself:

```
./gradlew :android:assembleDebug
```

## Building

Requirements: JDK 21 and the Android SDK (API 37).

```
./gradlew :android:assembleDebug      # debug build, application id .debug
./gradlew :android:assembleRelease    # release build, minified
```

Release signing resolves in this order: a `key.properties` file at the repository root points at
your own keystore, otherwise the build falls back to the debug keystore, so a fresh checkout always
produces a directly installable APK.

## Versioning

- `versionName` follows [Semantic Versioning](https://semver.org). It lives in
  `android/build.gradle.kts` alongside `versionCode`.
- `versionCode` is a monotonically increasing integer that orders updates.
- Release notes come from [CHANGELOG.md](CHANGELOG.md). Add an entry for a version before tagging.
- A release is cut by pushing a tag named like the version, for example `v3.0.0`.

## Releases

The `release` workflow runs on every `v*` tag: it runs the unit tests, builds a signed APK and
publishes it as a GitHub Release (marked Latest) using the top section of `CHANGELOG.md` as the notes.

Releases are signed with one permanent key, so every version installs over the previous one. The key
comes from the `RELEASE_KEYSTORE_BASE64` and `RELEASE_KEYSTORE_PASSWORD` repository secrets. The
workflow stops before publishing when the APK's certificate isn't the one named in
`RELEASE_CERT_SHA256`.

## Project layout

- `shared/`: Kotlin Multiplatform code (models, API, state) the app is built on. Tests:
  `./gradlew :shared:testAndroidHostTest`.
- `android/`: the Jetpack Compose Android app. Build: `./gradlew :android:assembleDebug`.
  Unit tests and lint: `./gradlew :android:testDebugUnitTest :android:lintDebug`. UI tests, on a
  running emulator: `./gradlew :android:connectedDebugAndroidTest`.

## License

MIT.