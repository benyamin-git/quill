# Quill UI fixes (#19–#25) — Implementation Plan

**Spec:** [2026-12-14-quill-ui-fixes-design.md](../specs/2026-12-14-quill-ui-fixes-design.md)
**Date:** 2026-12-14

## Global constraints

- Package `com.benyamin.quill`; single Android module; manual DI through
  `AppContainer`; no Room, Hilt, Retrofit, network library, or new dependency
  for product code.
- JDK 17, AGP 9.4.1, Kotlin 2.4.21, Gradle 9.6.0, Compose BOM 2026.09.00,
  `compileSdk 37.2`, `targetSdk 36`, `minSdk 36`.
- Never add `INTERNET`, `WRITE_SMS`, or `CALL_PHONE`. The CI APK permission
  check must stay green.
- Home: 286dp message cap, real ~32dp alpha fade, no page scroll, no chevrons,
  2% static grain, 84% bank strip at 2+ banks.
- Guide: “Five things to set up.” / “Reads messages here. Nothing is uploaded.”,
  10dp card padding, 8dp gaps, no scroll at default type.
- Settings order: BANK SENDERS, NOTIFICATIONS (Codes, Balance, Message
  notifications, Notify unknown senders), APP; footer last in scroll content.
- `PhoneNumbers.lookupKey`: last ten digits, else digits-only if any, else null.
- Selection: ViewModel-owned, primary-filled rows, bar actions with Block only
  for all-unknown/all-unblocked selection, count-aware delete copy.
- Version 0.4.0 / versionCode 400; no tag or release.
- Verification follows the global offload rules: CI first; local Android builds
  or connected tests only with explicit approval and a memory preflight.

## Task 1 — Home cap, bank strip, and grain (#24, #25)

**Files**
- `app/src/main/java/com/benyamin/quill/ui/main/MainScreen.kt`
- `app/src/main/java/com/benyamin/quill/ui/components/QuietField.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/MainScreenTest.kt`

**Changes**
1. `MainScreen` drops `rememberScrollState`, `verticalScroll`,
   `rememberCoroutineScope`, `visible`, `expanded`, the chevron branch, and
   their imports. The root stays `QuietField` + fixed column.
2. Content column: no horizontal padding; 6dp top spacer, balance area,
   `SectionHead("MESSAGES", state.messageCount)`, capped message area, 16dp
   bottom spacer. The section head and capped area carry 16dp horizontal
   padding; the code-card block stays outside, fixed at the bottom.
3. Balance area: one bank renders the existing full-width `BalanceCard` inside
   16dp horizontal padding. Two or more render a full-bleed `LazyRow` with
   `contentPadding = PaddingValues(horizontal = 16.dp)`, 8dp spacing,
   `rememberSnapFlingBehavior`, and each card `width = 84%` of the usable width
   (screen width minus 32dp). Use the existing `BalanceCard` and its history
   callback for every bank.
4. Capped message area: a private composable in `MainScreen.kt` using
   `Modifier.weight(1f, fill = false).heightIn(max = 286.dp).clipToBounds()`
   with test tag `home-message-cap`. Measure parent and content heights with
   `onSizeChanged`; when content is taller, apply
   `graphicsLayer { compositingStrategy = Offscreen }` and `drawWithContent`
   with a `Brush.verticalGradient` from opaque to transparent over the last
   32dp, `BlendMode.DstIn`. When content fits, draw no mask. Render all messages
   in a `Column` with 8dp spacing; keep `MessageCard`'s 3-line clamp unchanged.
5. Empty state keeps the existing “No messages yet” text; no chevron anywhere.
6. `QuietField`: after the two radial draws, tile a deterministic 128×128
   monochrome noise bitmap through an Android `BitmapShader`
   (`TileMode.REPEAT`) with alpha 0.02. Generate the bitmap once with
   `remember`; do not animate, re-seed per frame, or add an asset.
7. Update `MainScreenTest`: remove Show more/Show fewer tests; assert the cap
   tag exists, no “Show more messages”/“Show fewer messages” nodes exist,
   message 4 is not displayed when 8 are supplied, the code card stays
   displayed, one bank renders full width, and two banks both exist. Keep the
   privacy-line, code-source, copy, and empty-state tests.

