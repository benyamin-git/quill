# AGENTS.md

Quill is a single-module native Android app that reads Bank Melli SMS and turns
it into a latest-code card, a running balance with a delta history, and a list
of saved-contact messages. Package: `com.benyamin.quill`. Everything runs on
the device; there is no backend, no analytics, and no `INTERNET` permission.
Quill is a read-only companion and is never the default messenger.

## Project layout

```
app/src/main/java/com/benyamin/quill/
├── QuillApplication.kt, MainActivity.kt, AppContainer.kt
├── data/
│   ├── db/          QuillDatabase, SenderDao, BalanceDao, MessageDao,
│   │                CodeDao, ChargeDao
│   ├── model/       Sender, BalanceEvent, ContactMessage, LatestCode, Charge,
│   │                parse results
│   ├── prefs/       SettingsStore (Preferences DataStore)
│   ├── contacts/    ContactDirectory, PhoneNumbers (last-10 matching)
│   ├── store/       store interfaces
│   └── QuillRepository.kt
├── sms/             SmsReceiver, SmsIngestor, BankTemplate, Normalizer,
│                    CodeParser, BalanceParser, Amounts, MerchantPairer
├── notify/          Notifier, AndroidNotifier, CopyReceiver, Clipboards,
│                    NotificationIds
├── permissions/     PermissionStatus, PermissionMonitor
├── backfill/        Backfiller (first-run inbox import)
└── ui/              QuillApp, main/, history/, guide/, settings/,
                     components/, format/, theme/
app/src/test/        JVM parser and formatter tests
app/src/androidTest/ instrumented DB, receiver, and Compose tests
docs/                design spec, implementation plan, mockups
scripts/             setup-release-signing.sh
```

Parsers are pure Kotlin with no Android imports, so every fixture runs on the
JVM. Dependency injection is manual through `AppContainer`, created in
`QuillApplication`. There is no Room, Hilt, Retrofit, or network library.

## Toolchain

```bash
export JAVA_HOME=/home/benyamin/Android/jdk-17
export ANDROID_HOME=/home/benyamin/Android/Sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"
```

- JDK 17, AGP 9.4.1, Kotlin 2.4.21, Gradle 9.6.0, Compose BOM 2026.09.00.
- Haze 2.2.0 (`haze` + `haze-blur`) renders the home glass.
- `compileSdk 37.2`, `targetSdk 36`, `minSdk 36`.
- Build-tools 36.0.0 provides `apksigner`, `aapt`, and `zipalign`.
- Emulator AVD: `kumiho-api36` (API 36, Android 16).

## Build and test

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:connectedDebugAndroidTest   # needs a device or emulator
```

Start the emulator headless when needed:

```bash
$ANDROID_HOME/emulator/emulator -avd kumiho-api36 -no-snapshot -no-audio \
  -no-window -gpu swiftshader_indirect &
