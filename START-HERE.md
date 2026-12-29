# Essentials 0.0.1

A local Essential Key remapper for Nothing and CMF phones, built with Kotlin and Jetpack Compose. Requires Android 12 or later. This is a prototype. Device recognition and physical key delivery are separate checks.

## First run on the Phone (3a)

1. Install the signed test APK. If your phone is attached to your personal Windows laptop and already authorized for USB debugging, you can run the following command from your download folder.

   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r ".\Essentials-0.0.1-debug.apk"
   ```

2. Check that the welcome screen displays Nothing Phone (3a). Tap **Get started**. Read the permission disclosure, select Accessibility, and enable Essentials if you trust the app. Android may restrict accessibility services installed from downloaded APKs. You can use the on-screen test without enabling the service.
3. Leave the gestures on **None**. Open **Test your key**. An unlocked single press should add two events, DOWN and UP. A double press should add four. Hold for at least half a second to test a long press. Nothing OS may still open Essential Space. Return to Essentials to see the event count.
4. Choose **Single press → Flashlight** and grant camera permission. Test with the on-screen key, then try the physical key. A single press waits up to 300 ms for a second press. Hold fires at 500 ms by default. Adjust both in Settings. A second press held beyond the threshold counts as a hold.
5. If the on-screen shortcut works but the counter stays at zero, check whether another accessibility service is already filtering keys. Record the device model, OS build, Android version, counter, last event, and whether Essential Space opened. Avoid sharing device serials or private logs.

## What happens to Essential Space

With no assignments, physical events pass through. With any assignment active, the service tries to consume the complete key sequence. None then means no action for that gesture. Assign Essential Space to open its launcher when available. This shortcut cannot reproduce the system screenshot or voice-note capture.

Pause remapping on the home screen to pass events through. **Settings → Restore Essential Space** pauses interception, turns off helper use and disables this accessibility service. It retains your shortcuts. No system package is disabled or re-enabled. If Nothing intercepts the key independently, both actions may run. Pause remapping if this happens.

## Optional ADB test

The app listens for built-in scan code 250 through Android Accessibility. Delivery varies across models and firmware, especially during sleep. The helper is a temporary diagnostic option for an authorized ADB session. It forwards matching presses and cannot suppress an independent system action.

1. Connect only the intended phone. Start the accessibility service, turn remapping on, assign Flashlight and grant camera permission.
2. Turn on **Settings → Screen-off helper** in Essentials. Unless you also enable **Use helper when awake**, the app ignores helper messages while the display is interactive.
3. In PowerShell from the project folder run `& .\tools\ScreenOff.ps1`. Keep that terminal and the USB connection open. Alternatively on Linux or macOS run `adb shell sh < tools/screen-off.sh`.
4. Switch the screen off and test the flashlight. Check diagnostics after unlocking. If Android never delivers events while awake, enable the awake helper option too. ADB dispatch latency may affect double and hold timing.
5. Press Ctrl+C, disable the helper toggle and disconnect. It does not register a startup service or change system packages. With the helper option enabled, the app relies on that session for the selected screen state.

While locked or asleep, app launches, QR, camera, Essential Space and power menu are deliberately blocked. Flashlight and the sound cycle can run if the OS delivers events and permits the operation. Sleep, Do Not Disturb rules and camera availability can affect results.

## Development

Extract this archive into the existing Essentials repository so `settings.gradle.kts` sits beside the existing README and LICENSE. The archive omits those files, .git, signing credentials and local SDK paths. Open the folder in Android Studio. Use JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Install missing packages when prompted. The first sync requires an internet connection.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

The local test build is written to `app/build/outputs/apk/debug/app-debug.apk`. The GitHub Actions workflow builds a debug artifact. It never publishes a release. Review the workflow and the artwork credits before pushing.

Application ID is `com.tarunesc.essentials`. This test APK has a temporary debug signature. A local build or CI build signed with another key requires uninstalling the existing build, which clears settings. For public releases use Android Studio's Generate Signed Bundle or APK wizard, select APK, create a private keystore outside Git, back it up securely, and use the same key and a higher versionCode on subsequent releases. Keep the keystore and passwords private.

## Privacy and limitations

The app has no Internet permission, analytics, or remote configuration. Assignments and preferences are held in local SharedPreferences. Android's filtering API can deliver hardware key events. The service ignores unrelated events, requests no window content and keeps only the current diagnostic status in memory. The app picker queries launchable apps. QR decoding uses ZXing locally, shows the result and copies it only on request. The scanner uses the compatibility camera API for portrait phones. The temporary helper reads gpio-keys, filters to code 00fa on-device and sends only press edges via an explicit receiver protected by android.permission.DUMP. It cannot provide standalone screen-off support after disconnecting.

Phone model lookup uses A059, A059P, A001T, A024, A069, A069P, A009P and A001 plus model-name aliases. An unrecognized model can preview and test shortcuts on screen. The service ignores hardware events on unrecognized models. Each recognized model still needs physical testing.

## Screenshots and tests

See docs/screenshots for light and dark renders from the simulated Phone (3a) profile. The simulated system has no Essential Space installed. The screenshots show an unconnected service and haptics after switching them off in a test. Haptics default to on.

The standard test command runs 10 local logic tests. For an optional simulated Android flow, run `.\gradlew.bat -PuiTests testDebugUnitTest` with a network connection for Robolectric. The included UI test runs in night mode. Change the qualifier from night to notnight for the light theme. Test screenshots go to app/build/screenshots. Simulated tests cannot determine whether Nothing OS forwards the physical button.