**Verification**
- `git diff --check`.
- CI `check`: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
- CI `connected`: `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest`.
- Device screenshot with an overflowing feed: the last ~32dp of the cap fades
  smoothly; it is not a hard cut. Screenshot Home at 200% font: no page scroll,
  code card visible, fewer cards shown.
- Screenshot the two-bank strip: first card 84% wide, next card peeks, swipe
  snaps.

**Commit:** `feat: cap home feed and add backdrop grain`

## Task 2 — Permission guide fits (#23)

**Files**
- `app/src/main/java/com/benyamin/quill/ui/guide/GuideScreen.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/guide/GuideScreenTest.kt`

**Changes**
1. Replace the title with “Five things to set up.” at 24sp, lineHeight 31.2sp,
   keeping the existing top padding. It must lay out on one line at 411dp.
2. Replace the intro with “Reads messages here. Nothing is uploaded.” at 14sp,
   lineHeight 21sp, one line.
3. `GuideScreen` card list gap: `Arrangement.spacedBy(8.dp)`.
4. `GuideCard` padding: `padding(10.dp)`. Keep icon, title, description,
   action-button sizes and all five description strings unchanged.
5. Keep the fixed header and footer and the `verticalScroll` fallback.

**Verification**
- `git diff --check`.
- CI `check` and `connected` commands as in Task 1.
- `GuideScreenTest`: all five `guide-item` rows are `assertIsDisplayed` without
  `performScrollTo`, and “Continue anyway” is displayed. Keep the back-arrow,
  readiness, and granted-state tests.
- Device screenshot at default type: all five cards and the Continue block are
  visible with no scrollbar/overscroll. Screenshot at 200%: scrolling is allowed
  and no card text is truncated.

**Commit:** `feat: fit the permission guide on one screen`

## Task 3 — Settings cleanup and footer (#22, #21)

**Files**
- `app/src/main/java/com/benyamin/quill/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/benyamin/quill/ui/settings/SettingsViewModel.kt`
- `app/src/main/java/com/benyamin/quill/ui/QuillApp.kt`
- `app/src/main/java/com/benyamin/quill/data/QuillRepository.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/settings/SettingsScreenTest.kt`

**Changes**
1. `SettingsScreen` parameters become: `senders`, `status`,
   `codeNotifications`, `balanceNotifications`, `messageNotifications`,
   `notifyUnknown`, `onAddSender`, `onRemoveSender`, `onToggleCodes`,
   `onToggleBalance`, `onToggleMessages`, `onToggleUnknown`, `onOpenGuide`.
   Remove `unknownCount`, `blockedCount`, `onOpenFilter`, `onDefaultSms`, and
   the `ThreadFilter` import.
2. Delete the entire MESSAGING block and its header. BANK SENDERS becomes the
   first section. NOTIFICATIONS becomes: Codes, Balance, Message notifications,
   Notify unknown senders, with the existing divider/row components.
3. Move `SettingsFooter()` inside the scrolling `Column`, after the APP group
   and a 16dp spacer. Remove the footer's horizontal padding (the scroll column
   supplies 16dp); keep top 24dp/bottom 16dp and the centered dynamic
   `Quill <BuildConfig.VERSION_NAME> · GPL-3.0 · No internet permission` text.
   Do not pin or stretch it.
4. `SettingsUiState` drops `unknownCount` and `blockedCount`.
   `SettingsViewModel` drops the `MessagingStore` field/constructor/factory
   argument and the count reads; `load()` reads only senders.
5. Delete `QuillRepository.blockedCount()` because no caller remains.
6. `QuillApp`: drop the removed `SettingsScreen` arguments and the
   `container.messaging` argument from `SettingsViewModel.Factory`. Keep
   `onDefaultSms` for the Messages role prompt and New message flow.
7. Rewrite `SettingsScreenTest`:
   - “MESSAGING”, “Default SMS app”, “Unknown senders”, and “Blocked senders”
     do not exist.
   - Codes, Balance, Message notifications, and Notify unknown senders exist in
     NOTIFICATIONS.
   - Footer requires `performScrollTo()` and is displayed; the old pinned
     behavior is not asserted.
   - Keep add-sender duplicate/validation and switch-toggle tests.

**Verification**
- `git diff --check`.
- CI `check` and `connected` commands as in Task 1.
- `SettingsScreenTest` green in the connected job.
- Device screenshot at the top: footer not visible. Scroll to the end: footer
  is the last content, below APP, not an overlay.

**Commit:** `refactor: simplify settings and unstick its footer`

