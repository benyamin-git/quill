# Quill Messenger — Implementation Plan

**Status:** Final
**Date:** 2026-12-13
**Spec:** [2026-12-13-quill-messenger-design.md](../specs/2026-12-13-quill-messenger-design.md)
**Target:** Quill 0.3.0, package `com.benyamin.quill`, repo `~/dev/quill` → `github.com/benyamin-git/quill`

This plan argues from the approved spec. Every user-facing decision is in the
spec's decision log; the table below lists the implementation choices the spec
marked `assumed`. Each task is one commit-sized unit with exact files,
interfaces and a verification whose result is stated. Tasks run in the order
given; the dependency column is normative.

## Global constraints (verbatim from the spec)

- Package `com.benyamin.quill`; launcher label and wordmark **Quill**.
- Version `0.3.0`; `versionCode = major*10000 + minor*100 + patch` (so `300`);
  Gradle property `-PquillVersion`, default `0.3.0`; release artifacts
  `dist/Quill-v0.3.0.apk` and `Quill-v0.3.0.apk.sha256`.
- JDK 17, AGP 9.4.1, Kotlin 2.4.21, Gradle 9.6.0, Compose BOM 2026.09.00;
  single module, manual DI, no Room/Hilt.
- `compileSdk 37.2` (`compileSdk = 37`, `compileSdkMinor = 2`), `targetSdk 36`,
  `minSdk 36`.
- No `INTERNET` permission, no network code, no analytics, no crash reporting;
  enforced by the CI `aapt` check. No `WRITE_SMS`, no `CALL_PHONE`.
- Default SMS role: `ACTION_SENDTO` activity for `sms/smsto/mms/mmsto`,
  `SMS_DELIVER` receiver with `BROADCAST_SMS`, `WAP_PUSH_DELIVER` receiver with
  `BROADCAST_WAP_PUSH`, `RESPOND_VIA_MESSAGE` service with
  `SEND_RESPOND_VIA_MESSAGE`; requested with `RoleManager.ROLE_SMS`.
- MMS is unsupported: no download, no render, one-time notice only.
- The Telephony provider is the source of truth for threads, messages,
  timestamps and unread. Quill SQLite keeps parsed bank data and messenger
  settings only.
- UI: AMOLED `#000000`, accent `#7daeec`, positive `#6dd58c`, negative
  `#ffb4ab`; JetBrains Mono for Latin UI and numbers, Vazirmatn for Persian
  text; 12 px minimum UI text, 48 dp touch targets, 16 dp page padding,
  12 dp card radius. Focused direction, OLED only. Glass only on the Home
  balance and pinned code; every messenger surface is opaque.
- Licence GPL-3.0-only. QUIK is a behavioural reference, not copied source.
- Unit tests, lint, instrumented tests and a manual S25 FE pass must be green.
  CI stays build + unit + lint. 0.3.0 ships as a draft GitHub release.

## Plan-level decisions (assumed, flagged for review)

| # | Decision | Why |
| --- | --- | --- |
| P1 | Schema v2 adds `blocked_senders` and `thread_sims`; v3 drops `messages` and `MessageDao` only when Home reads the provider. | Avoid a commit where the Home feed's table is gone but its reader still compiles. |
| P2 | Provider reads use `Telephony.Threads.CONTENT_URI` plus `content://mms-sms/canonical-addresses`; messages page by reading at most `page * 200` rows newest-first. | One list query, one address query, no reliance on provider `LIMIT` support. |
| P3 | New code lives in `data/messaging/` and `ui/messages/`; receive/send classes stay in `sms/`. | Matches the existing package layout. |
| P4 | Message notifications reuse the `messages` channel, the existing RemoteViews card and `GROUP_QUILL`, adding a `RemoteInput` reply action. | Least new surface; keeps the approved notification design. |
| P5 | Search starts at one character with a 250 ms debounce; `%` and `_` are escaped in LIKE. | Short names and numbers; avoids a provider scan per keystroke. |
| P6 | Retry reuses the failed provider row; the row flips FAILED → OUTBOX → SENT/FAILED. | No duplicate rows, same thread position. |
| P7 | Home asks the provider for the newest 100 saved-contact messages. | Matches the existing feed cap with a bounded query. |
| P8 | Settings footer reads "Quill 0.3.0 · GPL-3.0 · No internet permission". | Surfaces version and licence without an About screen. |
| P9 | `RESPOND_VIA_MESSAGE` calls the same `SmsSender` and silently no-ops for blocked senders or a missing role; the MMS notice is once ever via a DataStore flag. | Role compliance without new UI. |

