<p align="center">
  <img src="app/src/main/res/drawable-nodpi/artwork.png" width="116" alt="Essentials app icon">
</p>

<h1 align="center">Essentials</h1>

<p align="center">
  <strong>Your key. Your shortcuts.</strong><br>
  A customizable Essential Key remapper for Nothing and CMF phones.
</p>

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases"><img src="https://img.shields.io/badge/Version-v0.0.3-e53935?style=flat-square" alt="Version v0.0.3"></a>
  <img src="https://img.shields.io/badge/Status-Prototype-444444?style=flat-square" alt="Prototype">
  <img src="https://img.shields.io/badge/Android-12%2B-444444?style=flat-square" alt="Android 12 and later">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-444444?style=flat-square" alt="Kotlin and Jetpack Compose">
  <a href="https://github.com/tarun-esc/essentials/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-MIT-444444?style=flat-square" alt="MIT license"></a>
</p>

> [!WARNING]
> **UPI payments were blocked on the Nothing Phone (3a) during v0.0.3 testing.** Every UPI app tested on that phone refused transactions while the Essentials Accessibility service was enabled. The exact trigger has not been isolated. Other devices and payment apps may behave differently.
>
> **If you depend on UPI for everyday payments, skip this pre-release on your primary phone.** Pausing key remapping leaves the Accessibility service enabled.

