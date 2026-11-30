# SecureLink for Android

**English** · [Português (Brasil)](README.pt-BR.md)

SecureLink checks web links for signs of phishing before handing them off to the browser you choose. It also lets you inspect QR codes and links you paste or share. It is free to use, with no account or ads.

[Download the signed APK · GitHub Releases](https://github.com/rodrigo73garcia/securelink-android/releases/latest) · [Google Play Protect and APK verification](docs/security/play-protect.md)

## Install and get started

1. On Android 7.0 or newer (API 24+), open the latest [GitHub Release](https://github.com/rodrigo73garcia/securelink-android/releases/latest). Under **Assets**, download `securelink-v<version>.apk`, not a source-code archive. The project distributes its signed APK on GitHub, not through Google Play.
2. Keep Play Protect on. If it offers to scan the APK, let the scan finish. If it flags the app as harmful or blocks installation, stop and [follow the Play Protect guide](docs/security/play-protect.md). A valid signature does not override a warning.
3. Open SecureLink, tap **Activate protection — 1 tap**, and set it as the default browser in Android. Choose the installed browser that should open links. You can also use **Test a link** or **Share → SecureLink** without changing the default browser.

## What it checks

- **Lookalike domains.** The app looks for misleading characters in internationalized domain names, misspelled brand names, and brand names combined with bait words. For illustration only: `аpple.example` starts with Cyrillic `а`, `paypa1.example` ends its brand name with the digit `1`, and `microsoft-login.example` adds a login cue. These use the reserved `.example` suffix and are not live phishing links or guaranteed verdicts ([RFC 2606](https://www.rfc-editor.org/rfc/rfc2606)).
- **Other risk signals.** The local checker considers signals such as IP addresses used as hosts, URL obfuscation, suspicious terms and known shorteners. It checks a local blocklist if one is available. The v0.5.0 APK does not bundle a blocklist, and its configured update URL returns HTTP 404; don't rely on automatic blocklist coverage in that version.
- **QR Shield.** Scan with the camera, pick an image, or share one to SecureLink. QR codes are decoded locally. It checks web links and identifies other payloads, such as Wi-Fi and Pix payment data, without opening them or taking action automatically. Recognizing a Pix payload does not verify the recipient.

The Android checker uses the [bundled brand list](android/app/src/main/assets/brands/br.json), which includes Brazilian and international entries. The [Global Trust Registry](trust-registry/) is a staged data expansion, not a claim of additional coverage in v0.5.0.

## What it can and can't intercept

When Android sends an HTTP(S) link to SecureLink as the default browser, it checks the link locally. Low-risk links are forwarded to your selected browser; suspicious links show an explanation before you decide what to do. A low-risk result does **not** prove a site is safe.

SecureLink cannot intercept links opened inside another app's WebView or in-app browser, addresses entered directly in a browser, or verified Android App Links opened directly by another app. Use **Share → SecureLink** when available, or paste the address into **Test a link**. SecureLink isn't a VPN and doesn't inspect browser traffic.

## Privacy and network use

The initial link verdict and QR decoding work on-device without an account, a paid API, or a cloud URL scanner. The optional **Also follow redirects** check in **Test a link** makes network requests to the destinations it checks; leave it off for an offline check. The app also attempts to fetch the blocklist over HTTPS when online. It does not install a custom certificate, decrypt HTTPS, or read SMS messages or other apps' notifications.

## Suggesting a domain for review

If a manual, offline check returns a clean result for a host that is not yet in the bundled brand list, **Test a link** offers a **Suggest domain for review** button. It sends nothing automatically: choosing **Share domain name** opens the Android share sheet, and only the DNS host — never the path, query, credentials or page content — can be shared. A suggestion is a review request, not verification and not a trust decision.

## Build and test

The v0.5.0 Android release uses Kotlin. The [Rust core](core/Cargo.toml) is separate; the Android bridge can load it if packaged, but the published v0.5.0 APK doesn't include it. An ordinary Android build doesn't need Rust or the NDK.

Use JDK 17, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in `android/local.properties`. The app targets API 34 and runs on API 24 or later. From the repository root:

```bash
(cd android && ./gradlew assembleDebug testDebugUnitTest)
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. To build a signed release, the maintainer supplies `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` via the environment or an untracked `android/keystore.properties`, then runs `./gradlew assembleRelease` from `android/`. The [release workflow](.github/workflows/ci.yml) verifies the APK signature and publishes the signed APK for `v*` tags. Never commit signing keys or credentials.

For a manual check, paste `https://example.com` or one of the `.example` lookalikes into **Test a link**, leave redirect checking off, and inspect the verdict without opening the destination. If you work on the Rust core, run `cargo test --manifest-path core/Cargo.toml` separately.

## Contributing and licensing

- Use [GitHub Issues](https://github.com/rodrigo73garcia/securelink-android/issues) for bugs and feature requests. See [Contributing](CONTRIBUTING.md) and [Security reporting](SECURITY.md). Don't post live phishing links, credentials, or personal data.
- The [Rust core manifest](core/Cargo.toml) declares MIT. The top-level [LICENSE](LICENSE) contains MIT, Apache-2.0 and GPL notices, and the [Android build manifest](android/app/build.gradle.kts) does not declare an Android-specific license. Don't infer a component-specific grant or a choice of licenses from the README; confirm the applicable terms with the maintainer before redistribution.