## Environment

```bash
export JAVA_HOME=/home/benyamin/Android/jdk-17
export ANDROID_HOME=/home/benyamin/Android/Sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"
```

SDK 37.2 and build-tools 36.0.0 are installed. Emulator `kumiho-api36`
(API 36) is started headless only for an approved test run:

```bash
$ANDROID_HOME/emulator/emulator -avd kumiho-api36 -no-snapshot -no-audio \
  -no-window -gpu swiftshader_indirect &
adb wait-for-device
```

Android builds and tests follow `AGENTS.md`: check an existing CI job first,
use `android-builder` only when the user says it is available, and run locally
only with explicit approval. Never run a bare `connectedDebugAndroidTest` while
the BRAVIA TV is attached; pin `ANDROID_SERIAL`. `local.properties` holds
`sdk.dir=/home/benyamin/Android/Sdk` and is never committed.

## Task map

| # | Task | Depends on |
| --- | --- | --- |
| 1 | Provider messaging layer and thread classifier | — |
| 2 | Universal OTP parser and ingestor wiring | — |
| 3 | Schema v2: blocked senders and thread SIMs | 1 |
| 4 | Role helper, permissions, onboarding guide, Settings row | 3 |
| 5 | Send pipeline, multipart, status, retry | 1, 3, 4 |
| 6 | Manifest role components, receive paths, respond service | 1, 2, 4, 5 |
| 7 | Messages tab shell: tabs, filters, list, search, FAB | 1, 3, 4 |
| 8 | Conversation screen: bubbles, paging, composer, SIM chip | 5, 6, 7 |
| 9 | Message and thread actions, blocking, deletion | 8 |
| 10 | New message screen, forward, `sms:` entry | 8, 9 |
| 11 | Notifications: reply, unknown switch, deep link, MMS notice | 6, 8, 10 |
| 12 | Home reads the provider; schema v3 drops `messages` | 1, 2 |
| 13 | Settings messenger section and GPL footer | 4, 11 |
| 14 | Docs, GPL-3.0 LICENSE, version 0.3.0 | 1–13 |
| 15 | Instrumented suite, CI check, manual device checklist | 1–14 |
| 16 | Release packaging and draft v0.3.0 | 15 |

---

### Task 1 — Provider messaging layer and thread classifier

**Files**
- Create `app/src/main/java/com/benyamin/quill/data/messaging/ThreadModels.kt`
- Create `app/src/main/java/com/benyamin/quill/data/messaging/MessagingStore.kt`
- Create `app/src/main/java/com/benyamin/quill/data/messaging/ProviderMessagingStore.kt`
- Create `app/src/main/java/com/benyamin/quill/data/messaging/ThreadClassifier.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/contacts/PhoneNumbers.kt` (expose `normalize`/`last10` for reuse)
- Create `app/src/test/java/com/benyamin/quill/data/messaging/ThreadClassifierTest.kt`

**Interfaces**
```kotlin
enum class ThreadFilter { ALL, CONTACTS, UNKNOWN, BLOCKED }
enum class ThreadKind { CONTACT, SERVICE, UNKNOWN }

data class ThreadSummary(
    val threadId: Long,
    val address: String,
    val displayName: String?,
    val snippet: String,
    val date: Long,
    val unread: Boolean,
    val blocked: Boolean,
    val kind: ThreadKind,
)

data class MessageRow(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,      // Telephony.Sms.MESSAGE_TYPE_*
    val read: Boolean,
    val status: Int,
)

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

fun interface BlockedLookup {
    suspend fun isBlocked(address: String): Boolean
}

object ThreadClassifier {
    fun kindOf(address: String, contactName: String?, isService: Boolean): ThreadKind
}
```

**Steps**
1. Query threads with `Telephony.Threads.CONTENT_URI`, filter `message_count > 0`, resolve `recipient_ids` through `content://mms-sms/canonical-addresses`.
2. Build summaries with `snippet`, `date`, `read`; mark `unread` from `read = 0`; apply the injected `BlockedLookup`.
3. Implement `threads(filter, query)`: SQL `LIKE` on body/snippet plus in-memory name/number matching; filter by kind and blocked flag.
4. Implement message paging, mark-read, unread count, delete thread/message, and address→thread lookup. Close every cursor in `use`.
5. `ThreadClassifier`: alphanumeric → `SERVICE`; numeric with a contact name → `CONTACT`; numeric without → `UNKNOWN`.
6. Default the store's `BlockedLookup` to `{ false }` until Task 3 wires the DAO-backed implementation.

