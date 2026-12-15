# Quill — Design Spec

**Status:** Draft (awaiting approval)
**Date:** 2026-12-02
**Package:** `com.benyamin.quill`
**Repo:** `~/dev/quill` → public `github.com/benyamin-git/quill`

> **Superseded in part on 2026-12-13.** The messenger scope, default-SMS role,
> sending, unknown-sender handling, schema v2/v3 and the GPL-3.0-only licence
> are defined by [2026-12-13-quill-messenger-design.md](2026-12-13-quill-messenger-design.md).
> **The home message feed is superseded on 2026-12-14** by
> [2026-12-14-quill-ui-fixes-design.md](2026-12-14-quill-ui-fixes-design.md):
> a fixed three-card cap with a real bottom fade, no chevrons, and no page scroll.
> This file remains as the 0.1.x design history.

## Objective / why

Quill is a sideloaded Android companion for one specific job: reading the bank SMS
that matter and making them usable. It pulls the 2FA code out of a Bank Melli
message so the code is one tap away, keeps a running balance with a delta history,
and shows messages from saved contacts — without becoming the default messenger,
without sending anything, and without a network permission.

> **Superseded 2026-12-13:** Quill is now a full default SMS messenger. It owns
> the inbox and sends SMS; it still keeps the no-network rule.

The phone is a Samsung Galaxy S25 FE. The user already has a messenger; Quill
must not interfere with it. Everything is local: parsing, storage, notifications.

## Success criteria / definition of done

1. The signed APK installs on the S25 FE and its manifest has no `INTERNET`
   permission (verified with `aapt dump permissions` in CI and on the device).
2. A Bank Melli OTP SMS produces the latest-code card and a code notification
   within two seconds of arrival, with the code shown exactly (leading zeros
   preserved: `0162622`).
3. Tapping the code notification copies the exact code and dismisses the
   notification. The code is on the clipboard after the app process has been
   killed beforehand.
4. A purchase/withdrawal/transfer SMS updates the balance card to
   `floor(rial / 10,000)` with thousands separators and a capital `T`
   (15,264,896 → `1,526 T`), and adds one history row with its delta and
   resulting balance.
5. An OTP for 2,360,000 followed by its confirmation shows «اسنپ» on both the
   code card and the balance history row; if no OTP is paired, the bank name is
   shown instead.
6. Messages from saved contacts appear newest-first with names, relative dates,
   and a three-line clamp; messages from unknown senders and bank promos never
   appear and are not stored.
7. The message list shows three cards initially. Each tap on the chevron adds
   five; any state past three cards shows "Show less", which collapses back to
   three. **Superseded 2026-12-14:** the feed is a fixed three-card cap with a
   bottom fade, no chevrons, and no page scroll.
8. Android settings show two Quill channels, "Codes" and "Balance"; disabling
   one stops only that notification type.
9. Revoking SMS, contacts, or notification access makes the guide replace the
   main screen on the next launch, with the missing items marked.
10. Data survives process death and reboot; indexes and caps hold (200 balance
    events, 100 contact messages) and pruning never leaves a broken history.
11. The balance history sheet opens from the card, groups by day, and scrolls
    independently of the screen behind it.
12. A malformed or unrecognised message changes nothing, posts nothing, and
    does not crash (covered by unit fixtures).
13. A `v*` tag produces a signed `Quill-v<version>.apk` plus `.sha256` on the
    GitHub release, and the workflow refuses a version that does not match the
    APK's `versionName`/`versionCode`.

## Scope

### In scope

- Bank Melli SMS only, by auto-discovered sender, with a built-in body template.
- Manually added senders for other banks, parsed with the same generic
  code/balance rules.
- 2FA code extraction, latest-code card, copy-on-tap notification.
- Balance extraction, delta pairing, per-bank balance card, history sheet.
- Saved-contact message list with pagination, relative dates, and clamping.
- First-run permission guide and settings screen.
- Full inbox backfill on first run, capped by retention.
- Two notification channels and their tap actions.
- Release packaging, signing, CI, tests, README/AGENTS documents.

### Non-goals (explicitly out)

> **Superseded 2026-12-13:** sending, the default-SMS role, per-contact threads
> and message notifications are now in scope. MMS/RCS and network features stay
> out.

- Sending SMS, becoming the default messenger, or handling MMS/RCS.
- Notifications for contact messages (the system messenger already does that).
- Per-contact threads, search, archiving, export, widgets, quick-settings tiles.
- Multiple languages; the UI is English only.
- Any network feature: no analytics, crash reporting, updates, or sync.
- Other banks' bespoke templates; their senders are manual and generic.
- Prices, offers, or anything derived from bank marketing SMS.
- Tablet or foldable-specific layouts.

## Decision log

