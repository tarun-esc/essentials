# Device check for 0.0.3

Use a trusted Phone (3a) first. Record the Nothing OS build, Android version and results. Leave Play Protect enabled. Stop if it blocks installation. Keep screenshots free of personal data.

## Basic remapping

Turn on the Essentials accessibility service. Leave Wireless ADB disconnected for the first pass. Check that View tutorial opens and Back returns to the page you came from.

| Setup | Check |
|---|---|
| First launch | Confirm the correct handset art, the Essentials logo and the collapsed disclosure. Open and close View more. |
| Home | The gear opens Settings. Confirm the single, double and hold choices in both system themes. |
| Single = Flashlight, Double = None | Tap three times rapidly. Each release should run once. Allow time for Android to switch the torch between presses. Check that diagnostics counted six physical events. |
| Double = Camera | Try two quick taps. Only the built-in camera should open. No chooser should appear, even with Snapchat installed. |
| Hold = Screenshot | Hold for more than 500 ms on the launcher. Look for one system screenshot and no single-tap action. Do not use a protected screen. |
| Sound cycle, DND initially off | Start in Ring. Tap once for Vibrate, again for Mute and a third time for Ring. Repeat three times. Check DND after every tap and verify an incoming call and a notification during mute. Record any remaining vibration. Verify your ringtone and notification volumes return. |
| Sound cycle, DND already active | Verify the shortcut leaves the existing DND mode in place. |
| Haptics | Compare 15% and 95%, then switch off. Check that your vibration choice survives reopening the app. |
| QR scan | Deny Essentials camera permission, open the scanner, try a QR code and cancel a second scan. Scanning should work through Google Play services. |
| Circle to Search | Check a manual long press on the navigation handle first. Test the shortcut in portrait with the bar visible. Record which action actually launched. |
| Google Assistant | Assign each gesture and check that voice assistance starts. Record which provider responds. |

## Optional Wireless ADB tests

Use an owner-profile device you control. Note the initial state of Essential Space and Recorder. Read [recovery steps](../START-HERE.md#essential-space-and-button-controls) before changing anything.

1. On trusted Wi-Fi, try notification pairing with the sheet open. Verify a wrong code fails and the next fresh code works. Check connection port fallback. Try manual pairing in split screen separately.
2. Check the sound cycle again with Wireless ADB connected. Compare the system’s ringer icon, actual alerts and DND. Test with DND on and off. Preserve existing alarm and media volumes.
3. Enable screen-off detection and map single to flashlight, double to camera and hold to an app. Lock and test immediately and after five minutes idle. Check Test your key after unlocking. Each tap should count once as a down and up pair. Confirm the secure camera protects photos and canceling unlock leaves the chosen app closed.
4. Turn off screen-off detection and check normal remapping. Turn off remapping and confirm the native behavior. If supported, disable Essential Space and check for capture, recording and animation on all gestures. Test the remapping switch both ways. Enable Essential Space and confirm each previously active package returns.
5. Test a restart, a Wi-Fi disconnect and a new connection port. The helper should report a lost session and require reconnecting. Restore the Nothing packages, disconnect, forget the paired identity and turn off Wireless debugging when done.

Results from one firmware do not establish support for other models. Omit pairing codes and network addresses from reports.
