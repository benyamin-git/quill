# AGENTS.md

Quill is a single-module native Android SMS app with a Bank Melli dashboard.
Package: `com.benyamin.quill`. It requests the default-SMS role, owns the
provider-backed inbox while the role is held, and sends text SMS through the
system radio. The dashboard keeps the latest one-time code, a running balance
with a delta history, and saved-contact messages. Everything runs on the
device; there is no backend, no analytics, and no `INTERNET` permission.

## Project layout

```
app/src/main/java/com/benyamin/quill/
├── QuillApplication.kt, MainActivity.kt, AppContainer.kt
├── data/
│   ├── db/          QuillDatabase, SenderDao, BalanceDao, CodeDao,
│   │                ChargeDao, BlockedSenderDao, ThreadSimDao
│   ├── model/       Sender, BalanceEvent, LatestCode, Charge, parse results
│   ├── messaging/   MessagingStore, ProviderMessagingStore, ThreadModels,
│   │                ThreadClassifier
│   ├── prefs/       SettingsStore (Preferences DataStore)
│   ├── contacts/    ContactDirectory, ContactLookup, PhoneNumbers
│   ├── store/       store interfaces
│   └── QuillRepository.kt
├── sms/             SmsReceiver, SmsDeliverReceiver, MmsReceiver,
│                    SendStatusReceiver, SendStatusTracker, SmsIngestor,
│                    SmsSender, SmsText, ProviderWriter, SmsRole,
│                    RespondViaMessageService, BankTemplate, Normalizer,
│                    CodeParser, BalanceParser, Amounts, MerchantPairer
├── notify/          Notifier, AndroidNotifier, MessageNotificationPolicy,
│                    CopyReceiver, MessageReplyReceiver, Clipboards,
│                    NotificationIds
├── permissions/     PermissionStatus, PermissionMonitor
├── backfill/        Backfiller (first-run inbox import)
└── ui/              QuillApp, main/, messages/, history/, guide/, settings/,
                     components/, format/, theme/
app/src/test/        JVM parser, sender, and formatter tests
app/src/androidTest/ instrumented provider, DB, receiver, and Compose tests
docs/                design specs, implementation plans, mockups
scripts/             setup-release-signing.sh
```

Parsers and `SmsText` are pure Kotlin with no Android imports, so every fixture
runs on the JVM. Dependency injection is manual through `AppContainer`, created
in `QuillApplication`. There is no Room, Hilt, Retrofit, or network library.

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
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
```

Android builds are expensive; follow the global offload rules. Always pin
`ANDROID_SERIAL` for connected tests and `adb` commands. The Sony BRAVIA TV at
`192.168.1.2:5555` is a separate real device: never deploy to it, never run
connected tests bare while it is attached, and never repurpose it as a test
target.

Start the emulator headless when needed:

```bash
$ANDROID_HOME/emulator/emulator -avd kumiho-api36 -no-snapshot -no-audio \
  -no-window -gpu swiftshader_indirect &
adb wait-for-device
```

Install and launch a debug build:

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:installDebug
adb -s emulator-5554 shell am start -n com.benyamin.quill/.MainActivity
```

The app has no web server, port, or dashboard registration. Do not add one.

## Version scheme

The release version defaults to `0.4.1` and is overridden with
`-PquillVersion`:

```bash
./gradlew :app:packageReleaseApk -PquillVersion=0.4.1
```

- Format: `MAJOR.MINOR.PATCH`; a leading `v` is stripped. Each part must be
  0–99.
- `versionCode = MAJOR * 10000 + MINOR * 100 + PATCH`; `0.4.1` is `401`.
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
- Messenger approved: 2026-12-13 — three bottom tabs (Home, Messages,
  Settings), 64 dp thread rows with hairlines, Quill chat bubbles
  (`surface-3` in, `primary` out), filter chips, and inline actions
