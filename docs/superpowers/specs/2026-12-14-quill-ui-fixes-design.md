# Quill UI fixes (#19–#25) — Design Spec

**Status:** Final
**Date:** 2026-12-14

## Objective / why

Close the seven open Quill issues in one release-sized pass. The home screen
stops scrolling and caps its message feed, the permission guide fits without
scrolling at normal type, settings loses its dead section and stops pinning the
licence line, short numbers become addable contacts, and the Messages screen
gains mark-read and multi-select. The approved mockups in
`docs/mockups/decisions.md` (10 frames, approved 2026-12-14) are the visual
reference for the home and selection work.

## Success criteria / definition of done

1. At 411×891 with default type, Home shows the balance area, the MESSAGES head,
   a capped message section, and the code card without page scrolling. The
   section is at most 286dp tall and has no Show more/Show fewer control.
2. When messages exceed the cap, the bottom edge shows a real vertical alpha
   gradient (roughly the last 32dp), not a hard clip. When content fits, no
   fade is drawn.
3. At 200% system font, Home still never scrolls; the message cap shrinks and
   fewer message cards are visible.
4. With two or more banks, balances sit in a horizontal 84%-width strip with
   the next card peeking and snap-to-card scrolling. One bank remains a
   full-width card.
5. The home backdrop carries static monochrome grain at 2% opacity; the quiet
   field and vignette remain underneath, and nothing animates.
6. The permission guide shows its five cards and Continue block without
   scrolling at default type on 411×891. Above roughly 150% font it may scroll
   rather than truncate content.
7. Settings has BANK SENDERS, NOTIFICATIONS, and APP sections in that order,
   with no MESSAGING section, no default-SMS row, and no unknown/blocked count
   rows. NOTIFICATIONS reads Codes, Balance, Message notifications, Notify
   unknown senders.
8. The settings version/licence/no-internet line is the last item of the
   scrollable content, not a pinned layer. It scrolls with the page.
9. An unsaved numeric address shorter than ten digits, such as `3000 1234`,
   offers Add to contacts. A saved short number resolves to its contact name,
   ignoring spaces and punctuation.
10. Long-press or More → Select conversations enters selection. The bar shows
    the selected count, Select all, Mark read, Mark unread, Delete, and Block
    only when every selected sender is unknown and unblocked.
11. Mark read/unread and the multi-delete write through the system Telephony
    provider. Mark unread leaves only the newest inbound message unread; a
    thread with no inbound message is unchanged.
12. Unit tests, Compose UI tests, and a new CI connected-test job pass. The
    debug APK still has no `INTERNET` permission. The app version is 0.4.0
    (versionCode 400); no tag or GitHub release is created by this plan.

## Scope

### In scope

- #25: static 2% grain over the home quiet field.
- #24: fixed home message cap, real fade, no chevrons, no home scrolling,
  large-font shrink, and the approved multi-bank strip.
- #23: permission guide fits without scrolling at default type.
- #22: settings section cleanup and notification-switch move.
- #21: settings footer moves into the scroll content.
- #20: short numeric addresses can be added to contacts and resolve names.
- #19: Mark all as read, long-press/multi-select, mark read/unread, block and
  delete selected conversations.
- Tests, connected-test CI, version bump, and documentation amendments.

### Non-goals (explicitly out)

- No message-level multi-select inside a conversation; selection is thread-level.
- No bulk Mark all unread, archive, folders, or undo snackbar.
- No change to blocking semantics, filters, notification policy, parsing, or
  provider ownership.
- No new permissions, no `INTERNET`, no network, no MMS/RCS work.
- No home pagination or nested scrolling; the code card stays pinned at the
  bottom of Home.
- No settings replacement link for the removed Messaging section; the Messages
  tab and filter chips are the entry point.
- No tag, draft release, APK packaging, or docket state change in this plan.

## Decision log