| # | Decision | Rationale | Status | Source |
|---|---|---|---|---|
| 1 | Name Quill, label/wordmark "Quill", package `com.benyamin.quill` | Short, writing-tool metaphor, unique enough for a public repo | decided | user |
| 2 | New repo `~/dev/quill`, public `benyamin-git/quill`, sideload only | No Play policy for SMS; public releases are the install path | decided | user |
| 3 | Signed APK on GitHub Releases; no Play Store | APK download is the distribution | decided | user |
| 4 | Version `0.1.0`, `versionCode = major*10000+minor*100+patch`, `-PquillVersion`, `dist/Quill-v<version>.apk` | Matches InPlace; version always in the filename | decided | user |
| 5 | Dedicated `quill-release.jks` + `keystore.properties`, gitignored; CI secrets | In-place updates need one stable key | decided | user |
| 6 | PRs: build + unit tests + lint. Tags: signed APK + sha256 + release | Catches breakage on a public repo | decided | user |
| 7 | MIT licence — **superseded 2026-12-13: GPL-3.0-only** | Permissive, standard for small utilities | decided | user |
| 8 | JVM parser tests over every real sample, Compose UI smoke test, lint | Parsing is the risk; UI is static | decided | user |
| 9 | Read-only companion; never default messenger; never sends — **superseded 2026-12-13: role and sending added, browsing read-only without the role** | The messenger stays untouched | decided | user |
| 10 | Only bank SMS and saved-contact SMS; everything else discarded — **superseded 2026-12-13: all threads browsable, blocking and filters replace silent discard** | No promo spam, no unknown-sender data | decided | user |
| 11 | Sender registry; Bank Melli senders auto-discovered from a built-in body template | No manual setup on day one | decided | user |
| 12 | One balance card per bank (one bank today); account number ignored | Matches the approved mockup | decided | user |
| 13 | First run imports the whole inbox, capped by retention | The screen is never empty | decided | user |
| 14 | No `INTERNET`; enforced in CI | The core privacy claim | decided | user |
| 15 | Normalize Arabic `ي`/`ك` to Persian `ی`/`ک` before matching | The bank sends both spellings | assumed | recommendation |
| 16 | Code = keyword (رمز/کد) + standalone 4–8 digits, kept as string | Handles leading zeros and all observed OTPs | decided | user |
| 17 | Merchant = line after خرید / خرید اینترنتی in the OTP | The only place a merchant appears | decided | user |
| 18 | OTP amount = value after مبلغ | Context for the code card and pairing | decided | user |
| 19 | Balance = first amount after مانده; type from line prefix; explicit sign; fallback diff | Observed format carries everything | decided | user |
| 20 | Rials → `T` = floor(rial / 10,000), separators, capital T | Requested unit; avoids false precision | decided | user |
| 21 | Pair OTP and confirmation by equal amount within 15 min | Attaches merchant to the balance event | decided | user |
| 22 | Ignore the `MMDD-HH:MM` tail; use the SMS arrival time | The tail has no year and is Jalali | assumed | recommendation |
| 23 | Malformed messages ignored; never crash; never partially stored | A bank format change must fail quiet | assumed | recommendation |
| 24 | Duplicates suppressed by sender + body + timestamp | Re-delivery must not duplicate history | assumed | recommendation |
| 25 | Plain internal SQLite, no encryption, backups off | App sandbox is enough; no key management | decided | user |
| 26 | 200 balance events, 100 contact messages, oldest pruned | Bounded storage and fast UI | decided | user |
| 27 | Latest code kept until replaced, with its age, no auto-hide | The mockup behaviour, confirmed | decided | user |
| 28 | Clear history in settings, behind a confirmation | Destructive action must confirm | decided | user |
| 29 | AMOLED black, blue `#7daeec`, English only, JetBrains Mono; Vazirmatn for Persian data | Approved design; Persian merchants stay readable | decided | user |
| 30 | Balance → messages (3, +5 per tap, fade + chevron, collapse any time) → code card — **superseded 2026-12-14 by the fixed 286 dp three-card cap with a real bottom fade and no chevrons (see [2026-12-14-quill-ui-fixes-design.md](2026-12-14-quill-ui-fixes-design.md))** | Code near the thumb; no initial scroll | decided | user |
| 31 | Code card: bank, code, age, merchant + amount, copy tile; tap copies with haptic | One-tap code is the core loop | decided | user |
| 32 | History: 81% sheet, day groups with totals, delta and after-balance | Matches the approved sheet | decided | user |
| 33 | Messages: name + relative date, 3-line clamp, newest first, no grouping | Dense but calm list | decided | user |
| 34 | Settings: one row per sender, two toggles, guide, clear history, version, no-internet line | Everything configurable in one screen | decided | user |
| 35 | Guide: SMS → Notifications → Contacts → Battery, per-item button, "Continue anyway" | Permissions are the main failure mode | decided | user |
| 36 | Icon: ku `𐎤` (Noto Sans Old Persian), white on black, themed monochrome layer | Chosen from the sheet; writing-tool link | decided | user |
| 37 | Two channels with sound; code tap copies + dismisses; balance tap opens app; lock-screen content visible | Fast access, quiet privacy trade-off accepted | decided | user |
| 38 | InPlace toolchain: JDK 17, AGP 9.4.1, Kotlin 2.4.21, Gradle 9.6.0, Compose BOM 2026.09.00, no Room/Hilt | Known-good on this machine | decided | user |
| 39 | `compileSdk 37.2`, `targetSdk 36`, `minSdk 36` | One device, no legacy branches | decided | user |
| 40 | Raw `SQLiteOpenHelper` + DAOs | Room is a dependency the app does not need | assumed | recommendation |
| 41 | `SMS_RECEIVED` receiver `exported=false`; clipboard write from the broadcast, marked sensitive | System broadcasts still deliver to non-exported receivers | assumed | recommendation |
| 42 | Battery item opens the ignore-optimizations dialog, falling back to app details | Direct path on Samsung | assumed | recommendation |
| 43 | Contacts matched on the last 10 digits | Handles +98/0 prefixes | assumed | recommendation |
| 44 | Relative dates: `HH:mm`, "Yesterday", weekday, then date | Matches the mockup | assumed | recommendation |
| 45 | Clear history deletes balances + messages; senders and toggles stay | "History" means the timeline | assumed | recommendation |
| 46 | Splash: black with the ku mark, no animation | Consistent with the AMOLED design | assumed | recommendation |
| 47 | README + AGENTS.md + spec/plan committed; no analytics, crash reporting, or network code | Public repo needs honest docs | decided | user |