- UI fixes approved: 2026-12-14 — home capped at three cards with a gradient
  fade and 2% grain, compact guide, Settings cleanup with footer in scroll,
  short-code contacts, message selection and mark read/unread; mockup decisions
  in `docs/mockups/decisions.md`
- Glass: on — balance and pinned code panels, plus the balance history sheet
  (in-window overlay with the ClyTrade `glass-panel glass-sheet` material: 14%
  smoked fill, 9 dp blur at 115% saturation, 50% scrim, #232323 hairline,
  3% top-sheen and lift); the home
  backdrop is a quiet field (near-black OLED, one cool pool, vignette); no
  messenger surface is glass, and message cards are tint-only; recipe `glass`
- Departures: Ban 2 (glass surfaces) — approved; Ban 7 single lift per glass
  surface; the code card is neutral glass, so the home drops its
  `primary-surface` accent panel and the code digits carry the accent

## Role and permissions

`SmsRole` wraps `RoleManager.ROLE_SMS` (minSdk 36, so only the modern path
exists), the request intent, and the default-apps screen. Role state is
recomputed on `MainActivity.onResume`, after the role dialog, and before every
send. `PermissionStatus.readOnly` means the role is missing: browsing still
works and the composer is disabled.

The manifest must keep all four role components:

| Component | Action / filter | Permission |
| --- | --- | --- |
| `MainActivity` | `ACTION_SENDTO` for `sms:`, `smsto:`, `mms:`, `mmsto:` | — |
| `SmsDeliverReceiver` | `Telephony.Sms.Intents.SMS_DELIVER_ACTION` | `BROADCAST_SMS` |
| `MmsReceiver` | `WAP_PUSH_DELIVER_ACTION`, MIME `application/vnd.wap.mms-message` | `BROADCAST_WAP_PUSH` |
| `RespondViaMessageService` | `TelephonyManager.ACTION_RESPOND_VIA_MESSAGE` for the four schemes | `SEND_RESPOND_VIA_MESSAGE` |

Permissions: `RECEIVE_SMS`, `READ_SMS`, `SEND_SMS`, `READ_PHONE_STATE`,
`READ_CONTACTS`, `POST_NOTIFICATIONS`,
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `VIBRATE`. Never add `INTERNET`,
`WRITE_SMS`, or `CALL_PHONE`.

The guide has five statuses in this order: default SMS app, SMS permissions,
notifications, contacts, battery. The SMS row requests `RECEIVE_SMS`,
`READ_SMS`, `SEND_SMS`, and `READ_PHONE_STATE`; readiness counts the first
three only, so the SIM chip hides when subscriptions are unavailable rather
than blocking the guide. `Continue anyway` keeps its session bypass. The guide
uses compact copy (“Five things to set up.” and “Reads messages here. Nothing
is uploaded.”), 8 dp card gaps, and 10 dp card padding so all five rows and the
buttons fit on a 411×891 screen at default type without scrolling; the
`verticalScroll` fallback remains for large font scales.

## Architecture and data flow

### Receive

1. **Role held:** `SMS_DELIVER` → `SmsDeliverReceiver` (`goAsync()`). It joins
   multipart bodies, writes one Inbox row through `ProviderWriter`, runs
   `SmsIngestor`, then posts the message card through
   `AppContainer.notifyIncoming` with the provider thread id.
2. **Role not held:** `SMS_RECEIVED` → `SmsReceiver` returns early while the
   role is held. Otherwise it does the 0.2.0 observer path: ingest bank data and
   universal codes, and post a message card, but never write the provider.
3. `SmsIngestor` parses bank templates and universal codes. It no longer stores
   contact messages; the provider is their only copy. A live contact delivery
   bumps `repository.revision` so Home reloads.
4. `MmsReceiver` downloads nothing. It posts the one-time unsupported notice
   only after `Notifier.mmsUnsupported()` returns true, then records the
   `mms_notice_shown` flag.
