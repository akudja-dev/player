# Koel Player (Android)

[![Release](https://github.com/akudja-dev/player/actions/workflows/release.yml/badge.svg)](https://github.com/akudja-dev/player/actions/workflows/release.yml)

An Android app for [Koel](https://koel.dev), the self-hosted music streaming server. It offers the
full mobile experience that the in-browser player's
[limitations](https://docs.koel.dev/#mobile-support-and-limitation) cannot, without any web view.

This repository is a fork of [koel/player](https://github.com/koel/player) that tracks the
**Android** app only. The `ios/` sources are kept strictly as a design reference and are not built
or distributed here, so treat this as an Android-only project.

## Differences from upstream

Functional changes:

- Lyrics support is removed from both the shared layer and the UI.
- Songs can be deleted from the library straight from the app.
- The server's media folder can be rescanned, and the app asks for a scan when it starts.

Android UI and behaviour:

- A floating dock whose mini player slides out and folds back into it, mirroring iOS.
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
your own keystore, otherwise the build falls back to the debug keystore, so the CI and a fresh
checkout always produce a directly installable APK.

## Versioning

- `versionName` follows [Semantic Versioning](https://semver.org). It lives in
  `android/build.gradle.kts` alongside `versionCode`.
- `versionCode` is a monotonically increasing integer that orders updates.
- Release notes come from [CHANGELOG.md](CHANGELOG.md). Add an entry for a version before tagging.
- A release is cut by pushing a tag named like the version, for example `v3.0.0`.

## Releases

The `release` workflow runs on every `v*` tag: it builds a signed APK and publishes it as a GitHub
Release (marked Latest) using the top section of `CHANGELOG.md` as the notes. In CI the APK is
signed with the debug keystore; a local `key.properties` keystore is used only when present.

## Project layout

- `shared/`: Kotlin Multiplatform code (models, API, state) shared by the apps. Tests:
  `./gradlew :shared:testAndroidHostTest`.
- `android/`: the Jetpack Compose Android app. Build: `./gradlew :android:assembleDebug`.
- `ios/`: the SwiftUI app, kept only as a design reference. Out of scope for this fork.

## License

MIT.