| # | Decision | Rationale | Status | Source |
| --- | --- | --- | --- | --- |
| D1 | Approved mockups: 10 home/selection frames in `docs/mockups/ui-fixes.html`, recorded in `docs/mockups/decisions.md`. | Visual direction settled before planning; selection and cap need a reference. | decided | user |
| D2 | One plan covers #25, #24, #23, #22, #21, #20, #19 as five workstreams plus delivery. | The issues touch overlapping Home, Settings, and Messages surfaces. | decided | user |
| D3 | Home message section is capped at 286dp (three compact cards) and has no Show more/Show fewer control. The section head has no action. | Removes the scroll caused by long feeds; Messages is the full list. | decided | user |
| D4 | Message cards keep their 3-line body clamp. The cap crops whichever card crosses the edge; the fade signals more. | Preserves text on Home; the cap guarantees fit. | decided | user |
| D5 | The cap edge uses a true vertical alpha gradient over roughly 32dp and is drawn only when content overflows. A hard cut is a bug. | The user rejected the mockup's hard cutoff. | decided | user |
| D6 | Home never page-scrolls. The message cap takes the remaining height and shrinks at large font; fewer messages show at 200%. | The issue forbids home scrolling at any type scale. | decided | user |
| D7 | Two or more banks use a horizontal 84%-width strip with a next-card peek and snap. One bank stays full width. | Keeps one screen for multiple banks. | decided | user |
| D8 | Backdrop grain is static monochrome at 2% opacity, generated as a procedural tile, never animated. | Hides gradient banding without shimmer or an asset. | decided | user |
| D9 | Guide title becomes “Five things to set up.” at 24sp on one line; intro becomes “Reads messages here. Nothing is uploaded.” at 14sp on one line; cards use 10dp padding and 8dp gaps; descriptions are unchanged. | Saves the vertical space needed for the fifth card without losing guide content. | decided | user |
| D10 | Guide has no scrolling at default type on 411×891; above roughly 150% font it keeps the scroll fallback instead of truncating. | Five full cards cannot stay readable at 200% in one viewport. | decided | user |
| D11 | The guide footer stays fixed; only the settings footer moves. | #21 is specific to Settings. | decided | user |
| D12 | Remove the entire MESSAGING settings section: default-SMS row, both message switches' old home, and unknown/blocked count links. | The section becomes empty; counts live on the Messages chips. | decided | user |
| D13 | NOTIFICATIONS order: Codes, Balance, Message notifications, Notify unknown senders. | Keeps existing rows and appends the moved switches. | decided | user |
| D14 | Remove count plumbing: `unknownCount`/`blockedCount` from `SettingsUiState`, the `MessagingStore` dependency of `SettingsViewModel`, and the now-unused `QuillRepository.blockedCount()`. | No dead state or API remains. | decided | user |
| D15 | Settings footer moves inside the scroll column after APP, at the end of content. It is not pinned and not stretched to the viewport bottom. | Fixes the overlay; the footer is page content. | decided | user |
| D16 | Add `PhoneNumbers.lookupKey`: last ten digits, else digits-only when the address contains digits, else null. Contact lookup and cache indexing use it; `normalize` and blocklist keys stay unchanged. | Short formatted codes match their saved contacts; blocked rows remain compatible. | decided | user |
| D17 | Add to contacts appears for any unsaved address with a digit, including short codes; it remains hidden for saved contacts. The system contact-editor intent is unchanged. | Direct fix for #20 without offering contacts for alphanumeric service IDs. | decided | user |
| D18 | Long-press enters selection; More becomes a menu with Mark all as read and Select conversations. | Discoverable entry plus the bulk-read action requested in #19. | decided | user |
| D19 | Selection mode and selected ids live in `MessagesViewModel`. Entering from More starts with 0 selected and visible disabled actions. | Testable, survives rotation, and makes Select conversations meaningful. | decided | user |
| D20 | Selected rows use a full primary fill, on-primary content, and a check in place of the avatar; inline Unknown-row actions are hidden. | House selected state and the approved mockup. | decided | user |
| D21 | Contextual bar: X, “N selected”, Select all, Mark read, Mark unread, Delete, and Block only when every selected sender is unknown and unblocked. | Covers the approved actions without offering invalid blocks. | decided | user |
| D22 | Select all covers the rows visible under the active filter and search; when all visible are selected it toggles to Deselect all. | Predictable scope and a way back to zero. | decided | user |
| D23 | Selection may start during search. The contextual bar replaces the search bar, the query stays active, and closing selection restores search. | Keeps result scope without losing the query. | decided | user |
| D24 | System Back closes selection first; switching bottom tabs clears selection. | Never returns to a stale contextual bar. | decided | user |
| D25 | Mark read, Mark unread, Block, and Delete exit selection on success; Delete confirms first; Select all stays in selection. | One action per selection, matching common SMS apps. | decided | user |
| D26 | Mark unread sets the newest inbound message and the thread unread. No inbound message means no change. Add `MessagingStore.markUnread`. | Matches provider semantics without marking every message unread. | decided | user |
| D27 | Mark all as read covers every thread visible under the active filter. | Same scope rule as Select all; blocked threads stay out of All. | decided | user |
| D28 | Blocking selected senders is immediate, with no confirmation, and exits selection. | Matches the existing single-row Block. | decided | user |
| D29 | Multi-delete copy is count-aware: one selected keeps “Delete conversation?”; two or more uses “Delete N conversations?” and the plural body. | Honest confirmation without changing the single-row flow. | decided | user |
| D30 | The bottom tab bar stays visible during selection; the compose FAB is hidden. | Approved mockup; avoids competing actions. | decided | user |
| D31 | Add `ic_mark_read`, `ic_mark_unread`, and `ic_check_all` vector drawables; reuse `ic_check` for the selected avatar. | The bar needs icons the repo does not have. | decided | user |
| D32 | Version becomes 0.4.0 (versionCode 400) in the build default and docs; no tag or release in this plan. | Feature-level change on the 0.x line. | decided | user |
| D33 | Add a CI connected-test job running Compose androidTests on an API 36 emulator; the existing build/unit/lint job stays. | UI-heavy changes need offloaded device verification. | decided | user |
| D34 | One implementation commit per workstream: home, guide, settings, contacts, selection, then CI and docs. Tests ride with their workstream. | Reviewable history tied to issues. | decided | user |
| D35 | Spec and plan use dated filenames under `docs/superpowers/`; amend AGENTS.md, README, the messenger spec, and the 0.1.x spec note. | Keeps project documentation truthful after behavior changes. | decided | user |
| D36 | README home screenshot points at `docs/mockups/shots/fix-01-home.png`; the new mockup joins the docs list. | Shows the approved three-tab home instead of the pre-messenger shot. | decided | user |
| D37 | Verification adds unit tests for keys, store mark-unread, Compose tests for guide/settings/home/selection, and keeps the existing no-INTERNET APK check. | Each behavior is objectively checkable. | decided | user |

