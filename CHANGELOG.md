# Changelog

All notable changes to this Android fork are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org). Every release is tagged `vX.Y.Z`, and the top section
of this file becomes the GitHub Release notes, so add an entry for a version before tagging it.

## v3.1.1 - 2027-01-02

### Changed

- Releases are signed with one permanent key, so later versions install over this one. Moving here
  from v3.1.0 or older takes a reinstall, which removes the login and the downloaded songs.

## v3.1.0 - 2027-01-02

### Fixed

- The home screen widgets draw their content in release builds again, instead of staying an empty
  purple card.
- Deleting a song from the library also takes it out of the queue, instead of leaving an entry that
  can't play.
- The scan at startup no longer overwrites a media folder that was changed on the server.
- On Android 15 and up, Play on the widget and the Quick Settings tile works while the app is closed.
- The Quick Settings tile no longer crashes on Android 8 and 9.
- Android Auto gets long folders a page at a time, as it asks for them.
- Failures of scans the app starts by itself are no longer announced.

### Added

- Downloads go on while the app is in the background, and show their progress in a notification when
  the app is allowed to post them.
- The app returns to the login screen with an explanation when the server stops accepting the login.
- A warning for server addresses without encryption, and a message when a QR code can't be used.
- Screen readers can seek with the player's progress bar.
- The mini player and the Now Playing widget show how far the song is, in a line along their bottom
  edge.

### Changed

- The home screen widgets sit on a dark card with a thin light edge instead of the blurred cover.
- Large responses and downloads are read and written off the main thread.
- Login tokens and downloads are left out of cloud backups.
- All texts live in `strings.xml`, ready to be translated.

## v3.0.0 - 2026-12-28

First user-facing build of the Android fork.

### Changed vs upstream Koel Player

- Removed lyrics support from both the shared layer and the UI.
- Songs can now be deleted straight from the library.
- The server's media folder can be rescanned, and the app asks for a scan when it starts.

### Added

- A floating dock whose mini player slides out and folds back into it, mirroring iOS.
- Track rows show their length and a favorite heart, sort by length, and scroll more smoothly.
- The home-screen widget got a working skip button (from 3 cells and up), keeps its cover art, and
  drives playback through an invisible activity so it stays out of the recent-tasks list.
- The home header mesh fades out cleanly instead of being painted over.
- The player's action buttons are evened out and the caption row under them is dropped.
- A single `KoelMotion` source of truth now holds every spring, easing and fixed timing.