## Architecture

### Project layout

Single Gradle module, Kotlin + Compose, manual dependency wiring through a small
`AppContainer` created in `QuillApplication`.

```
app/src/main/java/com/benyamin/quill/
├── QuillApplication.kt, MainActivity.kt
├── data/
│   ├── db/          QuillDatabase, SenderDao, BalanceDao, MessageDao, CodeDao
│   ├── model/       Sender, BalanceEvent, ContactMessage, LatestCode, ParseResult
│   ├── prefs/       SettingsStore (DataStore: two toggles)
│   └── contacts/    ContactDirectory (READ_CONTACTS, name lookup by number)
├── sms/
│   ├── SmsReceiver.kt      SMS_RECEIVED entry point (goAsync + IO dispatcher)
│   ├── SmsIngestor.kt      normalize → classify → parse → persist → notify
│   ├── BankTemplate.kt     built-in Bank Melli signatures
│   ├── Normalizer.kt       Arabic→Persian letters, Persian/Latin digits, commas
│   ├── CodeParser.kt       keyword + 4–8 digits
│   ├── BalanceParser.kt    type line, signed amount, مانده, account
│   └── MerchantPairer.kt   OTP ↔ confirmation matching
├── notify/
│   ├── Notifier.kt         channels, code + balance notifications
│   └── CopyReceiver.kt     copy-on-tap broadcast, cancel notification
├── backfill/Backfiller.kt  one-shot inbox import + sender discovery
└── ui/
    ├── MainScreen.kt, BalanceCard.kt, MessageList.kt, CodeCard.kt
    ├── HistorySheet.kt, SettingsScreen.kt, GuideScreen.kt
    └── theme/             Color.kt, Type.kt, Theme.kt
```

### Data flow

1. `SMS_RECEIVED` → `SmsReceiver` → `goAsync()` → `SmsIngestor`.
2. Sender is looked up in the registry (normalized address).
3. Known bank sender → `BankTemplate` + parsers → persist balance/code → notify.
4. Saved contact sender → persist message (no notification).
5. Anything else → return; nothing stored.
6. First launch with SMS permission → `Backfiller` runs the same ingestion path
   over the inbox, oldest first, so caps apply to the newest data, then records
   discovered senders and the latest code.

### Database (schema v1)

- `senders(id, address UNIQUE, label, bank_id, source, created_at)` — `source`
  is `discovered` or `manual`; discovered addresses come from the Bank Melli
  template.
- `balances(id, bank_id, kind, delta_rial, balance_rial, merchant, account,
  occurred_at, sender, raw_hash UNIQUE)`.
- `messages(id, address, body, occurred_at, raw_hash UNIQUE)`.
- `codes(id, bank_id, code, merchant, amount_rial, occurred_at)` — one row kept.
- All money stored as `Long` rials; `T` is a display transform only.
- Pruning runs after every insert: `DELETE … ORDER BY occurred_at DESC LIMIT -1
  OFFSET 200` (and 100 for messages).

### Parsing contracts

- `Normalizer.body(raw): String` — maps `ي→ی`, `ك→ک`, Persian digits→Latin,
  strips ZWNJ for keyword matching but **not** for stored merchant text.