[Known limitations and how to turn Essentials off](#other-known-limitations)

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases"><img src="https://img.shields.io/badge/Download%20APK-Releases-e53935?style=for-the-badge&logo=android&logoColor=white" alt="Download Essentials APK"></a>
</p>

<p align="center">
  <a href="https://github.com/tarun-esc/essentials/releases">All releases</a> ·
  <a href="#installation">Installation</a> ·
  <a href="#compatibility">Compatibility</a> ·
  <a href="https://github.com/tarun-esc/essentials/issues">Feedback</a>
</p>

---

Essentials gives your physical Essential Key a new purpose. Assign different actions to a single press, double press or hold, and change them whenever you like.

Built with Kotlin and Jetpack Compose, Essentials follows a minimal, Nothing-inspired aesthetic and adapts to your phone's light or dark theme. Assignments stay on your phone. Optional Wireless ADB uses network access to discover debugging ports and connect to this phone. Google Play services and the apps you launch operate under their own permissions.

> [!NOTE]
> **v0.0.3 is a pre-release.** Testing on a Phone (3a) does not establish compatibility with other phones or firmware versions.

## Screenshots

<p align="center">
  <img src="docs/screenshots/dark/welcome.png" width="24%" alt="Device detection in dark mode">
  <img src="docs/screenshots/dark/home.png" width="24%" alt="Essential Key home screen in dark mode">
  <img src="docs/screenshots/dark/choose.png" width="24%" alt="Action picker in dark mode">
  <img src="docs/screenshots/dark/advanced.png" width="24%" alt="Wireless ADB controls in dark mode">
</p>

<details>
<summary>Light theme</summary>
<p align="center">
  <img src="docs/screenshots/light/welcome.png" width="24%" alt="Device detection in light mode">
  <img src="docs/screenshots/light/home.png" width="24%" alt="Essential Key home screen in light mode">
  <img src="docs/screenshots/light/choose.png" width="24%" alt="Action picker in light mode">
  <img src="docs/screenshots/light/tutorial.png" width="24%" alt="Setup guide in light mode">
</p>
</details>

<sub>Screenshots from the simulated Phone (3a) profile. Permission and service status will vary on real devices.</sub>

## Shortcuts

Choose **Single press**, **Double press** or **Press and hold** on Home. Pick **None** for double press to run each short press immediately on release. Pause remapping at any time without losing your choices.

| Action | Behavior |
| --- | --- |
| Ring, vibrate, mute | Single press only. Cycles in that order and leaves active Do Not Disturb alone. Read the [mute limitations](START-HERE.md#sound-and-shortcuts). |
| Flashlight | Toggle the rear torch. Android requests camera permission the first time you assign it. |
| Camera | Prefer the built-in Nothing camera, including a secure camera when locked if available. |
| QR code scanner | Scan with Google Play services. Choose whether to copy or open the result. |
| Open an app | Pick a launcher app from a searchable list. |
| Screenshot | Ask Android to capture the screen. Protected screens can block this. |
| Circle to Search | Simulate a hold on the bottom navigation bar, where supported. |
| Google Assistant | Request voice assistance. Google may use Gemini depending on your phone. |
| Power menu | Open Android’s power dialog. |
| Essential Space | Open the installed Nothing app while enabled. |

**Test your key** checks hardware events and lets you simulate gestures. The gear opens timing, haptics, permissions and reset options. **View tutorial** opens the offline guide from onboarding, Home, Settings or Advanced controls.

## Compatibility

The app requires **Android 12 (API 31) or later**. Recognizing a phone model does not guarantee that its firmware forwards physical Essential Key events.

| Device | Model ID | Physical remapping |
|:---|:---|:---|
| Nothing Phone (3a) | A059 | Prototype 0.0.1 tested |
| Nothing Phone (3a) Pro | A059P | Awaiting testing |
| Nothing Phone (3a) Lite | A001T | Awaiting testing |
| Nothing Phone (3) | A024 | Awaiting testing |
| Nothing Phone (4a) | A069 | Awaiting testing |
| Nothing Phone (4a) Pro | A069P | Awaiting testing |
| Nothing Phone (4b) | A009P | Awaiting testing |
| CMF Phone 2 Pro | A001 | Awaiting testing |

Have one of these phones? [Report your results](https://github.com/tarun-esc/essentials/issues/new). Include your model, Nothing OS version and the gestures you tested.

## Installation

**Read the [UPI warning and limitations](#other-known-limitations) before installing.** Avoid this build on a phone you rely on for UPI payments.

1. Read the [setup guide](START-HERE.md) before replacing an older build. Enable Essential Space first if you disabled it previously. Reinstalling with a different signing certificate clears your settings.
2. Install a trusted signed build. Keep Play Protect on. If installation is blocked, see [Play Protect and review](docs/PLAY-PROTECT.md).
3. Check your phone model and tap **Get started**. Turn on **Accessibility → Essentials** after reviewing the disclosure. If Android restricts it, the setup page has a direct App info shortcut.
4. Choose a gesture and action. Test the physical button while unlocked.

### Optional Wireless ADB

Open **Home → Advanced controls** for on-device pairing with Android Wireless debugging. No computer, command line, root or companion app is needed for this flow. Pair each phone separately. Pairing grants Android shell privileges. Use a trusted network. Reconnect when the debugging session ends.

- **Key remapping** switches your custom actions on or off.
- **Screen-off detection** listens for the Essential Key through a live debugging session. Sleep and firmware restrictions can interrupt this experimental feature.
- **Disable Essential Space** asks for confirmation, then disables Nothing’s Essential Space and Essential Recorder on the owner profile. **Enable Essential Space** restores apps changed by Essentials. Restore them before uninstalling, clearing app data or switching signing keys.

### Permissions and privacy

| Access | Purpose |
| --- | --- |
| Accessibility service | Recognize hardware keys, request system actions and dispatch the optional navigation gesture. Screen-content retrieval is disabled. |
| Camera | Flashlight only. Google’s QR scanner manages its own access. |
| Notifications | Optional pairing-code reply while the Android pairing sheet remains open. Manual split-screen pairing is available. |
| Network | Wireless debugging service discovery and a client connection restricted to 127.0.0.1. The app offers no remote host field or arbitrary shell. |
| Audio, vibration and short wake locks | Switch sound modes, give feedback and finish processing a detected screen-off press. |

The app stores shortcuts and an encrypted ADB identity locally. No pairing code or hardware event history is saved. The app has no SMS, phone-state, storage, notification listener or DND policy access. Third-party components and apps you launch have their own data practices.

## Other known limitations

- **Installation** — Google Play Protect blocked installation of an earlier build on the test phone. This preview may also be blocked. Keep Play Protect enabled and stop if it blocks installation.
- **Permissions** — Physical key remapping requires Android Accessibility. Android may require manual approval of restricted settings. The service can filter key events and perform gestures. Screen-content retrieval is disabled.
- **Wireless ADB** — Optional advanced features require separate pairing on each phone and grant powerful Android shell access. Use trusted Wi-Fi. You may need to reconnect after a restart or network change.
- **Essential Space** — Disabling Essential Space also disables Essential Recorder on supported devices. This can stop Nothing’s native capture and recording features. The change persists after reboot and uninstall.
- **Screen-off shortcuts** — Detection is experimental. Sleep and battery restrictions can interrupt it, and maintaining a connection may increase battery use.
- **Sound and shortcuts** — Audio mute may still allow vibration. Google may route voice assistance to Gemini. Circle to Search depends on firmware and navigation settings.
- **Updates** — The preview uses a test signing certificate. A differently signed update may require uninstalling Essentials, which clears saved shortcuts and preferences.

## If payments are blocked or you want to uninstall

1. If you disabled Essential Space, restore it first using **Advanced controls → Enable Essential Space**. Reconnect Wireless ADB if needed.
2. Turn off **Screen-off detection** and tap **Disconnect** if connected. In Android’s Wireless debugging settings, forget the Essentials pairing and switch off Wireless debugging if you enabled it for Essentials.
3. In **Android Settings → Accessibility → Essentials**, turn the service off. This stops physical remapping. You can leave the app installed to keep your shortcuts.
4. Reopen your payment app. If the warning remains, follow the payment provider’s guidance. No workaround has been verified.

When reporting a compatibility issue, include your phone model, Android and Nothing OS versions, payment app name and the exact warning. Leave out UPI IDs, PINs, OTPs, pairing codes and transaction details.

## Build from source

Open this folder in Android Studio using JDK 17, SDK Platform 35 and Build Tools 35.0.0. Gradle uses Google Maven, Maven Central and JitPack for the pinned ADB dependencies.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat -PuiTests testDebugUnitTest
```

On macOS or Linux use `./gradlew`. The second command runs additional Android 15 simulations including UI captures and a local test server for the ADB transport. The [device checklist](docs/PHONE-TESTS.md) covers the remaining hardware checks. [GitHub Actions](.github/workflows/android.yml) builds the debug APK. Use a permanent private signing key for public releases.

## Feedback and credits

[File an issue](https://github.com/tarun-esc/essentials/issues/new) with your model, Android and Nothing OS versions, and steps to reproduce. Omit pairing codes, network addresses and private content.

See [artwork and component credits](ASSETS.md) and the repository’s [license](https://github.com/tarun-esc/essentials/blob/main/LICENSE). Third-party artwork and libraries have their own terms. Essentials is independent of Nothing Technology Limited.