## Task 4 — Short numbers as contacts (#20)

**Files**
- `app/src/main/java/com/benyamin/quill/data/contacts/PhoneNumbers.kt`
- `app/src/main/java/com/benyamin/quill/data/contacts/ContactDirectory.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/ConversationScreen.kt`
- `app/src/test/java/com/benyamin/quill/data/contacts/PhoneNumbersTest.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/messages/ActionsTest.kt`

**Interfaces**
- `PhoneNumbers.lookupKey(raw: String): String?` returns `last10(raw)` when
  non-null, else `raw.filter { it in '0'..'9' }.ifEmpty { null }`.
- `ContactDirectory.nameFor(address)` and `refresh()` use `lookupKey`.
  `PhoneNumbers.normalize` and `BlockedSenderStore` keys are unchanged.
- `ConversationScreen` gate:
  `addToContacts = !state.isContact && PhoneNumbers.lookupKey(state.address) != null`.

**Changes**
1. Add `lookupKey` with a doc comment explaining the short-code fallback.
2. Update `ContactDirectory.nameFor` and the contact cache builder to use
   `lookupKey`; skip null keys.
3. Update the ConversationScreen gate.
4. `PhoneNumbersTest`: keep the `last10` cases; add `lookupKey` cases for
   `+98 912 123 4567` → `9121234567`, `3000 1234` → `30001234`,
   `9830` → `9830`, `SNAPP` → null, and `""` → null.
5. `ActionsTest`: extend the conversation-state helper with an `address`
   parameter and add a test where `address = "3000 1234"`, `isContact = false`,
   the thread sheet opens, and `THREAD_ACTION_ADD_CONTACT` is displayed and
   returns `"3000 1234"`. Keep the saved-contact hidden test.

**Verification**
- `git diff --check`.
- `./gradlew :app:testDebugUnitTest` via CI `check` (PhoneNumbersTest).
- CI `connected`: ActionsTest short-number test.
- Manual: save `3000 1234` as a contact, receive a message from it, and confirm
  the thread title shows the saved name and the action disappears.

**Commit:** `fix: accept short numbers as contacts`

## Task 5 — Selection and mark read/unread (#19)

**Files**
- `app/src/main/java/com/benyamin/quill/data/messaging/MessagingStore.kt`
- `app/src/main/java/com/benyamin/quill/data/messaging/ProviderMessagingStore.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/MessagesUiState.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/MessagesViewModel.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/MessagesScreen.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/components/ThreadRow.kt`
- `app/src/main/java/com/benyamin/quill/ui/messages/components/DeleteDialog.kt`
- `app/src/main/java/com/benyamin/quill/ui/QuillApp.kt`
- `app/src/main/res/drawable/ic_mark_read.xml`
- `app/src/main/res/drawable/ic_mark_unread.xml`
- `app/src/main/res/drawable/ic_check_all.xml`
- `app/src/androidTest/java/com/benyamin/quill/data/messaging/MessagingStoreTest.kt`
- `app/src/androidTest/java/com/benyamin/quill/sms/SmsSenderTest.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/messages/MessagesScreenTest.kt`
- `app/src/androidTest/java/com/benyamin/quill/ui/messages/ActionsTest.kt`

**Interfaces**
- `MessagingStore.markUnread(threadId: Long)`.
- `MessagesUiState` adds `selecting: Boolean = false` and
  `selected: Set<Long> = emptySet()`.
- `MessagesViewModel` adds:
  `enterSelection(threadId: Long? = null)`, `toggleSelection(threadId: Long)`,
  `selectAllVisible()`, `exitSelection()`, `markSelectedRead()`,
  `markSelectedUnread()`, `blockSelected()`, `deleteSelected()`,
  `markAllRead()`.
- `MessagesScreen` adds callbacks with default no-op values:
  `onMarkAllRead`, `onEnterSelection: (Long?) -> Unit`, `onToggleSelection`,
  `onSelectAll`, `onExitSelection`, `onMarkSelectedRead`,
  `onMarkSelectedUnread`, `onBlockSelected`, `onDeleteSelected`.
- `ThreadRow` adds `selecting: Boolean = false`, `selected: Boolean = false`,
  `onLongPress: (() -> Unit)? = null`.
- `DeleteDialog` adds `count: Int = 1`; 1 keeps the existing title/body, 2+
  uses “Delete N conversations?” and “This removes every message in these
  conversations from this phone. Blocked senders stay blocked.”

