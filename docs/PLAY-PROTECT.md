# Play Protect review for the 0.0.3 preview

The tester reported “App blocked to protect your device” on v0.0.2. Google documents this title for enhanced fraud protection. APKs downloaded using a browser, file manager or messaging app may be blocked in supported markets when they declare an accessibility service. Google lists India among those markets. That matches this app’s service and the reported warning. Only Google can confirm the verdict for a particular APK.

Keep Play Protect enabled. Do not proceed past an install block. Android’s separate restricted-settings step is available only after installation. A new signature, release build or a different permission dialog cannot guarantee acceptance.

## What was checked

- The APK uses package com.tarunesc.essentials, version 0.0.3, version code 3, minimum Android 12 and target Android 15.
- Release variant with debugging and Android backup disabled. The preview has a temporary test certificate. Use a stable developer-controlled key before public release.
- The Accessibility service is protected by BIND_ACCESSIBILITY_SERVICE. Hardware filtering handles the Essential Key. Circle to Search requires gesture dispatch. The service cannot retrieve screen content. The app identifies itself as a general utility.
- No SMS, notification listener, phone state, shared storage or notification policy permissions. The 0.0.3 build removes phone and storage permissions that Gradle otherwise inferred from a library’s old SDK metadata.
- Camera is for the torch. Optional POST_NOTIFICATIONS displays the pairing reply prompt. Network permissions support local Wireless ADB and discovery. Android audio settings, vibration and a short wake lock support shortcuts.
- The same-phone ADB feature is powerful. Pairing is user initiated. It can monitor the Essential Key, change supported ringer modes and disable or re-enable the two Nothing system packages after confirmation. It does not change Play Protect, accessibility grants or restricted settings.

## Review steps for the publisher

1. Capture the exact warning and full text on the affected version. Hide personal information and all pairing details. Record Android, Nothing OS, country and the download source.
2. Review [Google's developer guidance](https://developers.google.com/android/play-protect/warning-dev-guidance) and [India announcement](https://blog.google/intl/en-in/products/launching-enhanced-fraud-protection-pilot-in-india/). Check all dependencies and confirm each sensitive capability has an appropriate disclosure and user consent.
3. If you believe the block is incorrect, use [App verification → File an appeal](https://support.google.com/googleplay/android-developer/answer/2992033). Use the exact affected APK and signing details. The test certificate and hash below apply only to the supplied preview, never to a newly signed release or v0.0.2.
4. Explain the hardware-key use case, consent steps and protections. Include the source and reproduction steps if requested. No APK was submitted to Google as part of this build.

## Preview identifiers

- APK SHA-256  64f645367a5c64468ed5e25c887354875a687107c0a689f6db0be779b020887c
- Certificate SHA-256  de96938af667cac5a5de2822e50c75ce3214a1dffb7520b1e067e3da67cc500f
