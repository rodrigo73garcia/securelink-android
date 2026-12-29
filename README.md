# SecureLink for Android

**English** · [Português (Brasil)](README.pt-BR.md)

**Unsure about a message?** Share text to SecureLink or copy it and tap **Paste and check**. Checks start on the device without opening a site. No browser change, signup or payment required.

[Signed Android 7+ downloads](https://github.com/rodrigo73garcia/securelink-android/releases) · [Play Protect guide](docs/security/play-protect.md)

0.6 is experimental. Choose the APK in **Assets**. Keep Play Protect on. Do not bypass installation blocks or restricted settings. Use manual checks if Android does not allow notification access.

## Optional message warnings

Tap **Get automatic alerts** and review the disclosure. Android may separately require permission to display alerts and access notifications. If allowed, select SecureLink in system settings and return to the app. To stop, disable checks in SecureLink and revoke access in Android.

System access is broad and may include sensitive data. The feature selects previews from WhatsApp, WhatsApp Business, Telegram and Signal for local checks. It does not archive conversations or upload messages. It cannot see entire chats, hidden messages or all attachments. Alerts may be delayed, missed or incorrect, and cannot stop a tap. Android may retain generic warnings in notification history.

## Messages without links

Local rules flag patterns such as a new number requesting money, supposed support asking for screen sharing, or transfers to a “safe account”. These are signals, not proof of fraud. Tap **Already paid or sent a code?** on the home screen for offline recovery guidance.

## Understanding results

- When warned, do not open, pay or share codes. Verify through an independently known number. Contact your bank immediately after an unintended payment.
- Hidden characters can be legitimate formatting. Local checks also look for domain lookalikes and scam signals. No warning guarantees safety. Up to six destinations per text, with partial analysis marked. Confirm payment recipients in your bank app.
- Scan QR codes with the camera or from an image. No conversation OCR. For extra coverage, optionally select SecureLink as default browser and choose an output browser. Review the verdict before opening. WebViews, verified app links and directly typed URLs can bypass this route.
- The reference catalog is provisional, not an allowlist. Legacy remote list downloads are disabled. No remote reputation service. Manually following redirects for one link contacts the destination, discloses your IP and may consume single-use links. Voluntary domain suggestions share only the host through the system chooser, never automatically. Do not send private data.

## Build and test

The v0.6.0-beta.3 Android release uses Kotlin. The [Rust core](core/Cargo.toml) is separate; the Android bridge can load it if packaged, but the published v0.6.0-beta.3 APK doesn't include it. An ordinary Android build doesn't need Rust or the NDK.

Use JDK 17, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in `android/local.properties`. The app targets API 34 and runs on API 24 or later. From the repository root:

```bash
(cd android && ./gradlew assembleDebug testDebugUnitTest)
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. To build a signed release, the maintainer supplies `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` via the environment or an untracked `android/keystore.properties`, then runs `./gradlew assembleRelease` from `android/`. The [release workflow](.github/workflows/ci.yml) verifies the APK signature and publishes the signed APK for `v*` tags. Never commit signing keys or credentials.



## Contributing and licensing

- Use [GitHub Issues](https://github.com/rodrigo73garcia/securelink-android/issues) for bugs and feature requests. See [Contributing](CONTRIBUTING.md) and [Security reporting](SECURITY.md). Don't post live phishing links, credentials, or personal data.
- The [Rust core manifest](core/Cargo.toml) declares MIT. The top-level [LICENSE](LICENSE) contains MIT, Apache-2.0 and GPL notices, and the [Android build manifest](android/app/build.gradle.kts) does not declare an Android-specific license. Don't infer a component-specific grant or a choice of licenses from the README; confirm the applicable terms with the maintainer before redistribution.