5. `MessageReplyReceiver` sends a Direct Reply through `SmsSender` and always
   cancels that sender's card, even when the send is refused.

The ingress path is gated on role state so the same PDU is not processed by
both broadcasts; `raw_hash` dedupe remains a second line of defence.

### Provider messaging

`ProviderMessagingStore` is the only reader of `content://mms-sms` and
`content://sms`. It resolves canonical addresses from
`content://mms-sms/canonical-addresses`, reads the threads table, and returns
`ThreadSummary` rows decorated with contact name, blocked state, and
`ThreadKind`. All calls run on `Dispatchers.IO` and return empty on
`SecurityException`.

- Threads exclude `message_count = 0`.
- Messages page newest-first by `thread_id`; the conversation loads 200 rows
  per page.
- Search escapes `%` and `_`, matches the thread snippet through the provider,
  then the display name, address, and snippet in memory.
- Filters: All hides blocked; Contacts keeps contacts and services; Unknown is
  numeric with no contact; Blocked is the local blocklist. Counts come from
  separate All and Blocked passes.
- `markRead` updates both `content://sms` and the thread row.
- `markUnread` marks the newest inbound row in the thread unread, then the
  thread row; if there is no inbound row it writes nothing.
- Delete removes provider rows directly. Deleting a conversation asks for
  confirmation; deleting one message does not.
- `contactMessages(limit)` drives Home: contact threads only, inbound SMS only,
  newest-first, capped at 100.

Home deliberately shows inbound saved-contact messages only. Sent messages
belong in conversations.

### Backfill

`MainActivity.onResume` recomputes permission status, refreshes the contact
cache, then calls `Backfiller.runIfNeeded()`. That ordering matters: contacts
granted in the guide must be visible to the backfill in the same session.
`Backfiller` reads the inbox oldest first through `SmsIngestor` with
`notify = false`, then records `sms_backfill_done_v3`. If contacts access is
also present, it runs the same pass for contact names and records
`contacts_backfill_done`.

## Parsing rules

- `Normalizer` maps Arabic `ي`/`ك` to Persian `ی`/`ک`, Persian/Arabic digits to
  Latin, normalizes comma variants, and strips ZWNJ for matching. Stored
  merchant text keeps its original spelling.
- Universal OTP: a standalone 4–8 digit run with a keyword on either side,
  within 40 characters. Keywords include `رمز`, `کد`, `پین`, `کد تایید`,
  `کد ورود`, `code`, `otp`, `pin`, `passcode`, `verification code`, and
  `security code`. The regex rejects digits adjacent to `,`, `-`, `/`, so
  amounts and dates do not match.
- Bank templates are tried first and keep merchant and amount extraction.
- A code is stored as a string so leading zeros survive.
- `BankTemplate.matches` requires a normalized body starting with
  «بانک ملی ایران» (or the Arabic spelling) and a code or balance parse.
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
- Contact names match through `PhoneNumbers.lookupKey`: the last 10 digits
  (handling `+98` and `0` prefixes), else the digits-only form for short codes
  such as `3000 1234`; null when the address has no digits.
  `ContactDirectory.nameFor` and the contact cache use it, as does the Add to
  contacts gate in `ConversationScreen`. The blocklist keeps
  `PhoneNumbers.normalize`.
- T is a display transform: `floor(rial / 10_000)`, with thousands separators
  and a capital `T`.

## Sending

`SmsSender` owns the write path:

1. Reject blank text, a blank address, a blocked recipient, or a missing role.
2. Resolve the thread with `threadIdFor`/`ensureThread`, then the `sub_id` from
   `thread_sims`, else the system default SMS subscription.
3. Insert an OUTBOX row (`status = PENDING`, `read = 1`, creator package) and
   return its id.
4. Divide the text with `SmsManager.divideMessage`, send every part with a sent
   `PendingIntent`, and track parts in the in-memory `SendStatusTracker`.
