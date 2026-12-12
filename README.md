# Quill

[![Latest release](https://img.shields.io/github/v/release/benyamin-git/quill?style=flat-square)](https://github.com/benyamin-git/quill/releases)
[![Downloads](https://img.shields.io/github/downloads/benyamin-git/quill/total?style=flat-square)](https://github.com/benyamin-git/quill/releases)
[![Licence](https://img.shields.io/github/license/benyamin-git/quill?style=flat-square)](LICENSE)

Quill is a sideloaded Android app for Bank Melli SMS. It keeps the latest
one-time code one tap away, shows a running balance with a delta history, and
lists messages from saved contacts. It is a read-only companion: it never
becomes the default messenger, never sends SMS, and does not request the
`INTERNET` permission.

## Download

| Platform | Download |
| --- | --- |
| Android 16+ | [Quill-v0.2.0.apk](https://github.com/benyamin-git/quill/releases/download/v0.2.0/Quill-v0.2.0.apk) · [SHA-256](https://github.com/benyamin-git/quill/releases/download/v0.2.0/Quill-v0.2.0.apk.sha256) |

Quill is sideload-only; there is no Play Store or F-Droid build. All releases
are on the [releases page](https://github.com/benyamin-git/quill/releases).

## Screenshots

Rendered from the approved mockups at phone size with sample data.

### Android phone

| Main | Balance history | Setup |
| --- | --- | --- |
| <img src="docs/mockups/shots/glass-01-home.png" width="260" alt="Quill home screen: glass balance card over a quiet pool of light, three contact-message cards, and the pinned latest-code glass card with a copy tile"> | <img src="docs/mockups/shots/03-balance-history.png" width="260" alt="Quill balance history sheet: day groups with totals, deltas, and after-balance rows over a dimmed main screen"> | <img src="docs/mockups/shots/04-setup.png" width="260" alt="Quill setup guide: four permission rows with Allow buttons and a Continue anyway action"> |

## Install

### Android

1. Download the APK on the phone.
2. Open the file. If Android blocks the install, allow unknown apps for the
   browser or file manager under **Settings → Apps → Special app access →
   Install unknown apps**.
3. Install, open Quill, and work through the four permission rows. SMS access
   is required for the main screen; the other items can be granted later.

To update, install a newer APK over the existing app. Android keeps the data
only when the APK is signed with the same key; a different key requires
uninstalling, which deletes stored history and settings. Keep
`quill-release.jks` backed up.

## Features

- **Latest code** — a Bank Melli message with `رمز`, `کد`, or `پین` and a
  standalone 4–8 digit code updates the card at the bottom of the main screen.
  Tap the card to copy the code; the code notification copies it without
  opening the app.
- **Balance and history** — purchase, withdrawal, ATM, and transfer messages
  update the balance card and add a history row. The history sheet groups rows
  by day and shows each delta and the balance after it. Amounts are displayed
  in T (10,000-rial units, floored).
- **Merchant pairing** — when an OTP and its confirmation carry the same amount
  within 15 minutes, the merchant from the OTP is shown on the balance row. If
  no OTP matches, the bank name is shown.
- **Saved-contact messages** — messages from contacts in the phone's address
  book appear newest first with relative dates and a three-line clamp, and post
  a card with the contact's avatar, name, time, and text. Three cards are shown
  initially; the chevron adds five per tap, and every expanded state has a
  **Show less** control that collapses back to three.
- **First-run import** — with SMS access granted, Quill imports the existing
  inbox through the same parser, oldest first, so the retention caps keep the
  newest data.
- **Sender management** — Bank Melli senders are discovered from their message
  template. Other banks can be added manually and use the same generic code and
  balance parsers.
- **Permission guide and settings** — the guide marks each missing permission
  and links to the system screen after a denial. Settings holds the sender
  list, one switch per notification type, the guide, and clear history.

## Permissions

| Permission | Why |
| --- | --- |
| `RECEIVE_SMS`, `READ_SMS` | Read bank messages as they arrive, and import the existing inbox on first run. |
| `READ_CONTACTS` | Show names for messages from saved contacts. Contact data stays on the phone. |
| `POST_NOTIFICATIONS` | Post code, balance, and message notifications. Each type has its own switch. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keep the SMS receiver responsive when the phone is idle. The guide opens the system dialog; skipping it does not block the app. |
| `VIBRATE` | Haptic feedback when a code is copied. |

There is no `INTERNET` permission and no network code. Everything is parsed and
stored on the phone.

## Data and storage

Quill uses an app-private SQLite database (`quill.db`, schema v1) and a
Preferences DataStore (`quill_settings`). Money is stored as `Long` rials; T is
a display transform only (`floor(rial / 10,000)`).

Retention is bounded: 200 balance events, 100 contact messages, and 20 OTP
pairing charges. The latest code is a single row replaced in place.
**Clear history** in Settings deletes balances and messages; senders, the
notification switches, and the latest code stay. Backups and device transfer
are disabled, and uninstalling deletes everything.

## Build from source

The paths below are the ones on the development machine. JDK 17, compile SDK
37.2, and build-tools 36.0.0 are required.

```bash
export JAVA_HOME=/home/benyamin/Android/jdk-17
export ANDROID_HOME=/home/benyamin/Android/Sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"

./gradlew :app:assembleDebug
```

Tests and checks:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest   # needs a device or emulator
```

The signed release build reads `keystore.properties` and
`quill-release.jks` from the repo root. Both are gitignored;
`scripts/setup-release-signing.sh` creates them. The build fails when signing
is not configured.

```bash
./gradlew :app:packageReleaseApk -PquillVersion=0.2.0
```

The APK is copied to `dist/Quill-v0.2.0.apk`. The release workflow uses the
`QUILL_KEYSTORE_BASE64`, `QUILL_STORE_PASSWORD`, `QUILL_KEY_ALIAS`, and
`QUILL_KEY_PASSWORD` secrets, verifies the APK with `apksigner` and `aapt`, and
creates a draft release with the APK plus its `.sha256` on a `v*` tag.

## Docs

- [Design spec](docs/superpowers/specs/2026-12-02-quill-design.md) — scope,
  decisions, schema, parsing contracts.
- [Implementation plan](docs/superpowers/plans/2026-12-02-quill.md) — the
  task-by-task build.
- [UI mockups](docs/mockups/mockups.html) — the approved screens and tokens.
- [Glass home mockups](docs/mockups/glass.html) — the approved quiet-field
  home, glass recipe, and empty and expanded states.

## Known limitations

- The built-in template covers Bank Melli only. Other banks need a manually
  added sender and use the generic parsers.
- Quill is read-only. It does not send SMS, cannot be the default messenger,
  and does not handle MMS or RCS. Contact messages notify alongside the system
  messenger's own notification.
- Messages from unknown senders and bank promotions are discarded, not stored.
  Contact messages require `READ_CONTACTS` and a saved contact.
- The app targets Android 16 (API 36) and newer. The UI is English-only and
  laid out for phones; there is no tablet or foldable layout.
- Android 16 groups every app's notifications under one app header. Quill's
  cards appear when the group is expanded; the collapsed group shows the
  system's short text preview.
- One balance card is shown per bank. Account numbers are ignored.
- There is no search, contact threads, export, widget, or quick-settings tile.
- There is no Play Store build; releases are sideloaded APKs.

## Licence

Quill is released under the [MIT License](LICENSE).

The bundled fonts are licensed under the SIL Open Font License 1.1:

- [JetBrains Mono](licenses/JetBrainsMono-OFL.txt)
- [Vazirmatn](licenses/Vazirmatn-OFL.txt)

Quill is an unofficial personal tool and is not affiliated with Bank Melli.