**Verification**
```bash
./gradlew :app:testDebugUnitTest --tests "com.benyamin.quill.data.messaging.ThreadClassifierTest"
./gradlew :app:assembleDebug
```
Expected: classifier tests pass for `+98`/`0` prefixes, alphanumeric IDs, short codes; assemble succeeds.

**Commit:** `feat: add provider messaging layer`

---

### Task 2 — Universal OTP parser and ingestor wiring

**Files**
- Modify `app/src/main/java/com/benyamin/quill/sms/CodeParser.kt`
- Modify `app/src/main/java/com/benyamin/quill/sms/SmsIngestor.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/model/Models.kt` only if a display helper is needed; the stored `bankLabel` carries the source
- Modify `app/src/main/java/com/benyamin/quill/ui/components/CodeCard.kt`
- Modify `app/src/test/java/com/benyamin/quill/sms/CodeParserTest.kt`
- Modify `app/src/test/java/com/benyamin/quill/sms/SmsIngestorTest.kt`

**Interfaces**
```kotlin
object CodeParser {
    fun parse(body: String): CodeParse?   // extended; bank merchant/amount behaviour kept
}
```

**Steps**
1. Add English keywords and a bounded look-behind: nearest keyword within 40 characters before or after the standalone 4–8 digit run.
2. Keep bank templates first; a bank message keeps merchant and amount extraction.
3. In `SmsIngestor`, parse codes before the contact/ignored early returns; for any sender with a parsed code, derive a source label (contact name → sender ID → raw number), call `codes.replace(NewCode("otp:<normalized address>", label, ...))`, and notify when the code switch allows. Contact messages still follow their normal path.
4. Do not insert non-bank senders into `senders`; that registry stays bank-only.
5. `CodeCard` renders `bankLabel` as its source line; merchant · amount only when present.

**Verification**
```bash
./gradlew :app:testDebugUnitTest --tests "com.benyamin.quill.sms.CodeParserTest" \
  --tests "com.benyamin.quill.sms.SmsIngestorTest"
```
Expected: new fixtures pass — Persian and English keyword before/after, leading zeros, 3/9-digit and amount/date negatives; bank fixture outputs unchanged.

**Commit:** `feat: recognize codes from any sender`

---

### Task 3 — Schema v2: blocked senders and thread SIMs

**Files**
- Modify `app/src/main/java/com/benyamin/quill/data/db/QuillDatabase.kt`
- Create `app/src/main/java/com/benyamin/quill/data/db/BlockedSenderDao.kt`
- Create `app/src/main/java/com/benyamin/quill/data/db/ThreadSimDao.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/store/Stores.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/QuillRepository.kt`
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/data/db/QuillDatabaseTest.kt`
- Create `app/src/test/java/com/benyamin/quill/data/contacts/AddressKeyTest.kt`

**Interfaces**
```kotlin
interface BlockedSenderStore {
    suspend fun isBlocked(address: String): Boolean
    suspend fun block(address: String, label: String?)
    suspend fun unblock(address: String)
    suspend fun list(): List<BlockedSender>
    suspend fun count(): Int
}

interface ThreadSimStore {
    suspend fun subId(threadId: Long): Int?
    suspend fun remember(threadId: Long, subId: Int)
    suspend fun forget(threadId: Long)
}

object AddressKey {
    fun of(address: String): String  // last10 for numbers, lowercased trimmed text otherwise
}
```

**Steps**
1. Bump `QuillDatabase` to version 2; `onUpgrade(1, 2)` creates both tables without touching bank tables.
2. Add DAOs and repository/store wiring; `block` upserts by `address_norm`.
3. Remove nothing from the schema yet; `messages` stays until Task 12.
4. Extend the instrumented DB test: v1→v2 keeps rows, creates tables, blocked upsert is idempotent.

**Verification**
```bash
./gradlew :app:testDebugUnitTest --tests "com.benyamin.quill.data.contacts.AddressKeyTest"
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.data.db.QuillDatabaseTest
```
Expected: address keys collapse `+98`, `0` and bare forms; migration test passes.

**Commit:** `feat: add blocked senders and thread SIM storage`

---

### Task 4 — Role helper, permissions, guide, Settings row

**Files**
- Create `app/src/main/java/com/benyamin/quill/sms/SmsRole.kt`
- Modify `app/src/main/java/com/benyamin/quill/permissions/PermissionStatus.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/guide/GuideScreen.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/settings/SettingsScreen.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/settings/SettingsViewModel.kt`
- Modify `app/src/main/java/com/benyamin/quill/MainActivity.kt`
- Modify `app/src/main/AndroidManifest.xml`
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/ui/guide/GuideScreenTest.kt`
- Create `app/src/test/java/com/benyamin/quill/permissions/PermissionStatusTest.kt`

