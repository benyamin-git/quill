# Quill mockups — decisions

**Approved:** 2026-12-06
**Coverage:** OLED, Android phone 411×891; one direction
**Direction:** Quill card notifications — app mark and name, hairline surface, 12px label, one large key value, quiet tap hint. Code alone uses the primary-surface accent panel; balance uses loss/profit; messages use the app's avatar treatment.
**Screens:**
- Lock screen — compact stack: code, debit balance, two contact messages (one per sender)
- Shade, collapsed — the same four notifications as compact rows
- Shade, expanded — code with copy tile, balance, expanded message, compact second message
- Heads-up — code banner over the lock screen

**Shots:**
- `docs/mockups/shots/notif-01-lock.png`
- `docs/mockups/shots/notif-02-shade-collapsed.png`
- `docs/mockups/shots/notif-03-shade-expanded.png`
- `docs/mockups/shots/notif-04-heads-up.png`

**Decisions:**
- Custom app-style layouts rather than native templates.
- Rich content: code shows bank, large code, merchant · amount, Tap to copy; balance shows signed delta, merchant, new balance; message shows avatar, sender, full text, time.
- Tap-only actions with on-card hints; no action buttons.
- One message notification per contact, replacing that contact's previous one.
- System app/name/time header remains Android chrome; the custom card starts below it.

**Departures:** Android 16 force-groups every app's notifications, so the shade shows one Quill group with a system text preview and the custom cards inside; the mockups predate that platform behaviour. The app has only an OLED theme, so no Light or system-light rendering is shown; the direction deliberately stays dark in a light system shade.

---

# Glass home — decisions

**Approved:** 2026-12-12
**Style direction:** Focused — OLED only, blue accent, house fonts
**Coverage:** OLED, Android phone 411×891; one direction
**Visual direction:** Quiet-field glass. Near-black OLED page, one cool pool at 14% ink, vignette; no art. Balance and pinned code cards are glass panels (9 px blur, hairline, top sheen, single lift); message cards are tint-only sub-cards with no blur. Header, chrome and all reading surfaces stay opaque.
**Screens:**
- Home, populated — 12 stored, 3 messages shown with the 80% fade mask and Show more chevron
- Home, expanded — 8 messages (one Show more tap), scrolled to the end with the Show less chevron above the pinned code card
- Home, empty — balance, messages and code in their empty states

**Shots:**
- `docs/mockups/shots/glass-01-home.png`
- `docs/mockups/shots/glass-02-home-expanded.png`
- `docs/mockups/shots/glass-03-home-empty.png`

**Decisions:**
- The code card is neutral glass; the code digits keep the blue accent. Its old `primary-surface` accent panel is dropped because glass must not be accent-tinted.
- One backdrop layer for the whole screen; the pool is positioned to reach both glass panels.
- Contrast against the worst blurred backdrop: body 10.58:1, secondary 7.36:1, primary 7.91:1.
- Fallbacks: opaque `surface-1` without `backdrop-filter` and under `prefers-reduced-transparency`.
- The fade, Show more and Show less behaviors are unchanged from the shipped home.

**Departures:** Ban 2 (glass surfaces) — approved for the balance, code and message tiers; Ban 7's single per-surface lift — approved for the two glass panels only. The app has only an OLED theme, so no Light or Dark rendering is shown.

---

# Messenger — decisions

**Approved:** 2026-12-13
**Style direction:** Focused — OLED only, blue accent, house fonts
**Coverage:** OLED, Android phone 411×891; one direction
**Visual direction:** The approved home stays unchanged. The messenger shell adds three bottom tabs (Home, Messages, Settings) and uses the same tokens, 12px floor, 48px touch targets and one accent. Conversations use Quill-styled chat bubbles (surface-3 in, primary out); the thread list uses 64px compact rows with hairlines, not cards. Glass stays on the home balance and pinned code only; no messenger surface is glass.
**Screens:**
- Messages, all — filter chips, unread dot and counts, muted icon, FAB
- Messages, unknown — inline Block/Delete per row
- Messages, blocked — Unblock and last-message preview
- Messages, empty — zero-state with a start action
- Messages, search — expanded top-bar search with no results
- Conversation, normal — incoming/outgoing bubbles, sending and sent states
- Conversation, OTP — large code and a Copy code chip inside the bubble
- Conversation, Persian — RTL text, long message, failed bubble with retry
- Message actions — Copy text, Forward, Delete message
- Thread actions — Call, Block sender, Delete conversation
- Delete confirmation — alert dialog
- New message — To field and contact suggestions
- Settings — Default SMS app, message notifications, unknown and blocked counts, existing bank sections, Clear history, version footer

**Shots:**
- `docs/mockups/shots/msg-01-all.png`
- `docs/mockups/shots/msg-02-unknown.png`
- `docs/mockups/shots/msg-03-blocked.png`
- `docs/mockups/shots/msg-04-empty.png`
- `docs/mockups/shots/msg-05-search.png`
- `docs/mockups/shots/msg-06-conversation.png`
- `docs/mockups/shots/msg-07-otp.png`
- `docs/mockups/shots/msg-08-persian.png`
- `docs/mockups/shots/msg-09-message-actions.png`
- `docs/mockups/shots/msg-10-thread-actions.png`
- `docs/mockups/shots/msg-11-delete-confirm.png`
- `docs/mockups/shots/msg-12-new-message.png`
- `docs/mockups/shots/msg-13-settings.png`

