# Quill v0.1.3 acceptance

## Feature

Notifications now use custom `RemoteViews` cards that match the app's OLED UI
instead of the stock notification templates:

- Code: bank label, large code, merchant · amount, and a copy tile.
- Balance: signed delta in loss/profit colour, merchant, new balance, and a tap
  hint.
- Saved-contact messages: avatar, sender, time, full body, private on the lock
  screen, one notification per contact.

All cards share `GROUP_QUILL` with child alerts. Android 16 force-groups every
app's notifications, so the shade shows a Quill group whose expanded children
are the custom cards; the collapsed preview stays system chrome.

## Verification

- `./gradlew :app:testDebugUnitTest` passes, including the notification id
  tests.
- `./gradlew :app:lintDebug` passes.
- Emulator (Android 16 / API 36): compact cards use 20dp side padding and 4dp
  vertical padding for code/balance (6dp for messages); expanded cards use
  20dp sides and 16dp vertical. The balance and message compact cards fill but
  do not overflow Android's 48dp group-child slot, and the expanded code,
  balance, and message cards render with the expected type and spacing. The
  message card was private and the group showed Ada and Dad as separate
  children.
- The code tap path was exercised through `CopyReceiver`; the fallback keeps
  the code in `MainActivity` if the clipboard write is refused.
- `./gradlew :app:packageReleaseApk -PquillVersion=0.1.3` produced
  `dist/Quill-v0.1.3.apk` with version `0.1.3` / `103`, signed, without the
  `INTERNET` permission. The CI artifact is the artifact of record; its
  checksum is in the draft's `.sha256`.

## Still outstanding

- Check heads-up and lock-screen rendering on a physical S25 FE, and confirm
  the private message body hides when sensitive content is off.
- Install the refreshed draft APK over v0.1.2 on the S25 FE and confirm data is
  kept and a real Bank Melli SMS still parses.