**Interfaces**
```kotlin
class SmsRole(private val context: Context) {
    fun isHeld(): Boolean
    fun requestIntent(): Intent?
    fun openDefaultApps(): Intent
}

data class PermissionStatus(
    val defaultSms: Boolean,
    val sms: Boolean,
    val notifications: Boolean,
    val contacts: Boolean,
    val battery: Boolean,
) { val ready: Boolean }
```

**Steps**
1. Add the default-app status first in the guide; `Continue anyway` remains.
2. Settings row: not held → request role; held → "Active" and open system default-apps.
3. Recompute status in `onResume`; expose `readOnly = !defaultSms` to the app state.
4. Declare `SEND_SMS` and `READ_PHONE_STATE` and request them in the SMS permission step.

**Verification**
```bash
./gradlew :app:testDebugUnitTest --tests "com.benyamin.quill.permissions.PermissionStatusTest"
./gradlew :app:assembleDebug
```
Expected: status combinations compute `ready`; guide test shows five rows in order; assemble succeeds.

**Commit:** `feat: gate the messenger on the default SMS role`

---

### Task 5 — Send pipeline, multipart, status, retry

**Files**
- Create `app/src/main/java/com/benyamin/quill/sms/SmsText.kt`
- Create `app/src/main/java/com/benyamin/quill/sms/SmsSender.kt`
- Create `app/src/main/java/com/benyamin/quill/sms/SendStatusReceiver.kt`
- Modify `app/src/main/AndroidManifest.xml` (status receiver, unexported)
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Create `app/src/test/java/com/benyamin/quill/sms/SmsTextTest.kt`

**Interfaces**
```kotlin
object SmsText {
    fun parts(text: String): Int
    fun encoding(text: String): SmsEncoding  // GSM7 | UCS2
    fun counter(text: String): SmsCounter    // used, limit, parts, show
}

class SmsSender(
    private val context: Context,
    private val messaging: MessagingStore,
    private val blocked: BlockedSenderStore,
    private val sims: ThreadSimStore,
    private val role: SmsRole,
) {
    suspend fun send(address: String, body: String, threadId: Long? = null): Result<Long>
    suspend fun retry(messageId: Long, address: String, body: String, threadId: Long): Result<Unit>
    suspend fun delete(messageId: Long)
}
```

**Steps**
1. Implement GSM-7 detection and 160/153, 70/67 part arithmetic; `show` only when `parts > 1`.
2. Implement the OUTBOX → send → SENT/FAILED flow, subscription resolution (`thread_sims` → default SMS sub), and `createForSubscriptionId`.
3. Aggregate per-part results in `SendStatusReceiver`; mark failure on the first error.
4. Retry flips the row to OUTBOX and resends the full text.
5. Reject blank text, blocked addresses, and a missing role with a typed failure.

**Verification**
```bash
./gradlew :app:testDebugUnitTest --tests "com.benyamin.quill.sms.SmsTextTest"
./gradlew :app:assembleDebug
```
Expected: counters match 160/153 and 70/67; assemble succeeds with the unexported status receiver declared.

**Commit:** `feat: send SMS with provider status rows`

---

### Task 6 — Manifest role components, receive paths, respond service

**Files**
- Modify `app/src/main/AndroidManifest.xml`
- Create `app/src/main/java/com/benyamin/quill/sms/SmsDeliverReceiver.kt`
- Create `app/src/main/java/com/benyamin/quill/sms/ProviderWriter.kt`
- Create `app/src/main/java/com/benyamin/quill/sms/MmsReceiver.kt`
- Create `app/src/main/java/com/benyamin/quill/sms/RespondViaMessageService.kt`
- Modify `app/src/main/java/com/benyamin/quill/sms/SmsReceiver.kt`
- Modify `app/src/main/java/com/benyamin/quill/MainActivity.kt`
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/sms/RoleEligibilityTest.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/sms/SmsSenderTest.kt`

**Interfaces**
```kotlin
class ProviderWriter(private val resolver: ContentResolver) {
    suspend fun insertInbox(address: String, body: String, date: Long, subId: Int?, read: Boolean): Long
}