adb wait-for-device
```

Install and launch a debug build:

```bash
./gradlew :app:installDebug
adb shell am start -n com.benyamin.quill/.MainActivity
```

The app has no web server, port, or dashboard registration. Do not add one.

## Version scheme

The release version defaults to `0.1.0` and is overridden with
`-PquillVersion`:

```bash
./gradlew :app:packageReleaseApk -PquillVersion=0.1.0
```

- Format: `MAJOR.MINOR.PATCH`; a leading `v` is stripped. Each part must be
  0–99.
- `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`; `0.1.0` is `100`.
- `packageReleaseApk` depends on `assembleRelease` and copies the signed APK to
  `dist/Quill-v<version>.apk`. It fails if signing is not configured or the
  release APK is unsigned.
- Every downloadable artifact carries the release tag in its filename. The
  GitHub release uploads `Quill-v<version>.apk` and
  `Quill-v<version>.apk.sha256`.

## Signing and release

The release keystore and its passwords live at the repo root and are
gitignored:

- `quill-release.jks`
- `keystore.properties`

`scripts/setup-release-signing.sh` creates both with a hidden, user-entered
password (20–32 random characters recommended) and sets mode 600. The script
refuses to overwrite them without `--force`. Never commit, print, or paste their
contents. `keystore.properties.example` shows the expected keys.

Use the same key for every Quill release. A different key requires an uninstall,
which deletes the app's data. Back up both files outside the repo.

The GitHub workflows are `.github/workflows/ci.yml` (pull requests and pushes
to `main`: build, unit tests, lint, and an `aapt` check that the debug APK has
no `INTERNET` permission) and `.github/workflows/release.yml` (tags `v*` and
manual dispatch). The release workflow reads these secrets:

- `QUILL_KEYSTORE_BASE64` — `base64 -w0 quill-release.jks`
- `QUILL_STORE_PASSWORD`
- `QUILL_KEY_ALIAS` — `quill`
- `QUILL_KEY_PASSWORD` — same value as the store password

It runs unit tests and lint, packages the signed APK, verifies `versionName`,
`versionCode`, the signature, and the absence of `INTERNET`, writes the
`.sha256`, uploads the artifact, and on a tag creates a draft GitHub release
for review; publishing stays manual.

## Design

- Direction: Focused — OLED only, blue accent, house fonts
- Palette: skill `design` — blue only
- Themes: OLED only, always dark
- Type: JetBrains Mono (Latin) + Vazirmatn (Persian)
- Font setting: none
- Numerals: Latin digits
- Density: house compact
- Approved: 2026-12-12
- Glass: on — balance and pinned code panels; message feed tint-only; backdrop is a quiet field (near-black OLED, one cool pool, vignette); recipe `glass`; approved 2026-12-12
- Departures: Ban 2 (glass surfaces) — approved; Ban 7 single lift per glass surface; the code card is neutral glass, so the home drops its `primary-surface` accent panel and the code digits carry the accent

## Architecture and data flow

1. `SMS_RECEIVED` → `SmsReceiver` (`goAsync()`) → `SmsIngestor` on the app
   scope.
2. The sender is looked up in the registry (normalized address).
3. A known bank sender → `BankTemplate` and the parsers → persist the code or
   balance → notify.
4. A saved contact → persist the message → notify unless this is a backfill.
5. Anything else → ignore; nothing is stored.
6. First launch with SMS access → `Backfiller` reads the inbox **oldest
   first** through the same ingestor, so retention keeps the newest rows, then
   records the SMS backfill flag. If contacts access is also present, it runs
   the same pass again for contact names and records the contacts flag.

`MainActivity.onResume` recomputes permission status, then refreshes the contact
cache and calls `Backfiller.runIfNeeded()`. This ordering matters: contacts
granted in the guide must be visible to the backfill in the same session.

## Parsing rules

- `Normalizer` maps Arabic `ي`/`ك` to Persian `ی`/`ک`, Persian/Arabic digits to
  Latin, normalizes comma variants, and strips ZWNJ for matching. Stored
  merchant text keeps its original spelling.
- `BankTemplate.matches` requires a normalized body starting with
  «بانک ملی ایران» (or the Arabic spelling) and a code or balance parse.
- A code is a standalone 4–8 digit number after `رمز`, `کد`, or `پین`, kept as
  a string so leading zeros survive.
- Amounts are the first number after `مبلغ` (delta) or `مانده`/`موجودی`
  (balance). `تومان` is multiplied by 10 before storing; everything is stored
  as `Long` rials. A leading or trailing minus makes the delta negative.
- Balance kind comes from the message line: purchase, ATM, withdrawal,
  transfer, deposit, or increase.
- If a balance has no explicit `مبلغ`, the delta is the difference from the
  previous balance for that bank.
- `MerchantPairer` attaches an OTP merchant to a confirmation with the same
  absolute amount within 15 minutes. Without a match, the balance row shows the
  bank label.
- Duplicates are suppressed by the `raw_hash` unique index (sender + body +
  timestamp).
- Contact names match on the last 10 digits, which handles `+98` and `0`
  prefixes.
- T is a display transform: `floor(rial / 10_000)`, with thousands separators
  and a capital `T`.

## Database and retention

`QuillDatabase` is a raw `SQLiteOpenHelper`, schema version 1. `onUpgrade` is a
no-op, so bump the version and add a migration when the schema changes.

- `senders` — `address` unique (case-insensitive), label, bank id/label,
  `source` (`DISCOVERED` or `MANUAL`), created time. Manual senders use
  `bank_id = "manual:<lowercased label>"`.
- `balances` — bank, kind, signed delta rial, balance rial, merchant, account,
  occurred time, sender, `raw_hash` unique.
- `messages` — address, name, body, occurred time, `raw_hash` unique.
- `codes` — one row (`id = 1`) with the latest code, merchant, amount, bank,
  occurred time, `raw_hash`.
- `charges` — recent OTP amounts used for merchant pairing; a matched row
  records the balance id.

Pruning runs after inserts: 200 balances, 100 messages, 20 charges. The latest
code is replaced in place. `clearHistory()` deletes balances and messages only;
senders, switches, and the latest code stay. Backups and device transfer are
disabled in the manifest.

## Notifications

- Channels: `codes`, `balance`, and `messages`, all high importance. The
  balance channel id is `balance_v2`; Android cannot raise the importance of an
  existing channel, and the old `balance` channel is deleted on startup.
- Cards are custom `RemoteViews` through `DecoratedCustomViewStyle`, with
  compact and expanded layouts in `res/layout/notification_*.xml`. Keep every
  compact card that is not the group's top child inside 48 dp; the system clips
  anything taller. The top child gets more room, so the compact code card can
  run to about 53 dp. Cards use 20 dp side padding, 4 dp compact vertical
  padding (6 dp for messages), and 16 dp expanded vertical padding. Latin text
  uses JetBrains Mono and Persian text uses Vazirmatn.
- Fixed ids: `CODES = 1001`, `BALANCE = 1002`; messages use
  `messageNotificationId(address)`, so a newer text replaces that contact's
  card. Each card's title and text mirror its visible content for the
  accessibility tree and for Android 16's group preview.
- All cards share `GROUP_QUILL` with `GROUP_ALERT_CHILDREN`. Android 16
  force-groups every app's notifications; the group header and collapsed
  preview stay system chrome, and the custom cards appear when the group is
  expanded. Do not add per-type group keys or a group summary; the system
  overrides them and the summary is not rendered in the group header.
- Code: title `Code <code>`, text `<merchant> · <amount> T · Tap to copy` (bank
  label when no merchant). The card shows the code, merchant · amount, and a
  copy tile. Tapping it broadcasts to `CopyReceiver`, which writes the
  clipboard with `EXTRA_IS_SENSITIVE`, cancels the notification, and vibrates.
  If the clipboard write is refused, it opens `MainActivity` with the code.
- Balance: title `−236 T · اسنپ`, text `Balance 1,526 T`; the card shows the
  signed delta in loss/profit colour, merchant, new balance, and a tap hint.
  Tapping opens the app.
- Message: title is the contact name and the text is the message body; the card
  shows an avatar, name, time, and the full body. It is private on the lock
  screen and tapping opens the app. Messages ingested by a backfill pass
  (`notify = false`) do not notify.
- Every type checks its DataStore switch and `canNotify()` (notifications
  enabled and `POST_NOTIFICATIONS` granted) before posting.

## UI and guide gate

- Main screen order: brand row, balance card, message section, code card. The
  code card is pinned at the bottom, outside the scrolling message area.
- Messages show three cards initially; each chevron tap adds five, up to the
  stored total (the UI cap is 100). Any state past three cards shows **Show
  less**, which collapses back to three.
- The balance history is an 81%-height modal sheet with an independent
  `LazyColumn`, day groups, and day totals.
- Settings: bank senders with a dashed add row, notification switches,
  permission guide, clear history, and the version/footer line. The add-sender
  dialog rejects a duplicate address case-insensitively before insert; a
  repository rejection maps to the same inline message.
- The guide is the start destination when any of the four statuses is missing:
  SMS permissions, notification permission plus app notifications enabled,
  contacts, and battery-optimization exemption. **Continue anyway** sets a
  session bypass. Revoking permissions while on main replaces it with the
  guide unless bypassed. The guide opened from Settings has a back arrow.
- `QuillTheme` locks layout direction to LTR. Persian user data uses Vazirmatn
  13 sp, isolated from surrounding text; all other UI uses JetBrains Mono.
- Glass is one tier: `QuietField` is the only `hazeSource`, and `GlassPanel` is
  the only blurred surface (balance and pinned code). Message cards, the count
  chip, avatars, and tiles are tint-only; never nest glass in glass or blur a
  scrolling list.

## Gotchas

- Never add `INTERNET`, a network dependency, analytics, crash reporting, or an
  update checker. CI fails on the permission and the product claim depends on
  its absence.
- The manifest keeps `android.hardware.telephony` at `required=false`, declares
  `SmsReceiver` with `BROADCAST_SMS`, and `CopyReceiver` unexported.
- Material3's default content colour is black. Custom headings and card titles
  must set `color = QuillColors.Text` explicitly, or they render black on
  black.
- The latest-code card stays pinned at the bottom; do not move it into the
  message list.
- The SMS and contacts backfill flags live in DataStore
  (`sms_backfill_done_v2`, `contacts_backfill_done`). Changing parser behaviour
  does not re-import an already-backfilled inbox; bump the SMS key or clear app
  data when a re-run is intended. The `_v2` key exists to rescan installs that
  ran the v0.1.0 contacts pass and left an old code on the card.
- The latest code is the newest by `occurred_at`, not the last message
  processed. Re-ingesting the inbox repeats OTP charges, so `SmsIngestor` must
  still call `CodeDao.replace`; the DAO's upsert rejects older rows.
- If SMS injection via `adb emu sms send` returns `OK` but nothing arrives,
  check `adb logcat -b radio` for `no such table: raw`. The emulator's
  credential-encrypted telephony database can lose that table; deleting
  `/data/user/0/com.android.providers.telephony/databases/mmssms.db` as root and
  rebooting recreates it. This is an AVD problem, not a Quill bug.
- Release signing material and `dist/` are gitignored. Do not commit either.

## `.ai-state`

`.ai-state` at the project root is a gitignored, single-line note describing
where work last stopped. Read it when starting work and rewrite it before
finishing. Keep it to one line, for example:

```
published v0.1.1; physical S25 FE check pending
```