## Architecture

### Home (#24, #25)

`MainScreen` loses its `verticalScroll`, `visible` counter, scroll scope, and
chevron branch. The screen becomes a fixed column:

```
status bar padding
Header (48dp)
content column (weight 1)
  balance area: one full-width card, or a snapping LazyRow at 2+ banks
  SectionHead("MESSAGES", count)
  capped message area (weight 1, fill = false, heightIn max 286dp)
CodeCard block (fixed)
```

The capped area measures its own height and its content height. It clips to
bounds, and only when content is taller than the area does it apply an offscreen
layer with a `DstIn` vertical gradient over the last ~32dp. `MessageCard` keeps
its current 3-line clamp. The weighted, non-filling cap makes the area shrink
automatically when the system font grows, so the code card stays on screen.

The bank strip is a `LazyRow` with 16dp page content padding, 8dp gaps,
`rememberSnapFlingBehavior`, and cards sized to 84% of the usable width after
the page padding. A single bank renders exactly as today.

`QuietField` keeps its radial pool and vignette, then tiles a deterministic
monochrome 128×128 bitmap through an Android `BitmapShader` with alpha 0.02.
The tile is generated once and never redrawn or animated.

### Permission guide (#23)

`GuideScreen` keeps its fixed header and footer and its scroll container. The
intro block is shortened to the approved one-line title and one-line privacy
line. `GuideCard` padding drops from 12dp to 10dp and the card list gap from
12dp to 8dp. All five descriptions stay. At default type the full list plus the
Continue block fits above the footer; the scroll remains as the accessible
fallback for large type.

### Settings (#22, #21)

`SettingsScreen` drops the MESSAGING block and its parameters (`unknownCount`,
`blockedCount`, `onOpenFilter`, `onDefaultSms`). The remaining order is BANK
SENDERS, NOTIFICATIONS (Codes, Balance, Message notifications, Notify unknown
senders), APP. `SettingsFooter()` moves inside the scrolling column after the
APP group; its own horizontal padding is removed because the scroll column
already supplies 16dp. The footer stays centered and dynamic on the version.

