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