class SmsDeliverReceiver : BroadcastReceiver()  // role-gated, provider write, ingest, notify
class MmsReceiver : BroadcastReceiver()         // one-time notice only
class RespondViaMessageService : Service()      // SmsSender, blocked/role no-op
```

**Steps**
1. Add the four role components with the exact actions, schemes and permissions.
2. `SMS_DELIVER`: join multipart PDUs, write the Inbox row, run `SmsIngestor`, notify once.
3. Gate `SMS_RECEIVED` ingestion on `!SmsRole.isHeld()`; keep `raw_hash` dedupe.
4. `MainActivity` handles `ACTION_SENDTO` with `sms:`, `smsto:`, `mms:`, `mmsto:`; parse number and optional `body` extra.
5. MMS receiver checks the MIME type, posts the once-ever notice, and never downloads.
6. `RespondViaMessageService` extracts the number from the data URI and `EXTRA_TEXT`, then calls `SmsSender`.

**Verification**
```bash
./gradlew :app:assembleDebug
aapt dump xmltree app/build/outputs/apk/debug/app-debug.apk AndroidManifest.xml | \
  grep -E "SMS_DELIVER|WAP_PUSH_DELIVER|RESPOND_VIA_MESSAGE|android.intent.action.SENDTO"
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.sms.RoleEligibilityTest
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.sms.SmsSenderTest
```
Expected: all four components present with permissions; eligibility test resolves each intent; the provider row goes OUTBOX → SENT for a self-send and a forced failure leaves a FAILED row that retry moves back; no `INTERNET` in the `aapt dump permissions` output.

**Commit:** `feat: declare default SMS role components`

---

### Task 7 — Messages tab shell

**Files**
- Create `app/src/main/java/com/benyamin/quill/ui/messages/MessagesScreen.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/MessagesUiState.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/MessagesViewModel.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/ThreadRow.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/FilterChips.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/QuillApp.kt`
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/ui/messages/MessagesScreenTest.kt`

**Interfaces**
```kotlin
data class MessagesUiState(
    val filter: ThreadFilter,
    val query: String,
    val threads: List<ThreadSummary>,
    val counts: Map<ThreadFilter, Int>,
    val searching: Boolean,
    val loading: Boolean,
)

sealed interface MessagesEvent { RequestRole; OpenThread(Long); NewMessage; ClearSearch }
```

**Steps**
1. Add the bottom bar (Home, Messages, Settings) and the Messages route; keep Home/Settings destinations.
2. Build the top bar with expandable search, filter chips with counts, 64 dp rows, unread badge/dot, muted icon, empty and no-match states, FAB.
3. 6 px unread dot on the Messages tab when `unreadCount > 0` and the tab is inactive.
4. Search debounce 250 ms; clear action; no-match copy echoes the query.

**Verification**
```bash
./gradlew :app:assembleDebug
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.messages.MessagesScreenTest
```
Expected: chips switch filters, counts match fixtures, empty/no-match render, tab dot shows only with unread.

**Commit:** `feat: add the messages tab`

---

### Task 8 — Conversation screen

**Files**
- Create `app/src/main/java/com/benyamin/quill/ui/messages/ConversationScreen.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/ConversationViewModel.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/Bubble.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/Composer.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/SimPickerSheet.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/QuillApp.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/ui/messages/ConversationScreenTest.kt`

**Interfaces**
```kotlin
data class ConversationUiState(
    val threadId: Long,
    val address: String,
    val title: String,
    val messages: List<MessageRow>,
    val page: Int,
    val canLoadEarlier: Boolean,
    val draft: String,
    val readOnly: Boolean,
    val blocked: Boolean,
    val subs: List<SimChoice>,
    val selectedSubId: Int?,
)
```

**Steps**
1. Header: back, avatar, name, "SMS", call and overflow; blocked threads show a disabled composer and no call.
2. Day-grouped bubbles: incoming `surface-3` + hairline, outgoing `primary`, failed outlined in `loss` with tap-to-retry.
3. OTP bubble: 32 px code in the accent, Copy code chip with `EXTRA_IS_SENSITIVE`.
4. Composer: hint, send, SIM chip only with multiple subs, counter past one part.
5. Mark read on open and when a new message arrives while open; load earlier by page; scroll to newest on open.

**Verification**
```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.messages.ConversationScreenTest
```
Expected: bubbles and OTP fixtures render, long text wraps, failed bubble retries, counter appears only past 160/70, SIM chip absent with one sub.