`SettingsUiState` keeps senders, permission status, and the four switches.
`SettingsViewModel` no longer takes a `MessagingStore`; its `load()` reads only
senders. `QuillRepository.blockedCount()` is deleted. `QuillApp` drops the four
removed screen arguments and the factory's messaging argument. `onDefaultSms`
remains available elsewhere for the Messages role prompt and New message flow.

### Short-number contacts (#20)

`PhoneNumbers.lookupKey(raw)` returns `last10(raw)` when available, otherwise
the digits-only form if any digits exist, otherwise null. `ContactDirectory`
uses it in both `nameFor` and the cache build, so `3000 1234` in the provider
and `30001234` in contacts resolve to the same key. `ConversationScreen` shows
Add to contacts when the thread is not a saved contact and `lookupKey` is
non-null; alphanumeric service IDs remain excluded. `PhoneNumbers.normalize`
and the blocklist are untouched.

### Messages selection (#19)

`MessagesUiState` gains `selecting: Boolean` and `selected: Set<Long>`.
`MessagesViewModel` gains selection methods and bulk actions. Selection is
pruned against reloaded threads. Bulk operations loop the existing provider
calls and bump the repository once, so the bottom-tab unread dot refreshes.

`MessagesScreen` shows either the search bar, the normal top bar, or the
contextual bar, in that precedence. Filter chips, helper text, the FAB, and
inline row actions are hidden while selecting. The More menu is a `DropdownMenu`
anchored to the More action. The delete dialog accepts a count and selects its
copy accordingly. `ThreadRow` gains `selecting`/`selected`/`onLongPress` and
uses `combinedClickable`; long-press gives the platform haptic and enters
selection.

`MessagingStore` gains `markUnread(threadId)`. `ProviderMessagingStore` updates
the newest inbound row in the thread to `READ = 0`, then the thread row to
`READ = 0`; if no inbound row exists it writes nothing. All provider calls keep
their `SecurityException` guards.

Selection exits on any completed action, on Back, and when the destination is
disposed (tab switch or navigation). Exiting during search restores the search
bar and keeps the query.

### Verification and delivery

The existing CI `check` job keeps build, unit tests, lint, and the no-INTERNET
APK assertion. A new `connected` job boots an API 36 phone emulator, installs
the debug app, grants the SMS role where possible, and runs
`:app:connectedDebugAndroidTest`. Provider tests self-skip when the role cannot
be granted; the Compose suites still run.

The home fade and 2% grain are visual properties. They are verified by a device
screenshot of an overflowing home feed and the guide at default type, in
addition to the automated tests.

## Risks + rollback

- **Font-scale overflow on Home.** The weighted cap can reach zero if the
  balance and code cards grow beyond the viewport. Mitigation: verify at 200%
  on the emulator and keep the message area clipped; do not reintroduce page
  scrolling.
- **Fade regresses to a hard cut.** The mask is conditional and easy to break.
  The plan names a screenshot check with long messages and requires the last
  ~32dp to fade.
- **Guide still scrolls on the user's device.** Compaction is tuned to
  411×891/default type. If the verification test still fails, reduce the
  approved intro spacing rather than truncating cards.
- **Short-key collisions.** `lookupKey` only uses digit-only keys shorter than
  ten digits, which cannot collide with a ten-digit key. A deliberate collision
  between two short codes is the same as any contact lookup collision.
- **Mark-unread provider differences.** Some providers may not expose a thread
  row update; both writes are guarded and a failure is a no-op, never a crash.
- **CI emulator cost/flakiness.** The repo is public; the job is a separate
  check so a flaky emulator cannot hide build/unit/lint results. It can be
  re-run without changing code.

Rollback is per-workstream commit. There is no database schema change, no data
migration, and no release artifact, so reverting a commit restores the prior
behavior without data loss.

## Dependencies / ordering

1. Home work is independent.
2. Guide work is independent.
3. Settings cleanup is independent, but the footer move should land with it.
4. Contacts work is independent.
5. Selection depends on the new `MessagingStore.markUnread`, its test fake, and
   the new icons.
6. The connected-test CI job can land after the UI work; it becomes the gate
   for the final verification.
7. Documentation and the 0.4.0 version bump land last, after behavior is fixed.

## Open questions

None. Every decision above is decided or user-approved; there are no TBDs.