**Changes**
1. Provider: implement `markUnread`. Query `Telephony.Sms.CONTENT_URI` with
   selection `${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.TYPE} = ?`,
   args `threadId` and `Telephony.Sms.MESSAGE_TYPE_INBOX`, sort
   `${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC`, limit 1 through a
   query bundle, and read the `_ID`. Update that row's `READ` to 0, then update
   the thread row's `READ` to 0. If no inbound row exists, write nothing. Guard
   `SecurityException` like the other methods.
2. Update `SmsSenderTest.FakeMessaging` with a no-op `markUnread` override.
3. `MessagesViewModel`: selection lives in the state. `enterSelection(null)`
   sets selecting and keeps 0 selected; `enterSelection(id)` selects that id.
   `toggleSelection` adds/removes. `selectAllVisible` selects every id in
   `state.threads` unless all are selected, in which case it clears. `load()`
   prunes selected ids that are no longer in the loaded list. Bulk actions read
   the current selected ids, operate in `Dispatchers.IO`, bump
   `repository.bump()` once, refresh, and exit selection. Block only operates
   on selected threads that are `ThreadKind.UNKNOWN && !blocked`; it cancels
   each message notification. Delete forgets each thread's SIM and cancels its
   notification. `markAllRead` loops `state.threads` and calls `store.markRead`.
4. `MessagesScreen`:
   - Top area precedence: `selecting` → selection bar; else `searching` → search
     bar; else normal top bar.
   - Hide filter chips, helper, and FAB while selecting.
   - More becomes an anchored `DropdownMenu` with icon rows “Mark all as read”
     and “Select conversations”. The old `onMore` parameter and its
     `nav.navigate("settings")` wiring are removed; More no longer leaves the
     screen.
   - Selection bar: X (content description “Close selection”), “N selected”,
     Select all (“Select all”/“Deselect all”), Mark read, Mark unread, Delete.
     Mark read/unread/Delete are disabled at 0. Block appears only when every
     selected thread is unknown and unblocked. Use 48dp touch targets.
   - Long-press rows calls `onEnterSelection`; row clicks in selection mode
     toggle. When not selecting, clicks open the thread.
   - Multi-delete uses `pendingMultiDelete` screen state and `DeleteDialog` with
     the selected count; confirm calls `onDeleteSelected`.
   - `BackHandler(enabled = selecting)` calls `onExitSelection`.
   - `DisposableEffect(Unit) { onDispose { onExitSelection() } }` clears
     selection when the destination leaves composition.
5. `ThreadRow`: use `combinedClickable` with `onClick` and `onLongClick`. When
   selecting, hide inline Block/Delete/Unblock actions. Selected styling:
   full-row `QuillColors.Primary`, on-primary title/time/snippet (snippet alpha
   0.88), avatar/check in on-primary, inverted badge, divider primary.
6. `QuillApp`: replace the `onMore` navigation argument with the new menu and
   selection callbacks wired to the ViewModel methods; keep the existing
   single-row block/delete callbacks. `MessagesViewModel` remains the owner of
   selection.
7. Icons: add three 24dp vectors matching the mockup stroke (1.7–1.8, round
   caps). `ic_mark_read` is an open envelope, `ic_mark_unread` a closed
   envelope, `ic_check_all` a double check. Reuse `ic_check` in the avatar.
8. Tests:
   - `MessagingStoreTest`: after `markUnread(thread)`, the newest inbound row is
     unread and the thread is unread; older inbound rows stay read when present.
     Keep the existing markRead test.
   - `MessagesScreenTest`: More menu rows and callbacks; long-press callback;
     selection bar copy and disabled actions at zero; Select all toggle
     description; filter chips/FAB hidden; selection with known rows hides
     Block and with all-unknown shows it; multi-delete dialog count and confirm.
   - `ActionsTest`: selected row hides inline actions; block/delete tests keep
     their existing behavior.

**Verification**
- `git diff --check`.
- CI `check` and `connected` commands as in Task 1.
- CI `MessagingStoreTest` may self-skip if the emulator cannot hold the SMS
  role; run it on the local emulator with explicit approval when role
  verification is required.
- Manual selection pass: long-press, More → Select conversations at 0, select
  all/deselect, mark read, mark unread, block unknown-only, delete with count
  copy, Back closes, tab switch clears, search selection restores the query.