5. `SendStatusReceiver`: all parts OK → SENT/COMPLETE; any error →
   FAILED/FAILED. It bumps `repository.revision` so the conversation reloads.
6. Retry flips the same failed row back to OUTBOX and resends the full text.
7. `RespondViaMessageService` calls the same sender; blocked or role-less calls
   no-op silently.

`SmsText` is pure Kotlin: GSM-7 detection, 160/153 and 70/67 part sizes,
`parts(text)`, and `remaining(text)`. The composer shows the counter and part
count only past one part.

Process death leaves the OUTBOX row intact; it must never be reported as SENT
without the radio callback. The tracker is memory-only, so a missing callback
does not turn into a false success.

## Database and retention

`QuillDatabase` is a raw `SQLiteOpenHelper`, schema version 3.

- v1: `senders`, `balances`, `codes`, `charges`, plus the old `messages` mirror.
- v2: adds `blocked_senders` and `thread_sims`; no bank data is touched.
- v3: drops `messages`. A fresh install never creates it. The provider owns
  every SMS row.

Tables:

- `senders` — `address` unique (case-insensitive), label, bank id/label,
  `source` (`DISCOVERED` or `MANUAL`), created time. Manual senders use
  `bank_id = "manual:<lowercased label>"`.
- `balances` — bank, kind, signed delta rial, balance rial, merchant, account,
  occurred time, sender, `raw_hash` unique.
- `codes` — one row (`id = 1`) with the latest code, merchant, amount, bank,
  occurred time, `raw_hash`.
- `charges` — recent OTP amounts used for merchant pairing; a matched row
  records the balance id.
- `blocked_senders` — normalized address primary key, original address, label,
  created time. Numeric matching uses the last 10 digits; service IDs are
  lowercased.
- `thread_sims` — thread id primary key, chosen subscription id.

Pruning runs after inserts: 200 balances and 20 charges. The latest code is
replaced in place. There is no bulk Clear history (D44): delete conversations
per thread, or clear the app's data. Senders, switches, the latest code, and the
blocklist survive per-thread deletes. Backups and device transfer are disabled.

Changing parser behaviour does not re-import an already-backfilled inbox.
Bump the SMS key or clear app data when a re-run is intended.

## Notifications

- Channels: `codes`, `balance_v2`, and `messages`, all high importance. The old
  `balance` channel is deleted on startup.
- Cards are custom `RemoteViews` through `DecoratedCustomViewStyle`, with
  compact and expanded layouts in `res/layout/notification_*.xml`. Keep every
  compact card that is not the group's top child inside 48 dp; the system clips
  anything taller. The top child gets more room, so the compact code card can
  run to about 53 dp. Cards use 20 dp side padding, 4 dp compact vertical
  padding (6 dp for messages), and 16 dp expanded vertical padding.
- Fixed ids: `CODES = 1001`, `BALANCE = 1002`, `MMS_NOTICE = 1003`; messages use
  `messageNotificationId(address)`, so a newer text replaces that address's
  card. Each card's title and text mirror its visible content for the
  accessibility tree and Android 16's group preview.
- All cards share `GROUP_QUILL` with `GROUP_ALERT_CHILDREN`. Android 16
  force-groups every app's notifications; the group header and collapsed
  preview stay system chrome. Do not add per-type group keys or a summary.
- Code: title `Code <code>`, text `<merchant> · <amount> T · Tap to copy`.
  Tapping broadcasts to `CopyReceiver`, which writes the clipboard with
  `EXTRA_IS_SENSITIVE`, cancels the notification, and vibrates. If the
  clipboard write is refused, it opens `MainActivity` with the code.
- Balance: title `−236 T · اسنپ`, text `Balance 1,526 T`; the card shows the
  signed delta in loss/profit colour, merchant, new balance, and a tap hint.
  Tapping opens the app.