**Decisions:**
- Three bottom tabs; Messages is a new destination, Home and Settings keep their content and order.
- Filter chips All / Contacts / Unknown / Blocked with live counts; Blocked is excluded from All.
- Unknown rows carry inline Block and Delete; blocked rows carry Unblock.
- Conversation list rows are 64px, not cards; one line of snippet plus unread badge or dot.
- Chat bubbles: incoming `surface-3` with a hairline, outgoing `primary` with `on-primary` text; squared corner on the sender side; time and state in the bubble.
- Send states are Sending, Sent and Not sent (tap to retry); failed bubbles are outlined in `loss`.
- OTP bubbles show the code at 32px in the accent with a Copy code chip; the OTP text still reads as a normal message.
- Long-press message sheet: Copy text, Forward, Delete message. Thread header overflow: Call, Block sender, Delete conversation.
- Destructive actions use a confirmation dialog with a `loss` action label, never a filled red button.
- New message has a To field plus contact suggestions; typed numbers start a conversation directly.
- Settings gains a Messaging section above Bank SMS: default SMS app status, message notifications, unknown sender count, blocked-number count, and keeps the existing bank, data and footer rows.
- Search expands in the top bar and reports no-match with the query echoed.
- Empty and no-match states are text-first, one label, one sentence, one accent action.

**Departures:** The thread list and conversation abandon the feed-card pattern for scanning density; bubbles and hairlines are the messenger's own hierarchy. Glass is deliberately absent from every messenger surface so the home remains the only glass destination. The app has only an OLED theme, so no Light or Dark rendering is shown.

**Amendment (2026-12-14):** The Settings mockup still shows the Data / Clear history row. Spec decision D44 removes that row in 0.3.0; the rest of the mockup stands.

---

# Home cap and multi-select — decisions

**Approved:** 2026-12-14
**Style direction:** Focused — OLED only, blue accent, house fonts
**Coverage:** OLED, Android phone 411×891; one direction
**Visual direction:** The approved quiet-field home keeps its glass balance and code cards. The message section gets a fixed cap at the height of three compact two-line cards (286 px in the mockup), fades only where content exceeds the cap, and has no chevrons. A static 2% monochrome grain sits over the quiet field. Two or more banks become an 84%-wide horizontal strip with the next card peeking. The Messages screen gains a More menu, long-press selection with primary-filled rows, a contextual action bar, and a multi-delete dialog.

**Screens:**
- Home, three compact cards — fixed cap, no chevron, 2% grain
- Home, long and extra messages — clipped and faded at the cap
- Home, two banks — horizontal 84% strip with a peek
- Home, large type — fewer messages, still no page scroll
- Home, empty — no chevrons
- Messages, normal — More button in the top bar
- Messages, More menu — Mark all as read, Select conversations
- Messages, selection — two known threads, primary-filled rows
- Messages, selection with unknown senders — Block appears
- Messages, multi-delete — confirmation with the count

**Shots:**
- `docs/mockups/shots/fix-01-home.png`
- `docs/mockups/shots/fix-02-home-clipped.png`
- `docs/mockups/shots/fix-03-home-banks.png`
- `docs/mockups/shots/fix-04-home-large.png`
- `docs/mockups/shots/fix-05-home-empty.png`
- `docs/mockups/shots/fix-06-messages.png`
- `docs/mockups/shots/fix-07-more-menu.png`
- `docs/mockups/shots/fix-08-select.png`
- `docs/mockups/shots/fix-09-select-unknown.png`
- `docs/mockups/shots/fix-10-delete.png`

**Decisions:**
- The message section is capped at three compact cards; longer content is clipped at the cap. No Show more or Show fewer chevrons remain.
- The section head gains no action; the Messages tab is the only route to the full list.
- The cap fade reads as a hard cutoff in the static mockup. The implementation must render a true vertical alpha gradient over the cap edge, and that is a named verification item, not a cosmetic detail.
- At 200% font the cap shrinks and fewer messages show; the home page itself never scrolls. The large-type mockup is a ~150% approximation.
- Backdrop noise is static, monochrome, and 2% opacity; it never animates.
- Two or more banks use a horizontal strip of 84%-wide cards with the next card peeking and snap-to-card scrolling. One bank keeps the full-width card.
- Long-press or the More menu enters selection. The More menu also offers Mark all as read.
- Selection hides the filter chips and helper, replaces the top bar, and hides inline Unknown-row actions.
- Selected rows use the house solid-primary fill with on-primary content and a check in place of the avatar.
- The selection bar offers Select all, Mark read, Mark unread, Delete, plus Block when every selected sender is unknown.
- Select all selects the rows visible under the active filter and search.
- Multi-delete asks for confirmation with the selected count.
- The tab bar stays visible during selection; the compose FAB is hidden.

**Departures:** None from the house style. The selected-row fill is the documented selected state; the grain is a request-level addition to the approved quiet field, not a new visual system.

