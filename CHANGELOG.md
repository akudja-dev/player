# Changelog

All notable changes to this Android fork are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org). Every release is tagged `vX.Y.Z`, and the top section
of this file becomes the GitHub Release notes, so add an entry for a version before tagging it.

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