- Confirm the bottom-tab unread dot updates after mark read/unread.

**Commit:** `feat: add message selection and mark-read actions`

## Task 6 — Connected-test CI job

**Files**
- `.github/workflows/ci.yml`

**Changes**
1. Add a second job `connected` (`Connected Android tests`) alongside `check`,
   on the same triggers. Timeout 45 minutes.
2. Reuse checkout, JDK 17 setup, and the SDK-package install steps from
   `check`.
3. Run `reactivecircus/android-emulator-runner@v2` with `api-level: 36`,
   `target: google_apis`, `arch: x86_64`, `profile: pixel_6`,
   `disable-animations: true`.
4. Script:
   ```bash
   ./gradlew :app:installDebug
   adb shell cmd role add-role-holder android.app.role.SMS com.benyamin.quill || true
   ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest
   ```
   Provider tests self-skip if the role grant is unavailable; Compose tests must
   run.
5. Do not remove or weaken the existing no-INTERNET `aapt` check.

**Verification**
- `git diff --check`.
- Push a branch and confirm both `CI / Build, test, lint, permissions` and
  `CI / Connected Android tests` are green with
  `gh run list --workflow CI` / `gh run view --log-failed`.
- Confirm the connected log shows the Compose test classes executed and that
  any skipped provider tests are explicitly reported as assumptions.

**Commit:** `ci: run connected Android tests`

## Task 7 — Documentation and version

**Files**
- `app/build.gradle.kts`
- `AGENTS.md`
- `README.md`
- `docs/superpowers/specs/2026-12-13-quill-messenger-design.md`
- `docs/superpowers/specs/2026-12-02-quill-design.md`
- `docs/superpowers/specs/2026-12-14-quill-ui-fixes-design.md`
- `docs/superpowers/plans/2026-12-14-quill-ui-fixes.md`

**Changes**
1. Bump the default `quillVersion` to `0.4.0` (`versionCode` becomes 400) and
   update the comment. Do not tag or release.
2. AGENTS.md: update the Home section (fixed 286dp cap, real fade, no chevrons,
   no page scroll, bank strip, 2% grain), Guide (compact copy, no scroll at
   default, large-type fallback), Settings (no MESSAGING section, notification
   order, footer in scroll), Contacts (`lookupKey`), Messages (selection, mark
   read/unread, More menu), version scheme, and gotchas (fade is a gradient;
   short keys; selection exits).
3. README: update the version example/APK name to 0.4.0, add the Messenger/
   multi-select feature sentences, update the settings paragraph, add the new
   spec/plan and `docs/mockups/ui-fixes.html` to Docs, and point the Home
   screenshot at `docs/mockups/shots/fix-01-home.png`. Leave the Download row
   at the published 0.3.1 release.
4. Messenger spec: amend the Settings row/footer statements and note that
   multi-select supersedes “opening a thread marks it read” as the only read
   control.
5. 0.1.x spec: annotate D30's chevron/five-at-a-time behavior as superseded by
   the 2026-12-14 spec.
6. Set the spec status to Final.

**Verification**
- `git diff --check`.
- `grep -R "0.3.1" app/build.gradle.kts AGENTS.md README.md` shows only the
  published-download/historical references, not the build default.
- After the CI build, verify the APK metadata:
  `$ANDROID_HOME/build-tools/36.0.0/aapt dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E "versionCode='400'|versionName='0.4.0'"`.
- Re-read the docs diff for stale statements about chevrons, MESSAGING,
  pinned footer, and the old contact gate.

**Commit:** `docs: document 0.4.0 UI fixes`

## Dependencies / ordering

- Tasks 1–5 are independent in code except Task 5 adds the store method, icon
  files, and test-fake override.
- Task 6 should land after Task 5 so the connected job covers the selection
  suite; it can be developed earlier.
- Task 7 is last and should only describe behavior already verified.
- Run tasks one at a time; do not run an Android build beside another heavy
  build. CI is the default verification path.

## Risks + rollback

- Home font-scale overflow, fade regression, guide still scrolling, short-key
  collisions, provider mark-unread differences, and CI emulator flakiness are
  covered in the spec's risks section.
- Each task is its own commit, so rollback is `git revert <commit>`.
- No database schema, migration, tag, or release artifact is involved.

## Open questions

None. Every decision is recorded in the spec; tasks carry the exact names,
copy, and verification commands.
