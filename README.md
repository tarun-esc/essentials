<p align="center">
  <img src="app/src/main/res/drawable-nodpi/artwork.png" width="116" alt="Essentials app icon">
</p>

<h1 align="center">Essentials</h1>

<p align="center">
  <strong>Your key. Your shortcuts.</strong><br>
  A customizable Essential Key remapper for Nothing and CMF phones.
</p>

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases/tag/v0.0.1"><img src="https://img.shields.io/badge/Version-v0.0.1-e53935?style=flat-square" alt="Version v0.0.1"></a>
  <img src="https://img.shields.io/badge/Status-Prototype-444444?style=flat-square" alt="Prototype">
  <img src="https://img.shields.io/badge/Android-12%2B-444444?style=flat-square" alt="Android 12 and later">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-444444?style=flat-square" alt="Kotlin and Jetpack Compose">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-444444?style=flat-square" alt="MIT license"></a>
</p>

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases/download/v0.0.1/Essentials-0.0.1-debug.apk"><img src="https://img.shields.io/badge/Download%20APK-v0.0.1-e53935?style=for-the-badge&logo=android&logoColor=white" alt="Download Essentials APK"></a>
</p>

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases">All releases</a> ·
  <a href="#installation">Installation</a> ·
  <a href="#compatibility">Compatibility</a> ·
  <a href="https://github.com/tarun-esc/essentials/issues">Feedback</a>
</p>

---

Essentials gives your physical Essential Key a new purpose. Assign different actions to a single press, double press or hold, and change them whenever you like.

Built with Kotlin and Jetpack Compose, Essentials follows a minimal, Nothing-inspired aesthetic and adapts to your phone's light or dark theme. It works locally, with no ads, analytics or internet permission.

> [!NOTE]
> **v0.0.1 is an experimental pre-release.** The remapper has been tested on the author's Nothing Phone (3a). Other device profiles are included, but physical key compatibility varies by model and Nothing OS version.

## Screenshots

<p align="center">
  <img src="docs/screenshots/dark/welcome.png" width="24%" alt="Device detection in dark mode">
  <img src="docs/screenshots/dark/home.png" width="24%" alt="Essential Key home screen in dark mode">
  <img src="docs/screenshots/dark/choose.png" width="24%" alt="Action picker in dark mode">
  <img src="docs/screenshots/dark/settings.png" width="24%" alt="Settings in dark mode">
</p>

<details>
<summary>Light theme</summary>
<p align="center">
  <img src="docs/screenshots/light/welcome.png" width="24%" alt="Device detection in light mode">
  <img src="docs/screenshots/light/home.png" width="24%" alt="Essential Key home screen in light mode">
  <img src="docs/screenshots/light/choose.png" width="24%" alt="Action picker in light mode">
  <img src="docs/screenshots/light/settings.png" width="24%" alt="Settings in light mode">
</p>
</details>

<sub>Screenshots from the simulated Phone (3a) profile. Permission and service status will vary on real devices.</sub>

## Features

- **Three gestures:** single press, double press and press & hold.
- **Custom shortcuts:** choose actions independently for each gesture.
- **Haptic feedback:** enabled by default, with an option to turn it off.
- **Adjustable timing:** customize the double-press window and hold duration.
- **Automatic device detection:** identifies recognized Nothing and CMF models on first launch.
- **Adaptive icon and system theme:** follows your Android launcher and light/dark preference.
- **Key diagnostics:** test the physical button and assigned shortcuts from inside the app.
- **Restore Essential Space:** pause remapping and return control of the key to Nothing OS.
- **Offline-first:** no account, no tracking and no root required for standard operation.

### Available actions

| Action | Single press | Double press | Press & hold |
|:---|:---:|:---:|:---:|
| None | ✓ | ✓ | ✓ |
| Cycle mute / vibrate / ring | ✓ | — | — |
| Flashlight | ✓ | ✓ | ✓ |
| Camera | ✓ | ✓ | ✓ |
| QR code scanner | ✓ | ✓ | ✓ |
| Open an installed app | ✓ | ✓ | ✓ |
| Power menu | ✓ | ✓ | ✓ |
| Open Essential Space* | ✓ | ✓ | ✓ |

*Where Essential Space is installed and exposes a launchable activity. The shortcut opens the app rather than reproducing Nothing's native capture gestures.*

## Compatibility

The app requires **Android 12 (API 31) or later**. Recognizing a phone model does not guarantee that its firmware forwards physical Essential Key events.