- Message: title is the contact name, service ID, or raw number; text is the
  body. The card shows an avatar, name, time, and the full body, is private on
  the lock screen, opens the conversation on tap, and adds a Direct Reply
  action. A reply PendingIntent must stay `FLAG_MUTABLE`; clipboard and open
  intents stay immutable.
- `MessageNotificationPolicy`: a saved contact or an alphanumeric service posts
  by default; a numeric sender with no contact posts only when `notify_unknown`
  is on (default off). Codes bypass that policy and follow the code switch.
- Every type checks its DataStore switch and `canNotify()` before posting. The
  MMS notice also checks the message switch; the flag is set only after a
  notice actually posts.

## UI and guide gate

- `QuillApp` owns one `QuillBottomBar` with Home, Messages, and Settings.
  Conversation, New message, and the guide hide it.
- Home has a brand row, a balance card, a fixed message section, and a pinned
  code card, with no page scroll and no chevrons. The message section is capped
  at 286 dp (three compact two-line cards); when the feed overflows the cap,
  only the bottom 32 dp fades through a true vertical alpha gradient. One bank
  keeps a full-width balance card; two or more banks become an 84%-width
  snapping `LazyRow` with the next card peeking. `QuietField` carries a static
  monochrome 2% grain. The code card stays pinned at the bottom, 12 dp clear of
  the bottom bar. It shows the newest code by `occurred_at`, from any sender;
  its single-line source line is the bank label, else the contact name, else
  the sender ID or number, and ellipsizes before the `Tap to copy` hint.
- Messages: normal top bar with search and a More `DropdownMenu` (Mark all as
  read, Select conversations), filter chips with counts, 64 dp rows, unread dot
  and tab dot, empty/no-match states, and a compose FAB. Long-press or Select
  conversations enters selection: the contextual bar shows X, “N selected”,
  Select all/Deselect all, Mark read, Mark unread, Delete, and Block only when
  every selected sender is unknown and unblocked. Selection hides the filter
  chips, helper, FAB, search bar, and inline row actions; selected rows fill
  primary with an on-primary check. Bulk actions bump the repository once and
  exit selection. Outside selection, unknown rows carry inline Block and
  Delete. The thread sheet carries Call, Add to contacts for an unknown
  numeric sender, Block sender, and Delete conversation. Add to contacts opens
  the system contact editor with the number prefilled; Quill never requests
  `WRITE_CONTACTS`.
- The Messages destination takes an optional `filter` nav argument; the bottom
  bar matches tabs with `route.substringBefore('?')`.
- Conversation: day-grouped bubbles, sending/sent/failed states, retry, OTP
  bubble with Copy code, 200-message paging, SIM chip when multiple
  subscriptions exist, and a disabled composer with a role hint when read-only.
- The balance history is an 81%-height in-window `glass-sheet` overlay that
  blurs the app behind it, with an independent `LazyColumn`, day groups, and
  day totals.
- Settings: Bank senders with a dashed add row, Notifications (Codes, Balance,
  Message notifications, Notify unknown senders off by default), the permission
  guide, and the footer `Quill <version> · GPL-3.0 · No internet permission` in
  the scrolling content rather than pinned. There is no MESSAGING section:
  the default-app row, unknown/blocked counts, and Data/Clear history are gone.
  There is no back arrow; Settings is a tab. The add-sender dialog rejects a
  duplicate address case-insensitively before insert.
- The guide is the start destination when any of the five statuses is missing.
  Revoking permissions while on main replaces it with the guide unless
  bypassed. The guide opened from Settings has a back arrow.
- `sms:`, `smsto:`, `mms:`, and `mmsto:` links latch a `ComposeRequest`; a
  notification tap latches `openThread`. Both are consumed after the guide
  gate. `MainActivity` re-reads the launch SENDTO intent only when
  `savedInstanceState == null`.
- `QuillTheme` locks layout direction to LTR. Persian user data uses Vazirmatn
  13 sp, isolated from surrounding text; all other UI uses JetBrains Mono.