- `CodeParser.parse(body): CodeParse?` — `code: String` (4–8 digits, leading
  zeros kept), `merchant: String?`, `amountRial: Long?`.
- `BalanceParser.parse(body): BalanceParse?` — `kind` (purchase, online, ATM,
  transfer-in/out), `deltaRial: Long` (signed), `balanceRial: Long`,
  `account: String?`.
- `BankTemplate.matches(body)` — normalized body starts with «بانک ملی ایران»
  or «بانك ملي ايران» **and** yields a code or a balance; otherwise no match.
- Parsers are pure Kotlin with no Android imports, so every fixture runs on the
  JVM.

### Notification actions

- **Codes**: channel `codes`, high importance. Fixed notification id so a new
  code replaces the old one. Content: `Code <code>` and
  `<merchant> · <amount> T · Tap to copy` (bank name when no merchant).
  `PendingIntent.getBroadcast` → `CopyReceiver` (immutable). The receiver writes
  the clipboard with `EXTRA_IS_SENSITIVE`, cancels the notification, and
  vibrates. If the clipboard write throws, it opens `MainActivity` with the code
  so the in-app copy path can finish the job.
- **Balance**: channel `balance`, default importance. Title `−236 T · اسنپ`,
  text `Balance 1,526 T`; content intent opens the app. Fixed id.
- Both use the ku glyph as the small icon, public lock-screen visibility.

### Permissions

`RECEIVE_SMS`, `READ_SMS`, `READ_CONTACTS`, `POST_NOTIFICATIONS`,
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. No `INTERNET`, no `READ_PHONE_STATE`, no
`QUERY_ALL_PACKAGES`. `allowBackup=false`, `dataExtractionRules` excludes app
data from cloud/device transfer.

### UI

The approved mockups are the reference: `docs/mockups/mockups.html` and
`docs/mockups/shots/` (`01-main-collapsed`, `02-main-expanded`,
`03-balance-history`, `03-main-expanded-end`, `04-setup`, `05-notifications`,
`06-settings`, `icon-final`). Tokens:

- `#000000` background; surfaces `#0a0a0b` / `#101012`; hairlines `#232328`.
- Accent `#7daeec`; positive `#6dd58c`; negative `#ffb4ab`.
- JetBrains Mono for all UI; Vazirmatn 13 sp for Persian data (merchant names),
  isolated so bidi cannot reorder the amount.
- 16 dp page padding, 12 dp card radius, 44–48 dp touch targets.

Empty states (not in the mockups): the balance shows `—` with
"No balance message yet"; the code card shows `—` with "No code yet" and a
disabled copy tile; the message list shows "No messages yet" and no chevron.

## Risks + rollback

- **Samsung sleeping apps** can delay or drop SMS delivery. Mitigation: the
  battery item in the guide, `isIgnoringBatteryOptimizations` detection, and
  copy that names Samsung's "Never sleeping apps" list.
- **Sender IDs change** (bank rotates shortcodes). Auto-discovery adds new
  senders on the next matching message; stale rows can be removed in settings.
- **Format drift**: a bank template change silently stops parsing. Mitigation:
  fixtures from real messages, quiet failure (no half-parsed data), and the
  balance/code cards keep their last good values rather than clearing.
- **Pairing collisions**: two equal amounts inside 15 minutes can attach the
  wrong merchant. Amounts and balances are never wrong; only the merchant label
  can be. Pairing is consume-once and nearest-in-time.
- **Backfill cost** on a large inbox. Mitigation: run on IO, one cursor pass,
  stop at the caps, and reuse the live ingestion path.
- **Public samples**: the pasted bank messages contain a real account suffix and
  balances. Test fixtures are sanitized (account `•••••`, shifted amounts,
  merchants kept) before commit; raw messages never enter the repo.
- **Rollback**: uninstall removes all data; nothing is remote. Git revert and a
  re-tagged release. Keep the keystore backed up outside the repo, or updates
  require an uninstall.

## Dependencies / ordering

- JDK 17 at `~/Android/jdk-17`, SDK 37.2, build-tools 36.0.0, emulator
  `kumiho-api36` — all present.
- Fonts: JetBrains Mono (OFL, already in the mockups) and Vazirmatn (OFL,
  already downloaded for the mockups). Noto Sans Old Persian (OFL) is only used
  to extract the ku path; the font is not bundled.
- Public repo and four Actions secrets (`QUILL_KEYSTORE_BASE64`,
  `QUILL_STORE_PASSWORD`, `QUILL_KEY_ALIAS`, `QUILL_KEY_PASSWORD`) before the
  first tag.
- Order: spec → plan → scaffolding → parsing + tests → storage/backfill →
  notifications → UI → release workflow → device verification.

## Open questions

None.