| Device | Model ID | Physical remapping |
|:---|:---|:---|
| Nothing Phone (3a) | A059 | Tested on author's device |
| Nothing Phone (3a) Pro | A059P | Awaiting testing |
| Nothing Phone (3a) Lite | A001T | Awaiting testing |
| Nothing Phone (3) | A024 | Awaiting testing |
| Nothing Phone (4a) | A069 | Awaiting testing |
| Nothing Phone (4a) Pro | A069P | Awaiting testing |
| Nothing Phone (4b) | A009P | Awaiting testing |
| CMF Phone 2 Pro | A001 | Awaiting testing |

Have one of these phones? [Report your results](https://github.com/tarun-esc/essentials/issues/new). Include your model, Nothing OS version and the gestures you tested.

## Installation

1. Download the APK from [Releases](https://github.com/tarun-esc/essentials/releases).
2. Open the downloaded APK and allow installation from the source if Android prompts you.
3. Launch Essentials and confirm the detected device.
4. Tap **Get started**, then follow the guidance to enable the Essentials accessibility service.
5. Open **Test your key** to check whether Android delivers your physical key events.
6. Choose an action for each gesture and enable remapping. Grant additional permissions when the selected action needs them.

### Permissions

| Permission / access | Purpose |
|:---|:---|
| Accessibility service | Detect physical key events and open the system power menu. |
| Camera | Toggle the flashlight and scan QR codes. |
| Do Not Disturb access | Change between mute, vibrate and ring modes. |
| Vibration | Provide optional haptic feedback. |

Accessibility access is requested explicitly. Essentials ignores unrelated key events, does not request screen content access, and does not send data off your phone. Assignments are stored on-device.

If Android blocks the accessibility service for a sideloaded app, review the Android warning and enable restricted settings for Essentials only if you trust the APK. See [setup and troubleshooting](START-HERE.md) for more information.

## Known limitations

- Key event delivery depends on Nothing OS and may vary with firmware updates.
- Screen-off remapping is experimental. A temporary ADB helper is included for devices that do not deliver events through Accessibility. It requires an authorized, active ADB session and is not standalone.
- While locked or asleep, only the flashlight and sound-mode actions are allowed by Essentials; actual execution depends on the system.
- If Nothing OS handles the key independently, the original action and an assigned shortcut may both run. You can pause remapping or restore Essential Space without disabling system packages.
- v0.0.1 is debug-signed. A future build signed with a different key will require uninstalling the current version, which clears saved assignments.

To learn about the ADB helper and troubleshooting, see [START-HERE.md](START-HERE.md).

## Build from source

**Tools:** Android Studio, JDK 17, Android SDK Platform 35 and Build Tools 35.0.0.

```bash
git clone https://github.com/tarun-esc/essentials.git
cd essentials
```

Open the project in Android Studio, or build and run the unit tests using Gradle.

**Windows**

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

**Linux / macOS**

```bash
bash ./gradlew testDebugUnitTest assembleDebug
```

The debug APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The [build workflow](.github/workflows/android.yml) also runs the tests and produces a debug APK artifact on GitHub Actions. Release signing is separate; never publish your private keystore or passwords.

## Roadmap

- [x] v0.0.1 — Functional prototype and initial Phone (3a) testing
- [ ] Improve key detection and reliability across devices
- [ ] Refine UI, icon presentation and animations
- [ ] Improve setup instructions and diagnostics
- [ ] Explore reliable standalone screen-off remapping
- [ ] Expand the shortcut library and compatibility testing
- [ ] Establish permanent release signing and stable releases

See the [changelog](CHANGELOG.md) for version history.

## Contributing

Bug reports, feature suggestions and compatibility testing are welcome.

- [Report a bug or request a feature](https://github.com/tarun-esc/essentials/issues)
- [Browse the source and submit a pull request](https://github.com/tarun-esc/essentials/pulls)

When reporting a key detection issue, include the phone model, Android and Nothing OS versions, assigned action, screen state and the event count from **Test your key**. Please omit serial numbers, personal information and unrelated logs.

## Credits & license

Developed by [Tarun Kumar (@tarun-esc)](https://github.com/tarun-esc).

The original source code is licensed under the [MIT License](LICENSE). Fonts, icons, libraries and device artwork retain their respective licenses or ownership. See [ASSETS.md](ASSETS.md) for sources and third-party notices. Manufacturer artwork is not covered by the source-code license.

Essentials is an independent community project and is not affiliated with, endorsed by or officially supported by Nothing Technology Limited or CMF.