- Glass: `QuietField` feeds the panel haze state for `GlassPanel` (balance and
  pinned code, 9 dp). The app shell feeds a second haze state for the in-window
  `HistorySheet` overlay, which uses the ClyTrade `glass-sheet` material over
  the screen behind it. Message cards, the count chip, avatars, and tiles are
  tint-only; never nest glass in glass or blur a scrolling list.
- The guide still scrolls only as a large-type fallback; keep the compact copy
  and spacing so the five rows and Continue anyway fit at default type on a
  411×891 phone.

## Gotchas

- Never add `INTERNET`, a network dependency, analytics, crash reporting, or an
  update checker. CI fails on the permission and the product claim depends on
  its absence. MMS stays a receiver stub with no download.
- `SMS_DELIVER` is the default-app path and `SMS_RECEIVED` the observer path
  for non-default apps. `SmsReceiver` must return early while the role is held,
  or a delivery can be processed twice.
- The provider is the source of truth for SMS. Do not add a message mirror or
  cache; Home reads `contactMessages` and the Messages tab reads the provider.
- Blocked senders still receive provider rows. Blocking hides and silences
  them; it never deletes messages or rewrites the provider.
- The latest code is the newest by `occurred_at`, not the last message
  processed. Re-ingesting the inbox repeats OTP charges, so `SmsIngestor` must
  still call `CodeDao.replace`; the DAO's upsert rejects older rows.
- The SMS and contacts backfill flags live in DataStore
  (`sms_backfill_done_v3`, `contacts_backfill_done`). The `_v3` key forces one
  rescan so codes from unknown senders reach the card on installs that
  backfilled before universal OTP parsing. Never bump it for a parser-only
  change.
- Use a mutable `PendingIntent` only for the Direct Reply RemoteInput. The
  clipboard and open intents must stay immutable.
- The Home message cap fade is a real 32 dp vertical alpha gradient applied
  only when content overflows the 286 dp cap; never replace it with a hard
  clip, and keep the home free of page scrolling and chevrons.
- Contact lookup uses `PhoneNumbers.lookupKey` (last 10 digits, else digits
  only for short codes). Do not swap in `PhoneNumbers.normalize`, which stays
  the blocklist key.
- Selection exits on any completed bulk action, Back, and when the Messages
  destination leaves composition (tab switch or navigation). Closing selection
  during search restores the search bar with the query intact.
- `Settings` no longer computes unknown/blocked counts; the sender list
  refreshes on resume and on repository revision, so do not load it once in
  `init`.
- Material3's default content colour is black. Custom headings and card titles
  must set `color = QuillColors.Text` explicitly, or they render black on
  black.
- The manifest keeps `android.hardware.telephony` at `required=false`,
  declares `SmsReceiver` and `SmsDeliverReceiver` with `BROADCAST_SMS`, and
  keeps `CopyReceiver`, `SendStatusReceiver`, and `MessageReplyReceiver`
  unexported.
- If SMS injection via `adb emu sms send` returns `OK` but nothing arrives,
  check `adb logcat -b radio` for `no such table: raw`. The emulator's
  credential-encrypted telephony database can lose that table; deleting
  `/data/user/0/com.android.providers.telephony/databases/mmssms.db` as root and
  rebooting recreates it. This is an AVD problem, not a Quill bug.
- Release signing material, `dist/`, and `.ai-state` are gitignored. Do not
  commit them.

## Licence

Quill is GPL-3.0-only; the full text is in `LICENSE`. There are no per-file SPDX
headers. QUIK is a behavioural reference for role handling and the send path;
no QUIK source is copied. The bundled JetBrains Mono and Vazirmatn fonts are
under the SIL Open Font License 1.1 (`licenses/`).

## `.ai-state`

`.ai-state` at the project root is a gitignored, single-line note describing
where work last stopped. Read it when starting work and rewrite it before
finishing. Keep it to one line, for example:

```
published v0.3.0; MMS and RCS out of scope
```