**Commit:** `feat: add the conversation screen`

---

### Task 9 — Message and thread actions, blocking, deletion

**Files**
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/MessageActionsSheet.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/ThreadActionsSheet.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/components/DeleteDialog.kt`
- Modify `MessagesScreen.kt`, `ConversationScreen.kt`, their view models
- Create `app/src/androidTest/java/com/benyamin/quill/ui/messages/ActionsTest.kt`

**Steps**
1. Long-press a bubble opens Copy text, Forward, Delete message; delete removes the provider row without confirmation.
2. Thread overflow opens Call (`ACTION_DIAL`), Block sender, Delete conversation; delete asks for confirmation with a `loss` label.
3. Inline Block/Delete on Unknown rows; Unblock on Blocked rows.
4. Blocking writes `blocked_senders`, cancels that sender's notification, and refreshes filters/counts.
5. Blocked threads cannot send, call, or reply; the composer is disabled with an explanation.

**Verification**
```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.messages.ActionsTest
```
Expected: block moves the thread to Blocked, notification is gone, unblock restores it; delete confirmation removes the thread; message delete removes one row.

**Commit:** `feat: add message and thread actions`

---

### Task 10 — New message screen, forward, `sms:` entry

**Files**
- Create `app/src/main/java/com/benyamin/quill/ui/messages/NewMessageScreen.kt`
- Create `app/src/main/java/com/benyamin/quill/ui/messages/NewMessageViewModel.kt`
- Modify `MainActivity.kt` (SENDTO extras → route)
- Modify `ui/QuillApp.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/ui/messages/NewMessageScreenTest.kt`

**Steps**
1. Back, To field, contact suggestions sorted by name, typed number starts a thread on send.
2. Forward: open New message with the body prefilled and To focused; sending goes through `SmsSender`.
3. `sms:`/`smsto:` link opens the existing thread, else New message; body parameter prefills.
4. Empty contact permission state explains why suggestions are missing.

**Verification**
```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.messages.NewMessageScreenTest
```
Expected: suggestion selection fills To; typed number opens a thread after send; forward prefill and `sms:` body extra are visible.

**Commit:** `feat: add new message and link entry`

---

### Task 11 — Notifications: reply, unknown switch, deep link, MMS notice

**Files**
- Modify `app/src/main/java/com/benyamin/quill/notify/AndroidNotifier.kt`
- Modify `app/src/main/java/com/benyamin/quill/notify/Notifier.kt`
- Create `app/src/main/java/com/benyamin/quill/notify/MessageReplyReceiver.kt`
- Modify `app/src/main/AndroidManifest.xml`
- Modify `app/src/main/java/com/benyamin/quill/data/prefs/SettingsStore.kt`
- Modify `app/src/main/java/com/benyamin/quill/sms/MmsReceiver.kt`
- Modify `app/src/main/java/com/benyamin/quill/MainActivity.kt`
- Modify `app/src/test/java/com/benyamin/quill/notify/NotificationIdsTest.kt` if ids change (they should not)
- Create `app/src/androidTest/java/com/benyamin/quill/notify/MessageNotificationTest.kt`

**Interfaces**
```kotlin
private val NotifyUnknown = booleanPreferencesKey("notify_unknown")   // default false
private val MmsNoticeShown = booleanPreferencesKey("mms_notice_shown") // default false
```

**Steps**
1. Keep one card per address, replacing the previous; title is name/service/number.
2. Add a Direct Reply `RemoteInput`; `MessageReplyReceiver` sends through `SmsSender`, honouring block and role.
3. Tap `PendingIntent` carries `EXTRA_THREAD_ID`; `MainActivity` routes to the conversation.
4. Suppress numeric unknown senders when `notify_unknown` is false; never suppress codes.
5. MMS notice once ever; no notification for blocked senders.

**Verification**
```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.notify.MessageNotificationTest
```
Expected: a known sender posts one card; a second message replaces it; reply sends and updates the thread; unknown is silent by default; blocked posts nothing; MMS notice posts once.

**Commit:** `feat: add reply and unknown-sender notifications`

---

### Task 12 — Home reads the provider; schema v3 drops `messages`

**Files**
- Modify `app/src/main/java/com/benyamin/quill/ui/main/MainViewModel.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/main/MainScreen.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/main/MainUiState.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/QuillRepository.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/db/QuillDatabase.kt` (version 3)
- Delete `app/src/main/java/com/benyamin/quill/data/db/MessageDao.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/store/Stores.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/model/Models.kt`
- Modify `app/src/main/java/com/benyamin/quill/sms/SmsIngestor.kt`
- Modify `app/src/main/java/com/benyamin/quill/backfill/Backfiller.kt`
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Modify `app/src/test/java/com/benyamin/quill/sms/SmsIngestorTest.kt`
- Modify `app/src/test/java/com/benyamin/quill/sms/FakeStores.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/ui/MainScreenTest.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/data/db/QuillDatabaseTest.kt`

**Steps**
1. Home message feed: query the provider for saved contacts only, newest 100; keep the three-card rule and Show more/less unchanged.
2. Keep the balance and code cards visually identical; code source line already comes from Task 2.
3. `onUpgrade(2, 3)` drops `messages`; remove `MessageDao`, `MessageStore`, `ContactMessage`, `NewMessage`.
4. Update `SmsIngestor` and `Backfiller` so contact messages are no longer persisted; bank/code parsing and the two backfill flags keep working.
5. Update `QuillDatabaseTest`: v1→v3 end state has no `messages`, bank rows intact.

**Verification**
```bash
./gradlew :app:testDebugUnitTest
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.MainScreenTest
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.data.db.QuillDatabaseTest
```
Expected: Home feed shows provider contact messages, bank data survives v1→v3, no `messages` table.

**Commit:** `refactor: read the home feed from the provider`

---

### Task 13 — Settings messenger section and GPL footer

**Files**
- Modify `app/src/main/java/com/benyamin/quill/ui/settings/SettingsScreen.kt`
- Modify `app/src/main/java/com/benyamin/quill/ui/settings/SettingsViewModel.kt`
- Modify `app/src/main/java/com/benyamin/quill/data/prefs/SettingsStore.kt` (unknown toggle)
- Modify `app/src/main/java/com/benyamin/quill/data/QuillRepository.kt` (remove `clearHistory`)
- Modify `app/src/main/java/com/benyamin/quill/AppContainer.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/ui/settings/SettingsScreenTest.kt`

**Steps**
1. Messaging section above Bank SMS: default-app row, message master switch, unknown-sender sub-switch (off), unknown count, blocked count.
2. Counts tap through to Messages with the matching filter.
3. Keep the existing bank sender, code/balance switches and add-sender rows; remove the Data / Clear history row and its `clearHistory()` path.
4. Footer: `Quill 0.3.0 · GPL-3.0 · No internet permission`.

**Verification**
```bash
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.benyamin.quill.ui.settings.SettingsScreenTest
```
Expected: toggles persist, unknown default is off, counts open the right filter, no Clear history row, footer text matches.

**Commit:** `feat: add messenger settings`

---

### Task 14 — Docs, GPL-3.0 LICENSE, version 0.3.0

**Files**
- Create `LICENSE` (GPL-3.0 full text)
- Modify `README.md`
- Modify `AGENTS.md`
- Modify `docs/superpowers/specs/2026-12-02-quill-design.md` (superseded annotations only)
- Modify `app/build.gradle.kts` (default `quillVersion` 0.3.0)
- Modify `docs/mockups/decisions.md` only if a typo is found; messenger decisions are already committed

**Steps**
1. Add the GPL-3.0 text and set the README licence section to GPL-3.0-only.
2. Rewrite README: dashboard + messenger, role, permissions, build, privacy, screenshots, release artifacts.
3. Rewrite AGENTS: architecture, role components, provider reads, send path, schema, notifications, gotchas, licence; remove the read-only claims.
4. Annotate D9/D10 and the read-only lines in the 2026-12-02 spec as superseded by this spec, without deleting history.
5. Change the default Gradle version to 0.3.0 so `assembleDebug` reports the right version without a property.

**Verification**
```bash
grep -n "GPL-3.0" LICENSE README.md AGENTS.md | head
./gradlew :app:assembleDebug
aapt dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E "versionName|versionCode"
```
Expected: licence and docs mention GPL-3.0-only; APK reports `versionName='0.3.0'` and `versionCode='300'`.

**Commit:** `docs: document the messenger and GPL licence`

---

### Task 15 — Instrumented suite, CI check, manual device checklist

**Files**
- Modify `app/src/androidTest/java/com/benyamin/quill/data/db/QuillDatabaseTest.kt`
- Create `app/src/androidTest/java/com/benyamin/quill/data/messaging/MessagingStoreTest.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/sms/SmsSenderTest.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/ui/messages/MessagesScreenTest.kt`
- Modify `app/src/androidTest/java/com/benyamin/quill/ui/messages/ConversationScreenTest.kt`
- Modify `.github/workflows/ci.yml` only if a test task is missing (unit, lint and APK check already exist)

**Steps**
1. Provider test: insert, read, mark read, delete, search, paging, blocked filtering.
2. Role test: all four components resolve; `RoleManager.isRoleAvailable(ROLE_SMS)` is true.
3. Send test: self-send on the emulator, multipart row, failed retry.
4. Compose tests: filters, empty/no-match, bubble states, OTP copy, settings.
5. Manual checklist on the S25 FE: grant role, receive a real SMS, reply from the shade, send short/long, block/unblock, search Persian and English, restart and confirm persistence.

**Verification**
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
aapt dump permissions app/build/outputs/apk/debug/app-debug.apk
```
Expected: all tests pass, lint has no new errors, the permission dump has no `INTERNET`.

