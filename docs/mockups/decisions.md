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
