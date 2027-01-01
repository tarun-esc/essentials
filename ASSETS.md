# Artwork and third-party components

The launcher uses the supplied Essentials artwork with a monochrome vector for themed icons. Device renders come from the Nothing India product pages. They have been resized and compressed for offline use. The renders remain the property of their respective owners. Check redistribution permission or replace the renders before publishing. They are separate from the source code license.

In order, phone1 through phone8 correspond to Phone (3a), Phone (3a) Pro, Phone (3), CMF Phone 2 Pro, Phone (3a) Lite, Phone (4a), Phone (4a) Pro, and Phone (4b).

- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/0000s_0008_Phone-3a-black.png?v=1753757370
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/0000s_0010_Phone-3a-Pro-black.png?v=1753757371
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/0000s_0012_Phone-3-black.png?v=1753757353
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/0000s_0058_CMF-Phone-2-Pro-black.png?v=1753757371
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/BulbT-Black.png?v=1761642504
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/Phone-4a-Black.png?v=1772251226
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/Phone-4a-Pro-Black.png?v=1772251228
- https://cdn.shopify.com/s/files/1/0586/3270/0077/files/product-thumbnail-black.webp?v=1783318425

The UI uses [Space Grotesk](https://github.com/floriankarsten/space-grotesk) under the SIL Open Font License in SPACE-LICENSE.txt, converted Lucide 0.468.0 icons (LUCIDE-LICENSE.txt) and custom vectors. QR scanning uses [Google code scanner](https://developers.google.com/ml-kit/vision/barcode-scanning/code-scanner) through Google Play services. Model identifiers were originally checked against [MobileModels](https://github.com/KHwang9883/MobileModels/blob/master/brands/nothing.md).

## Wireless ADB components

- [libadb-android 3.1.1](https://github.com/MuntashirAkon/libadb-android/tree/3.1.1) by Muntashir Al-Islam. Apache-2.0 option, with BSD and MIT portions credited to Cameron Gutman, Sam Palmer and Google. The Android mDNS utility credits 南宫雪珊 and Muntashir Al-Islam.
- [spake2-android 2.2.1 source](https://github.com/MuntashirAkon/spake2-java/tree/2.2.1) by Muntashir Al-Islam, LGPL-3.0. Used unmodified via Gradle. To replace it, build the library from source, substitute its Android artifact in Gradle, rebuild Essentials and sign the resulting APK with your own key. Modification and reverse engineering for debugging changes to the LGPL component are permitted.
- [Conscrypt Android 2.5.3](https://github.com/google/conscrypt) for TLS and [Bouncy Castle 1.87](https://www.bouncycastle.org/) for certificate creation and ADB library dependencies.

See the [license texts](docs/licenses). Kotlin and AndroidX are Apache 2.0 components. The repository license covers original code separately from third-party components and artwork.