**Commit:** `test: cover messenger provider and UI paths`

---

### Task 16 — Release packaging and draft v0.3.0

**Files**
- No source files; uses `.github/workflows/release.yml` and `dist/`

**Steps**
1. Run the release preflight: clean tree, tag target on `main`, signing files present, `gh secret list`.
2. Build locally only with approval; otherwise push the tag and let CI build on `android-builder`/Actions.
3. Create and push tag `v0.3.0` (requires explicit approval for the push).
4. Confirm the draft release has `Quill-v0.3.0.apk` and `Quill-v0.3.0.apk.sha256`; publish stays manual.

**Verification**
```bash
gh run list --workflow=release.yml --limit 3
gh release view v0.3.0 --json isDraft,assets
```
Expected: a draft release named `v0.3.0` with both versioned assets; neither asset is renamed by hand.

**Commit:** none (tag only; no source changes)

---

## Risks + rollback

| Risk | Mitigation |
| --- | --- |
| Samsung provider queries differ from the emulator | S25 FE manual pass before tagging; `ProviderMessagingStore` centralises every query so a fallback is one class |
| Role dialog refused/revoked | Read-only mode, guide bypass, Settings row; no send path runs without the role |
| Duplicate SMS processing | Role-gated `SMS_RECEIVED`, `raw_hash` dedupe, instrumented ingest test |
| Multipart send partly fails | FAILED row, whole-text retry, no half-sent SENT state |
| Direct reply not renderable in custom RemoteViews | Instrumented notification test; fallback is tap-to-open |
| Data loss on upgrade | v1→v3 test preserves senders/balances/codes/charges; `messages` is intentionally dropped because the provider holds SMS |
| Long thread memory | 200-row pages, cursors closed per page |
| GPL relicence objection | Sole copyright holder; README records the change; QUIK behaviour reimplemented, not copied |
| Release regression | Draft release, manual publish; default SMS app can be switched back and 0.2.x reinstalled |

