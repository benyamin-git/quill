# Quill Messenger — Design Spec

**Status:** Final
**Date:** 2026-12-13
**Package:** `com.benyamin.quill`
**Repo:** `~/dev/quill` → public `github.com/benyamin-git/quill`
**Supersedes:** the read-only scope in [2026-12-02-quill-design.md](2026-12-02-quill-design.md)

## Objective / why

Quill 0.3.0 becomes the phone's default SMS app while keeping the dashboard that
made it useful. The home screen still shows the newest OTP, the running bank
balance and saved-contact messages; a new Messages tab adds the full messenger:
conversations from every sender, compose and send, notifications with inline
reply, and explicit controls for unknown and blocked senders. Universal OTP
recognition means a code from any service or person can reach the pinned card
and the copy flow, not only Bank Melli codes.

The app remains offline, single-device and private: no `INTERNET` permission, no
analytics, no crash reporting, no MMS download, no RCS. The code is relicensed
from MIT to GPL-3.0-only, with QUIK (the user's GPL-3.0 app) as the behavioural
reference for role handling and the send path, reimplemented in Quill's Compose
UI rather than copied wholesale.

## Success criteria / definition of done

1. Android's default-apps screen lists Quill as an SMS app and `ROLE_SMS` can be
   granted; the onboarding guide opens with the default-app step and Settings
   shows the live role state.
2. With the role held, an incoming SMS produces exactly one Telephony provider
   Inbox row, one thread in Messages, and one message notification. Re-delivery
   of the same PDU does not duplicate any of them.
3. Without the role, conversations, search and Home stay readable and the
   composer is disabled with a "Set Quill as default to send" hint; granting the
   role from that hint enables sending without a restart.
4. Sending a short message writes an OUTBOX row, moves it to SENT on success,
   and shows FAILED with tap-to-retry on failure. A message over one SMS is
   split into parts, and the counter appears only past one part.
5. The SIM chip appears above the composer only when more than one subscription
   is active, remembers the choice per thread, and falls back to the system
   default when the remembered SIM is gone.
6. Messages filters show All / Contacts / Unknown / Blocked with live counts.
   Unknown numeric senders carry inline Block and Delete; blocked senders are
   silent, hidden from All/Contacts/Unknown, cannot be messaged or called, and
   reappear under Blocked with Unblock.
7. Universal OTP parsing finds a 4–8 digit code with a Persian or English
   keyword on either side, updates the pinned card, notifies through the code
   channel, and shows a Copy code chip in the thread. Amounts, dates, order
   numbers and 3- or 9-digit runs do not match.
8. Search matches thread names, raw numbers and bodies within the active filter.
   Empty, no-match and zero-thread states render the approved mockups.
9. Long conversations load the newest 200 messages with a Load earlier row.
10. Message notifications replace per sender, support direct reply, open the
    conversation on tap, and honour the master message switch. The unknown-sender
    notification sub-switch exists, defaults off, and never suppresses code
    notifications.
11. Home keeps its approved appearance; its message feed reads saved contacts
    from the provider newest-first, and the code card shows the newest parsed
    OTP from any sender with the sender name or number as its source line.
12. Upgrading from 0.2.0 keeps senders, codes, balances and charges, drops the
    old saved-contact message mirror, and does not re-scan the inbox.
13. `README.md`, `AGENTS.md`, `LICENSE` and the old spec reflect the messenger
    and GPL-3.0-only; the mockup decisions record is committed.
14. Unit tests, lint, instrumented tests and a manual S25 FE pass are green.
    CI stays build + unit + lint; a `v0.3.0` tag produces a draft release with
    `Quill-v0.3.0.apk` and `.sha256`. The APK still has no `INTERNET`
    permission.

## Scope

### In scope

- Default-SMS role: eligibility components, role request, role-loss handling,
  `SMS_DELIVER`, `WAP_PUSH_DELIVER` stub, `RESPOND_VIA_MESSAGE`.
- Provider-backed conversation list, conversation screen, search, paging,
  unread state, delete.
- Text-only SMS compose and send, multipart, SIM selection, failure and retry.
- Universal OTP parsing, pinned code card integration, Copy code chip.
- Unknown/service classification, blocking, blocklist storage, inline actions.
- Message notifications with direct reply and per-conversation deep links.
- Settings messenger section, onboarding guide step, GPL footer.
- GPL-3.0 licence, documentation rewrite, version 0.3.0, draft release.

### Non-goals (explicitly out)

- MMS download, rendering, attachments, group MMS threads; the WAP push receiver
  only reports that MMS is unsupported.
- RCS, chat features, read receipts, typing indicators.
- Message scheduling, archiving, folders, backup/restore, device transfer.
- Delivery-report UI beyond Sent/Failed.
- Multiple themes, light mode, tablet or foldable layouts.
- Google Play distribution or Play SMS-permission review.
- Any `INTERNET` permission, network library, analytics or crash reporting.
- Sending from the app when Quill does not hold the SMS role.

## Decision log

| # | Decision | Rationale | Status | Source |
| --- | --- | --- | --- | --- |
| D1 | Quill becomes a full default SMS messenger and keeps the home dashboard; Messages is added as a tab. | The read-only companion cannot send or own the inbox; the dashboard remains the differentiator. | decided | user |
| D2 | Three bottom tabs: Home, Messages, Settings. Home content and order stay unchanged. | Approved mockups; no home redraw. | decided | user |
| D3 | UI follows the approved 2026-12-13 messenger mockups (Focused, OLED, blue, JetBrains Mono + Vazirmatn, compact rows, bubbles, filter chips). | Extends the approved house direction; recorded in `docs/mockups/decisions.md`. | decided | user |
| D4 | MMS is unsupported: the WAP push receiver is declared for role eligibility, downloads nothing, and posts a one-time notice. `INTERNET` stays absent. | Minimum viable role compliance without a network stack. | decided | user |
| D5 | The default-SMS step is the first status in the onboarding guide; Continue anyway still bypasses. | Role is the gate for the messenger and matches Android's recommended order. | decided | user |
| D6 | Before the role: browse, search and manage; sending is disabled with a hint. Settings row requests the role, and opens system default-apps when held. | Honest read-only mode; no silent failed sends. | decided | user |
| D7 | Universal OTP: keyword on either side, 4–8 digit standalone number within 40 characters of it, Persian and English keywords; bank templates keep precedence. | Covers common Persian and English phrasing without matching arbitrary numbers. | decided | user |
| D8 | Every parsed code updates the pinned card and notifies through the code channel, including codes in contact conversations; the code switch still applies. | The app's core promise is that a code is always one tap away. | decided | user |
| D9 | Unknown = a numeric sender with no device-contact match, including short codes. Alphanumeric sender IDs are services, not Unknown. | Numeric strangers are actionable spam risk; brand IDs are recognisable services. | decided | user |
| D10 | The system Telephony provider is the source of truth for threads, messages, timestamps and unread. Quill SQLite keeps only parsed bank data plus messenger settings. | No duplicated inbox, no drift, and every SMS app sees the same history. | decided | user |
| D11 | Outgoing messages are written as OUTBOX before sending, then SENT or FAILED; failed rows stay visible with retry. | Matches the approved send states and survives process death. | decided | user |
| D12 | Blocking is an app-local list; messages stay on the phone, are hidden from All/Contacts/Unknown, never notify, and block outgoing SMS, reply-via-message and the call action. Unblock restores. | Reversible, non-destructive, and consistent in both directions. | decided | user |
| D13 | Short codes are Unknown and carry inline Block/Delete. | They are the most common spam source and have no contact match. | decided | user |
| D14 | Read state uses the provider `read` column; opening a thread marks it read. **Amended 2026-12-14: opening a thread is no longer the only read control — selection Mark read/unread, Select all, and Mark all as read also update it (see [2026-12-14-quill-ui-fixes-design.md](2026-12-14-quill-ui-fixes-design.md)).** | Matches every other SMS app and survives reinstall. | decided | user |
| D15 | Composer drafts live in memory only. | No hidden draft state; smallest behaviour. | decided | user |
| D16 | Home shows saved-contact messages only, backed by the provider, with its existing appearance. | Keeps the dashboard focused; unknown senders live in Messages. | decided | user |
| D17 | Message notifications: master switch, inline reply, tap opens the conversation; unknown senders have a sub-switch that defaults off. | Standard messenger behaviour without turning unknown spam into noise. | decided | user |
| D18 | Forward opens New message with the body prefilled and the To field focused. | Reuses the normal composer and provider write path. | decided | user |
| D19 | Call uses `ACTION_DIAL`, no `CALL_PHONE` permission. | No extra runtime permission or confirmation. | decided | user |
| D20 | Search matches thread names, raw numbers and message bodies within the active filter chip. | One search box, predictable scope. | decided | user |
| D21 | Long messages split automatically; the counter and part count appear only past one part. | Normal SMS behaviour without permanent chrome. | decided | user |
| D22 | A composer SIM chip appears with multiple active subscriptions, opens a sheet, and remembers the choice per thread. | Explicit control on dual-SIM devices; hidden on single-SIM. | decided | user |
| D23 | Upgrade keeps senders, codes, balances and charges; drops the old message mirror; does not re-scan the inbox. | No stale codes or duplicate history; bank data is preserved. | decided | user |
| D24 | Version 0.3.0, versionCode 300. | The messenger lands on the 0.x line; 1.0 waits for MMS. | decided | user |
| D25 | All documentation is part of this plan: README, AGENTS, GPL-3.0 LICENSE, old-spec annotation; no per-file SPDX headers. | Keeps the repo coherent and the licence explicit without churn. | decided | user |
| D26 | Testing: JVM unit tests, instrumented provider/role/UI tests, manual S25 FE pass. CI stays build + unit + lint. | Provider paths need a real Android runtime; CI stays fast. | decided | user |
| D27 | A 6 px accent dot marks unread messages on the Messages tab. | Quiet chrome, no count noise. | decided | user |
| D28 | `sms:` and `smsto:` links open the existing thread or New message, with the body parameter prefilled. | Standard behaviour and role expectations. | decided | user |
| D29 | Long threads load 200 newest messages with a Load earlier row. | Bounded memory and fast open. | decided | user |
| D30 | The code card source line shows the sender ID or number for non-bank codes, the bank label for banks, plus merchant and amount when parsed. | Keeps the card honest for universal OTP. | decided | user |
| D31 | 0.3.0 is released as a draft GitHub release, published manually. | Same gate as previous releases. | decided | user |
| D32 | The 2026-12-02 spec is annotated where the read-only decisions are superseded, not rewritten. | Keeps the historical record. | decided | user |
| D33 | Licence is GPL-3.0-only, relicensed from MIT by the copyright holder; QUIK is the behavioural reference, not a source copy. | No mature MIT messenger exists; GPL matches the reference apps. | decided | user |
| D34 | Database schema v2 adds `blocked_senders` and `thread_sims`; v3 drops `messages` once Home reads the provider. | Blocklist and per-thread SIM need persistence; the mirror cannot be dropped until its last reader moves. | assumed | recommendation |
| D35 | Provider reads use the threads table plus canonical addresses; messages page newest-first by thread. | One list query plus one address query, robust on Samsung's provider. | assumed | recommendation |
| D36 | New code lives in `data/messaging/` and `ui/messages/`; send and receive classes stay in `sms/`. | Follows the existing package layout. | assumed | recommendation |
| D37 | Message notifications reuse the `messages` channel and card layout, adding a RemoteInput reply action. | Least new surface; keeps the approved card design. | assumed | recommendation |
| D38 | Search runs from one character with a 250 ms debounce, escaping LIKE wildcards. | Names and numbers are short; avoids a scan per keystroke. | assumed | recommendation |
| D39 | The Home feed asks the provider for the newest 100 saved-contact messages. | Matches the existing feed cap while keeping the query bounded. | assumed | recommendation |
| D40 | Retry reuses the failed provider row instead of inserting a new one. | No duplicate rows, same thread position. | assumed | recommendation |
| D41 | Settings footer reads "Quill <version> · GPL-3.0 · No internet permission" in the scrolling content. **Amended 2026-12-14: the footer scrolls with the page instead of staying pinned; the version follows the release manifest (0.4.0).** | Surfaces version and licence without an About screen. | assumed | recommendation |
| D42 | `RESPOND_VIA_MESSAGE` sends through the same pipeline and silently no-ops for blocked senders or a missing role. | Required role component; honours D12. | assumed | recommendation |
| D43 | The MMS unsupported notice is shown once ever, tracked by a DataStore flag. | The role is still usable; no repeated spam. | decided | user |
| D44 | The Settings Clear history row is removed. Conversations are deleted per thread; balance history persists until the app's data is cleared. | A bulk clear no longer matches a provider-owned inbox and invites accidental data loss. | decided | user |

## Architecture

### Role and permissions

Quill holds `RoleManager.ROLE_SMS` (API 29+; minSdk 36 so only the modern path
exists). Eligibility requires all of the following in `AndroidManifest.xml`:

| Component | Action / filter | Permission |
| --- | --- | --- |
| `MainActivity` | `ACTION_SENDTO` for `sms:`, `smsto:`, `mms:`, `mmsto:` | — |
| `SmsDeliverReceiver` | `Telephony.Sms.Intents.SMS_DELIVER_ACTION` | `BROADCAST_SMS` |
| `MmsReceiver` | `WAP_PUSH_DELIVER_ACTION`, MIME `application/vnd.wap.mms-message` | `BROADCAST_WAP_PUSH` |
| `RespondViaMessageService` | `TelephonyManager.ACTION_RESPOND_VIA_MESSAGE` for the four schemes | `SEND_RESPOND_VIA_MESSAGE` |

Permissions added: `SEND_SMS`, `READ_PHONE_STATE`. Kept: `RECEIVE_SMS`,
`READ_SMS`, `READ_CONTACTS`, `POST_NOTIFICATIONS`,
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `VIBRATE`. Never added: `INTERNET`,
`WRITE_SMS`, `CALL_PHONE`.

`SmsRole` wraps `RoleManager.isRoleHeld` and the request intent. Role state is
recomputed on `MainActivity.onResume`, after the role dialog, and before every
send. The guide has five statuses in this order: default SMS app, SMS
permissions, notifications, contacts, battery. "Continue anyway" keeps its
session bypass.

Two receive paths exist:

- **Role held:** `SMS_DELIVER` is authoritative. It extracts PDUs with
  `Telephony.Sms.Intents.getMessagesFromIntent`, joins multipart bodies, writes
  the Inbox row through the provider, then runs the ingestor and notification.
- **Role not held:** `SMS_RECEIVED` keeps the 0.2.0 observer behaviour (parse,
  notify, store bank data) but never writes the provider.

The ingress path is gated on role state so the same message is not processed
twice; `raw_hash` dedupe remains as a second line of defence.

### Provider messaging layer

`ProviderMessagingStore` (new, `data/messaging/`) is the only reader of
`content://mms-sms` and `content://sms`:

```kotlin
interface MessagingStore {
    suspend fun threads(filter: ThreadFilter, query: String?): List<ThreadSummary>
    suspend fun messages(threadId: Long, page: Int, pageSize: Int = 200): List<MessageRow>
    suspend fun markRead(threadId: Long)
    suspend fun unreadCount(): Int
    suspend fun deleteThread(threadId: Long)
    suspend fun deleteMessage(messageId: Long)
    suspend fun threadIdFor(address: String): Long?
    suspend fun ensureThread(address: String): Long
}
```

- Thread list: `Telephony.Threads.CONTENT_URI` (`content://mms-sms/conversations`),
  excluding rows with `message_count = 0`; canonical addresses resolved from
  `content://mms-sms/canonical-addresses` by `recipient_ids`. Each row becomes a
  `ThreadSummary(threadId, address, displayName, snippet, date, unread, blocked,
  service)`.
- Messages: `content://sms` filtered by `thread_id`, newest-first, read up to
  `page * 200` rows and close the cursor; the UI receives the newest window.
- Search: `body LIKE ?` (escaped `%`/`_`) combined with the active filter, plus
  in-memory matching on display name and raw number.
- Unread: count threads whose `read = 0`; opening a thread updates
  `content://sms` `read = 1` for its rows.
- Delete: `ContentResolver.delete` on the thread/message; MMS rows in the same
  thread are deleted with it because the provider owns the thread.
- All calls run on `Dispatchers.IO`; no provider call on the main thread.

`ThreadClassifier` is pure Kotlin: given an address and the resolved contact
name, it returns `Contact`, `Service` (alphanumeric sender ID) or `Unknown`
(numeric with no contact). Phone matching reuses `PhoneNumbers.last10`.

### Database schema v2 and v3

`senders`, `balances`, `codes`, `charges` are unchanged. Version 2 adds two
tables; version 3 drops `messages` and `MessageDao` after the provider-backed
Home feed lands. New tables:

```sql
CREATE TABLE blocked_senders (
  address_norm TEXT PRIMARY KEY,
  address      TEXT NOT NULL,
  label        TEXT,
  created_at   INTEGER NOT NULL
);

CREATE TABLE thread_sims (
  thread_id INTEGER PRIMARY KEY,
  sub_id    INTEGER NOT NULL
);
```

`onUpgrade(1, 2)` creates both tables and drops `messages`; no bank data is
touched. Blocked matching uses the same normalized form as contact matching
(last 10 digits for numbers, lowercased trimmed text for service IDs).

### Sending

`SmsSender` (`sms/`) owns the write path:

1. Reject if the role is not held, the address is blocked, or the text is blank.
2. Resolve `sub_id` from `thread_sims`, else `SubscriptionManager`'s default SMS
   subscription; resolve the thread with `threadIdFor` or `ensureThread`.
3. Insert an OUTBOX row (`type = OUTBOX`, `status = PENDING`, `read = 1`,
   `date = now`) and return its id.
4. `SmsManager.createForSubscriptionId(subId)`, divide the text, and send each
   part with a sent `PendingIntent` carrying the row id and part index.
5. `SendStatusReceiver` aggregates parts: all OK → `type = SENT`,
   `status = COMPLETE`; any error → `type = FAILED`, `status = FAILED`. The
   conversation reads the row type for its bubble state.
6. Retry flips the row back to OUTBOX and resends; delete removes the row.

Multipart and counter logic is pure Kotlin (`SmsText`): GSM-7 detection,
160/153 and 70/67 part sizes, `parts(text)` and `remaining(text)`. The composer
shows `"<used> / <limit>"` and the part count only when `parts > 1`.

`RespondViaMessageService` calls the same `SmsSender` with the number from the
intent data and `Intent.EXTRA_TEXT`; blocked or role-less calls return without
sending.

### Universal OTP

`CodeParser.parse` keeps its bank-shaped merchant/amount extraction and gains
universal matching:

- Keywords (normalized): `رمز`, `کد`, `پین`, `کد تایید`, `کد ورود`, `code`,
  `otp`, `pin`, `passcode`, `verification code`, `security code`.
- A standalone 4–8 digit run (existing `codeRegex`, so no decimals, dates or
  amounts) within 40 characters after **or before** the nearest keyword.
- Bank templates are tried first and keep their merchant and amount.
- Codes stay strings; leading zeros survive.
- `LatestCode` keeps its columns; for non-bank codes its stored `bankLabel`
  becomes the source label (contact name, service ID, or raw number), so the
  code card and notification need no new field.

Every parsed code calls `CodeDao.replace` and, subject to the code switch and
`canNotify()`, posts the code notification. The Home card shows the newest code
by `occurred_at`; its source line is the bank label, else the sender ID, else the
raw number. In a thread, a message whose body parses as a code renders the OTP
bubble: 32 px code in the accent plus a Copy code chip that writes the clipboard
with `EXTRA_IS_SENSITIVE`.

### Blocking, filters and unknown senders

`BlockedSenderDao` stores normalized addresses. Every read path decorates
`ThreadSummary` with `blocked` before filtering:

- **All** — everything except blocked.
- **Contacts** — contact threads plus service IDs.
- **Unknown** — numeric senders with no contact match, including short codes.
- **Blocked** — blocked threads only, with Unblock.

Unknown rows carry inline Block and Delete; the thread sheet carries Call, Block
sender and Delete conversation for every unblocked thread. Blocking hides future
messages, suppresses notifications, disables the composer and the call action,
and refuses `RESPOND_VIA_MESSAGE`. Deleting a conversation or a message removes
provider rows directly; the conversation deletion asks for confirmation, single
message deletion does not.

### Notifications

Existing channels stay: `codes`, `balance`, `messages` (and `balance_v2`).
Message cards keep the custom RemoteViews layout, one per address replacing the
previous card, grouped under `GROUP_QUILL`. Changes:

- Title is the contact name, service ID or raw number; the body is the message.
- A Direct Reply action with a `RemoteInput` sends through `SmsSender`; a
  blocked or role-less reply fails silently and the card is removed.
- The tap `PendingIntent` carries the thread id and opens that conversation.
- The unknown-sender switch (`notify_unknown`, default off) suppresses
  notifications for numeric senders with no contact match only.
- Code notifications ignore the unknown switch; they follow the code switch.
- The MMS stub posts one "MMS isn't supported" notice ever, with no download.

### UI map

Single activity, Compose, manual DI through `AppContainer`. `QuillApp` gains a
bottom bar (56 dp tabs, gesture bar) and these destinations:

| Destination | Contents |
| --- | --- |
| Home | Unchanged dashboard; feed now provider-backed for saved contacts; universal code card |
| Messages | Top bar with search and More menu (Mark all as read, Select conversations), filter chips with counts, 64 dp thread rows, unread dot/badge, empty and no-match states, FAB; long-press or Select conversations enters selection with bulk mark read/unread, block, delete (amended 2026-12-14) |
| Conversation | Back, avatar, name and "SMS", call and overflow; day-grouped bubbles; paging; failed retry; composer with hint, SIM chip, counter and send |
| New message | Back, To field, contact suggestions; typed number starts a thread |
| Settings | Bank sender list, Notifications (Codes, Balance, Message notifications, Notify unknown senders off by default), permission guide, and the GPL footer in the scrolling content. **Amended 2026-12-14:** there is no MESSAGING section; the default-app row, unknown/blocked counts, and Data/Clear history are gone |

Sheets and dialogs follow the approved mockups: message actions (Copy text,
Forward, Delete message), thread actions (Call, Block sender, Delete
conversation), delete confirmation with a `loss` label. Glass stays on the Home
balance and pinned code only; no messenger surface is glass.

### Migration and licence

`QuillDatabase` bumps to version 2 for the two new tables, then version 3 when
the Home feed no longer reads `messages`. The SMS/contacts backfill flags stay
untouched, so upgrading installs do not rescan. `messages` history is dropped by
design; the provider already holds every SMS.

MIT → GPL-3.0-only is a relicence by the sole copyright holder. Add the GPL-3.0
text as `LICENSE`, update README/AGENTS, and show the licence in the Settings
footer. QUIK may be consulted for role, provider and send behaviour, but code is
written against Quill's existing architecture and UI; no QUIK source is copied
verbatim.

## Risks + rollback

| Risk | Mitigation |
| --- | --- |
| Samsung provider columns or thread queries differ from AOSP | Provider tests run on the S25 FE; threads fall back to grouping recent `content://sms` rows by `thread_id` if the threads table is empty |
| Role dialog refused or role revoked | Read-only mode, guide bypass, Settings row; no feature silently half-works |
| Duplicate processing from both SMS broadcasts | Role-gated ingress plus `raw_hash` dedupe |
| Dual-SIM subscription list hidden without permission | `READ_PHONE_STATE` requested; SIM chip hidden when the list is empty; system default is the fallback |
| Multipart send partially fails | Row becomes FAILED; retry resends the whole text; no half-sent SENT rows |
| Inline reply with custom RemoteViews misbehaves on API 36 | Instrumented notification test and device check; fall back to tap-to-open if the reply action cannot render |
| Wrong provider row type/status | Instrumented send test asserts OUTBOX → SENT/FAILED transitions |
| Long thread memory | 200-row paging, cursor closed per page |
| Licence change surprises | Sole-author relicence documented in README and the release notes |
| Release regression | Tag creates a draft; publish stays manual; rollback is re-pointing the default SMS app and shipping 0.2.x |

Rollback for data: schema v2 has no downgrade path; restoring 0.2.0 requires
clearing app data. Bank history is the only local data lost, and the provider
keeps the messages.

## Dependencies / ordering

1. Schema v2 and DAOs (D34) before any store writes.
2. Provider messaging layer before Messages UI and Home feed.
3. Role components and onboarding before receive/send paths can be exercised.
4. Send pipeline before inline reply and retry UI.
5. Messages shell before conversation, actions and search.
6. Notifications after conversation routing exists.
7. Docs, licence and version before the release tag.
8. Instrumented tests need an emulator or the S25 FE; Android builds follow the
   repo's offload rules (CI first, `android-builder` when offered, local with
   approval).

## Open questions

None.
