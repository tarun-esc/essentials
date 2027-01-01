# 0.0.3 · 1 January 2027

Preview for device testing.

- Restored Space Grotesk headings and the original system body typography.
- Replaced Gemini app launch with Google Assistant voice invocation. Existing GEMINI assignments resolve to the new action on compatible updates.
- Serialized the Ring → Vibrate → Mute cycle, added state verification and kept active Do Not Disturb untouched.
- Replaced the Shizuku helper with built-in, same-phone Wireless ADB pairing. Added optional notification reply and manual pairing, an independent remapping switch, a live screen-off listener and reversible Essential Space controls.
- Added View tutorial, App info and contextual Android permission dialogs.
- Audited the merged permissions and removed legacy phone and storage permissions introduced by dependency metadata. Play Protect can still block an APK that declares Accessibility.
- Added Android UI, migration, sound, local ADB and package-selection tests. Wireless pairing and Nothing OS integration require physical testing.

# 0.0.2 · 30 December 2026

Phone (3a) testing confirmed Screenshot and Circle to Search. The sound cycle skipped mute on the test device.

- Geist headings, launcher artwork on welcome, a compact home header and expandable setup disclosure.
- Immediate single taps when double press is unassigned.
- Haptic strength slider with preview and a duration fallback.
- Built-in camera selection and QR scanning through Google Play services.
- Screenshot, experimental Circle to Search and Google Gemini on all three gestures.
- Ringtone and notification audio mute without requesting Do Not Disturb access.
- Optional Shizuku controls for screen-off input and reversible Essential Space package changes. The USB broadcast helper is retired.
- Automated regression tests for gesture timing, device profiles, navigation and shortcut behavior.

# 0.0.1 · 29 December 2026

First hardware test build for the Essential Key. Includes eight device profiles, system theme support, an adaptive icon, permission setup, an offline QR scanner, three configurable gestures, a physical event counter and an on-screen tester. Physical compatibility needs testing on each firmware. The optional ADB helper is experimental.
