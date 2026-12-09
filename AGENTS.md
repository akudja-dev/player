# koel/player agent rules

## Android Only
- Every change belongs to the Android app (`android/`), and to the shared module (`shared/`) when the behavior is common code. Never edit the iOS app (`ios/`): no Swift sources, no iOS tests, no Xcode project or plist files.
- iOS stays the reference for design, not for edits. Match its layout, order, wording and interaction when building Android UI, and read its code as a spec, but leave it untouched.
- Keep `shared/` changes source-compatible with iOS where that is free (add fields and APIs rather than removing them), so its build does not break for no reason. Never edit `ios/` to chase a break, and never weaken the Android change just to keep iOS compiling; note the breakage in the summary instead.
- When `shared/` behavior needs a UI on the phone, build the Android screen only. The iOS counterpart is out of scope for this fork.

## Share and Reuse UI Components
- Before writing any UI, look for an existing shared component (iOS: `ios/KoelPlayer/UI/Components`, `UI/Screens/*/Support`; Android: `android/.../ui/components`) and use it. Never copy a block from another screen.
- When the same UI appears on two or more screens (a button row, a row layout, a header, an empty/loading/failed state, a sheet, a menu, a toolbar item, a load-more or sort setup), extract it into one shared component and make every screen use it. Do this in the same change, not later.
- Spacing, sizes, fonts and wording for the same purpose come from one shared constant or component, never from per-screen numbers or strings. Two screens showing the same thing must look and behave the same.
- When you touch a screen and find a hand-rolled copy of a shared component, replace it.
- iOS and Android mirror each other in look and behavior, so follow the iOS component when building its Android counterpart. Write the Android side only, as Android Only says.