Rollback: revert app to 0.2.0 and re-select the previous default SMS app. Schema
v3 has no downgrade path; restoring 0.2.0 requires clearing app data. The
provider keeps all messages.

## Dependencies / ordering

- Task 1 before Tasks 3, 5, 6, 7, 8, 12.
- Task 2 before Task 6 and Task 12.
- Task 3 before Tasks 4, 5, 6, 7, 9, 13.
- Task 4 before Tasks 5 and 6.
- Task 6 before Task 8; Task 7 before Task 8.
- Tasks 9 and 10 after Task 8.
- Task 11 after Tasks 6 and 8.
- Task 12 after Tasks 1 and 2.
- Task 13 after Tasks 4 and 11; Task 14 after Tasks 1–13.
- Task 15 before Task 16.
- Android builds obey the offload rule in `AGENTS.md`; instrumented tests run
  only with an approved emulator or on the S25 FE.

## Open questions

None.

## Self-review

- **Spec coverage:** every success criterion maps to a task — role (4, 6),
  provider ingest (1, 6), send (5), filters/blocking (7, 9), OTP (2, 12),
  search (7), notifications (11), Home (12), migration (3, 12), docs/licence
  (14), tests (15), release (16).
- **Names:** `MessagingStore`, `ThreadSummary`, `MessageRow`, `SmsSender`,
  `SmsText`, `SmsRole`, `BlockedSenderStore`, `ThreadSimStore`, `AddressKey`
  are used consistently across tasks.
- **Verification:** every task has an exact command and expected result; no
  task says "test it".
- **Zero open items:** the spec's decision log has no `open` rows; the nine
  `assumed` rows (D34–D42) are listed in the plan-level table and reported at
  hand-off.
