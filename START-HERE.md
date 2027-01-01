# Essentials 0.0.3 preview

## Install on your Phone (3a)

1. Before removing a previous build, **restore Essential Space if you disabled it**, note your three mappings and timing, and disconnect the old service. The preview uses a new test certificate. Android cannot update a differently signed package in place. Uninstalling clears all Essentials settings. If you want to keep your current installation, test on a second phone or build the source with your existing signing key.
2. Leave Play Protect enabled. Open a trusted APK. If Google blocks the installation, stop and consult the [review note](docs/PLAY-PROTECT.md). The in-app guide is available only after installation.
3. Confirm the phone and tap **Get started**. The **View tutorial** link opens the offline setup guide. Choose **Accessibility → Essentials** and review Android’s disclosure. Allow access only if you trust the build. If Android shows a restricted setting on Android 13 or later, use **Restricted setting?** to open App info. In the top-right ⋮ menu, select **Allow restricted settings** if available. Authenticate and return to Accessibility. A managed phone may prohibit this.
4. Choose **Continue**. You may also set up mappings without Accessibility and connect later. Select **Single press → Flashlight**. Grant camera access in the Android dialog. Leave **Double press** at **None** and try a few taps. Each release should run immediately. A mapped double press adds a short wait.
5. Try **Test your key**. A short physical press should produce two events. The on-screen pad runs your actions even when remapping is paused. A missing physical event can indicate a disabled service, another key filter or firmware routing.
6. Open the gear for gesture timing, haptic feedback and intensity. Select a shortcut for each gesture. The Home switch temporarily pauses remapping. Choose **Settings → Return key to Nothing OS** to stop the service after restoring any disabled Nothing apps.

## Sound and shortcuts

- Assign **Ring, vibrate, mute** to Single press. From Ring, successive presses should select Vibrate, Mute, Ring. The app checks the actual mode and serializes taps. It skips changes while Do Not Disturb is active and never requests notification policy access.
- Standard mute silences ringtone and notification audio through the volume APIs. Android may still show Ring or vibrate for calls. The app checks the streams and tries to return to Vibrate if the phone rejects mute. Media and alarm volumes are left alone.
- A live Wireless ADB connection enables an additional path. Essentials requests Android’s internal silent mode only when the system reports that silent mode does not activate DND. Unknown policies fall back to audio mute. Test both paths on your firmware.
- Google Assistant requests the Google app’s voice assistant, then Android’s assistant if needed. The provider controls which assistant responds. The app cannot force a retired classic Assistant. A same-signature update recognizes saved Gemini mappings.
- Camera prefers the built-in camera. QR scanning uses Google Play services and may need internet on first use to load Google's scanner. The result opens only when you select a link.
- Android handles screenshots. Protected windows can block them. Circle to Search holds the bottom navigation bar and needs support on your phone. Test a manual hold in portrait first.

## Wireless ADB on the phone

This is optional. Each phone needs its own pairing. Only use a trusted phone and Wi-Fi network. Pairing gives an app broad Android shell privileges. Review this build before granting that access. The app has a fixed list of operations, connects only to the phone itself and has no terminal or remote IP address input.

1. Open **Advanced controls → Open About phone**. Find Build number, often under Software info, and tap it seven times. Enter your screen lock if asked.
2. Return to Essentials and tap **Start pairing**. Accept the notification prompt to enter the code without leaving Settings. On Android 12, this permission normally has no separate dialog.
3. In Developer options, open **Wireless debugging**, enable it for the trusted network and select **Pair device with pairing code**.
4. Leave the pairing sheet open. Pull down the notification shade. Match the port shown by Essentials to the port in the pairing sheet. Tap **Enter code**, type the six digits and send. Return to Essentials. Never share the code. If the two-minute prompt expires, start again.
5. If you declined notifications or discovery fails, put Settings and Essentials in split screen. Select **Pair manually in split screen**. Enter the port from the pairing sheet and the six-digit code. Tap **Pair this phone**.
6. The app tries to connect after pairing. If asked, enter the **connection port** after the colon under **IP address & port** on the main Wireless debugging screen. This is different from the pairing port. Tap **Connect**.
7. Check for **Connected to this phone**. Reconnect when the session ends or the phone restarts. The port can change. Use **Pair again** if Android forgot the key. No computer, Shizuku or shell commands are needed in this flow.

### Essential Space and button controls

- **Key remapping** controls custom shortcuts. Turning it off preserves mappings.
- **Disable Essential Space** asks for confirmation. On the owner profile it disables the installed, enabled Nothing system packages for Essential Space and Essential Recorder. They remain installed. Other packages are left alone. With remapping also off, there should be no Essentials or native Space action on supported firmware.
- **Enable Essential Space** restores packages changed by Essentials. If the apps were disabled outside this installation, the separate **Enable disabled Nothing apps** action asks for confirmation before enabling them. Leave it alone if a package was intentionally disabled by someone else.
- **Restore Essential Space before uninstalling or clearing data.** Android retains disabled package states. Disconnecting, rebooting and pausing remapping do not restore them. If Essentials was removed, check Android Settings → Apps → Disabled apps. Select the apps you disabled and tap Enable. If needed, install the trusted build again and use the recovery action.

### Screen-off detection

Turn on Accessibility, key remapping and **Screen-off detection**. Wait for **Listening for the Essential Key**. Try the flashlight with the display off, then after five minutes. A live ADB session, Wi-Fi and Wireless debugging are required for this helper. No permanent wake lock or battery exemption is requested. Doze, firmware and background restrictions may interrupt it. Test with Essential Space on and off. Personal apps require unlocking. Secure camera support depends on the phone.

**Disconnect** ends the session and stops the helper. To revoke pairing in Android, open Wireless debugging → Paired devices → Essentials → Forget. Turn Wireless debugging off when finished. If you plan to uninstall, restore the Nothing apps first.

## Update your repository and sign releases

Extract the source ZIP to a temporary folder. Open the extracted folder directly in Android Studio, or merge its contents into your local repository on a new branch. Keep your existing .git, LICENSE, local.properties and private keystore. Files retired from 0.0.2 include the two helper interfaces under app/src/main/aidl, the unused geist.ttf, GEIST-LICENSE.txt, SHIZUKU-LICENSE.txt and the two ScreenOff scripts in tools. Review your local changes before retiring those files. No signing key is bundled.

Use JDK 17, Android SDK 35 and Build Tools 35.0.0. The first sync needs Google Maven, Maven Central and JitPack. On Windows, from the project root run

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat -PuiTests testDebugUnitTest
```

The second command runs the expanded suite and saves simulated screens under app/build/screenshots. The local TLS server in the test suite supplies synthetic responses. It never contacts your phone. Follow the [physical tests](docs/PHONE-TESTS.md) before publishing.

For public releases use Android Studio → Build → Generate Signed Bundle / APK → APK. Use your permanent release keystore, keep a private backup outside the repository and increase versionCode for each update. A change of signing key normally requires reinstalling. This preview key is temporary.

## Privacy

The Accessibility service filters hardware key events and can dispatch the optional navigation gesture. It cannot read screen content. No pairing code or key history is written by Essentials. The private ADB identity is encrypted with an Android Keystore key. Wireless ADB uses a local connection and service discovery. The QR scanner and apps opened through shortcuts have their own data practices. The package and Wi-Fi controls are optional.
