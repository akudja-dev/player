# koel/player agent rules

## Android Only
- This project targets Android only. Every change belongs to the Android app (`android/`), or to the shared module (`shared/`) when it concerns models, the API or state rather than UI.

## Share and Reuse UI Components
- Before writing any UI, look for an existing shared component in `android/.../ui/components` and use it. Never copy a block from another screen.
- When the same UI appears on two or more screens (a button row, a row layout, a header, an empty/loading/failed state, a sheet, a menu, a toolbar item, a load-more or sort setup), extract it into one shared component and make every screen use it. Do this in the same change, not later.
- Spacing, sizes, fonts and wording for the same purpose come from one shared constant or component, never from per-screen numbers or strings. Two screens showing the same thing must look and behave the same.
- When you touch a screen and find a hand-rolled copy of a shared component, replace it.
