# Quill

[![Latest release](https://img.shields.io/github/v/release/benyamin-git/quill?style=flat-square)](https://github.com/benyamin-git/quill/releases)
[![Downloads](https://img.shields.io/github/downloads/benyamin-git/quill/total?style=flat-square)](https://github.com/benyamin-git/quill/releases)
[![Licence](https://img.shields.io/github/license/benyamin-git/quill?style=flat-square)](LICENSE)

Quill is a sideloaded Android SMS app that can hold the default-SMS role. It
combines a Bank Melli dashboard — latest one-time code, running balance and
history, saved-contact messages — with a full messenger: threads, search,
sending, notifications and blocking. Everything runs on the phone; the app has
no `INTERNET` permission.

## Download

| Platform | Download |
| --- | --- |
| Android 16+ | [Quill-v0.4.0.apk](https://github.com/benyamin-git/quill/releases/download/v0.4.0/Quill-v0.4.0.apk) · [SHA-256](https://github.com/benyamin-git/quill/releases/download/v0.4.0/Quill-v0.4.0.apk.sha256) |

Quill is sideload-only; there is no Play Store or F-Droid build. All releases
are on the [releases page](https://github.com/benyamin-git/quill/releases).

## Screenshots

Rendered from the approved mockups at phone size with sample data; the shipped
app uses the same layouts.

### Android phone

| Home | Messages | Conversation |
| --- | --- | --- |
| <img src="docs/mockups/shots/fix-01-home.png" width="260" alt="Quill home screen: glass balance card over a quiet field, a capped feed of contact-message cards with a bottom fade, and the pinned latest-code glass card"> | <img src="docs/mockups/shots/msg-01-all.png" width="260" alt="Quill Messages tab: All, Contacts, Unknown and Blocked filter chips with counts, compact thread rows, and a compose button"> | <img src="docs/mockups/shots/msg-06-conversation.png" width="260" alt="Quill conversation: incoming and outgoing chat bubbles with sending and sent states, and the composer at the bottom"> |

## Install

### Android

1. Download the APK on the phone.
2. Open the file. If Android blocks the install, allow unknown apps for the
   browser or file manager under **Settings → Apps → Special app access →
   Install unknown apps**.
3. Install, open Quill, and work through the five guide rows: default SMS app,
   SMS permissions, notifications, contacts, and battery optimization. Without
   the default-SMS role the dashboard and conversations are readable and the
   composer is disabled; granting the role enables sending.

To update, install a newer APK over the existing app. Android keeps the data
only when the APK is signed with the same key; a different key requires
uninstalling, which deletes stored bank history and settings. Keep
`quill-release.jks` backed up.

## Features

- **Latest code** — a message from any sender with a Persian or English OTP
  keyword and a standalone 4–8 digit code updates the card at the bottom of the
  home screen. Tap the card to copy the code; the code notification copies it
  without opening the app.
- **Balance and history** — Bank Melli purchase, withdrawal, ATM, and transfer
  messages update the balance card and add a history row. The history sheet
  groups rows by day and shows each delta and the balance after it. Amounts are
  displayed in T (10,000-rial units, floored).
- **Merchant pairing** — when an OTP and its confirmation carry the same amount
  within 15 minutes, the merchant from the OTP is shown on the balance row. If
  no OTP matches, the bank name is shown.
- **Messenger** — every SMS thread from the system provider, with All,
  Contacts, Unknown, and Blocked filters and live counts. Search matches thread
  names, numbers, and message bodies. Opening a thread marks it read; the More
  menu also marks all threads read or starts selection. Long-press any thread,
  or choose **Select conversations**, to select threads and mark them read or
  unread, block unknown senders, or delete them in bulk. Long threads load the
  newest 200 messages with a **Load earlier** row.
- **Sending** — text SMS through the default-SMS role. A message is written to
  the provider as OUTBOX, then becomes SENT or FAILED; failed rows retry in
  place. Long messages split automatically, and a SIM chip appears on dual-SIM
  phones with the choice remembered per thread.
- **Notifications and reply** — one message card per sender replaces that
  sender's previous card, opens the conversation on tap, and supports Direct
  Reply from the shade. The message master switch and the unknown-sender
  sub-switch control them; codes and balances keep their own switches.
- **Unknown and blocked senders** — numeric senders without a saved contact are
  Unknown and can be blocked or deleted inline, or added to contacts through
  the system contact editor with the number prefilled. Saved contacts match on
  the last 10 digits or, for short codes, the digits alone. Blocking is
  app-local, hides the thread from the main filters, suppresses notifications,
  and disables sending, calling, and reply-via-message. Messages stay in the
  provider.
- **First-run import** — with SMS access granted, Quill reads the existing inbox
  oldest first through the same parser, so bank retention keeps the newest
  data. Upgrading to 0.3.1 re-reads the inbox once so codes from unknown senders
  reach the card; otherwise an imported inbox is not re-scanned.
- **Sender management** — Bank Melli senders are discovered from their message
  template. Other banks can be added manually and use the same generic code and
  balance parsers.
- **Permission guide and settings** — the guide marks each missing item and
  links to the system screen after a denial; its compact layout fits all five
  rows and **Continue anyway** on one screen at default type. Settings holds
  the bank sender list, notification switches (Codes, Balance, Message
  notifications, and Notify unknown senders off by default), the permission
  guide, and the GPL footer, which scrolls with the page. The home feed shows
  the newest contact messages in a fixed three-card area that fades at the
  bottom instead of scrolling or expanding.

## Permissions

| Permission | Why |
| --- | --- |
| `RECEIVE_SMS`, `READ_SMS` | Receive SMS as the default messenger, show threads, and import the existing inbox for bank parsing on first run. |
| `SEND_SMS` | Send SMS through the system radio and write the provider rows. |
| `READ_PHONE_STATE` | List active SIM subscriptions for the dual-SIM picker. |
| `READ_CONTACTS` | Show names for saved contacts and classify unknown senders. Contact data stays on the phone. |
| `POST_NOTIFICATIONS` | Post code, balance, message, and the one-time MMS notice. Each type has its own switch. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keep the SMS receiver responsive when the phone is idle. The guide opens the system dialog; skipping it does not block the app. |
| `VIBRATE` | Haptic feedback when a code is copied. |

There is no `INTERNET`, `WRITE_SMS`, or `CALL_PHONE` permission and no network
code. Everything is parsed and stored on the phone.

## Data and storage

The system Telephony provider is the source of truth for threads, messages,
timestamps, and unread state. Quill keeps its own app-private SQLite database
(`quill.db`, schema v3) for parsed bank data, the local blocklist, and the
per-thread SIM choice. A Preferences DataStore (`quill_settings`) holds the
notification switches and first-run flags.

Money is stored as `Long` rials; T is a display transform only
(`floor(rial / 10,000)`). Retention is bounded to 200 balance events and 20 OTP
pairing charges; the latest code is a single row replaced in place. Blocking
never deletes provider messages. Backups and device transfer are disabled, and
uninstalling deletes the app's database and settings but not the SMS provider.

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
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
```

The signed release build reads `keystore.properties` and `quill-release.jks`
from the repo root. Both are gitignored; `scripts/setup-release-signing.sh`
creates them. The build fails when signing is not configured.

```bash
./gradlew :app:packageReleaseApk -PquillVersion=0.4.0
```

The APK is copied to `dist/Quill-v0.4.0.apk`. The release workflow uses the
`QUILL_KEYSTORE_BASE64`, `QUILL_STORE_PASSWORD`, `QUILL_KEY_ALIAS`, and
`QUILL_KEY_PASSWORD` secrets, verifies the APK with `apksigner` and `aapt`, and
creates a draft release with the APK plus its `.sha256` on a `v*` tag.

## Docs

- [UI fixes design spec](docs/superpowers/specs/2026-12-14-quill-ui-fixes-design.md)
  — 0.4.0 home cap, guide, settings, short-code contacts, and message selection.
- [UI fixes implementation plan](docs/superpowers/plans/2026-12-14-quill-ui-fixes.md)
  — the task-by-task build.
- [UI fixes mockups](docs/mockups/ui-fixes.html) — 0.4.0 screens and decisions.
- [Messenger design spec](docs/superpowers/specs/2026-12-13-quill-messenger-design.md)
  — role, provider reads, sending, blocking, notifications, schema v2/v3.
- [Messenger implementation plan](docs/superpowers/plans/2026-12-13-quill-messenger.md)
  — the task-by-task build.
- [0.1.x design spec](docs/superpowers/specs/2026-12-02-quill-design.md) — the
  original dashboard scope and parsing contracts, annotated where superseded.
- [UI mockups](docs/mockups/mockups.html) — the approved screens and tokens.
- [Glass home mockups](docs/mockups/glass.html) — the quiet-field home, glass
  recipe, and empty and expanded states.
- [Messenger mockups](docs/mockups/messenger.html) — threads, conversation
  states, actions, and settings.

## Known limitations

- MMS is not supported. The receiver exists for default-SMS eligibility but
  downloads nothing and posts one notice ever. There is no RCS, group MMS, or
  attachments.
- Sending requires the default-SMS role. Without it, Quill browses and searches
  conversations but the composer is disabled.
- Blocking is local to Quill. Messages from blocked senders still arrive in the
  system provider and stay visible to other SMS apps.
- There is no message scheduling, archiving, folders, backup/restore, export,
  widget, or quick-settings tile, and no delivery-report UI beyond
  Sent/Failed.
- The built-in template covers Bank Melli only. Other banks need a manually
  added sender and use the generic parsers.
- One balance card is shown per bank. Account numbers are ignored.
- The app targets Android 16 (API 36) and newer. The UI is English-only and
  laid out for phones; there is no tablet or foldable layout.
- Android 16 groups every app's notifications under one app header. Quill's
  cards appear when the group is expanded; the collapsed group shows the
  system's short text preview.
- There is no Play Store build; releases are sideloaded APKs.

## Licence

Quill is released under the
[GNU General Public License v3.0 only](LICENSE).

The bundled fonts are licensed under the SIL Open Font License 1.1:

- [JetBrains Mono](licenses/JetBrainsMono-OFL.txt)
- [Vazirmatn](licenses/Vazirmatn-OFL.txt)

Quill is an unofficial personal tool and is not affiliated with Bank Melli.
