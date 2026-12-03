# Quill v0.1.0 acceptance

**Date:** 2026-12-03
**Release:** [v0.1.0](https://github.com/benyamin-git/quill/releases/tag/v0.1.0) at `084b365`
**Artifact:** `Quill-v0.1.0.apk`, 2,984,191 bytes
**SHA-256:** `c50c2c74807e4618eccefb54ae140bcdc9814994ead5aada1286db703a18ac59`
**Package:** `com.benyamin.quill`, versionName `0.1.0`, versionCode `100`
**Signer:** `CN=Quill Release, O=Quill, C=IR`

## Device under test

| Device | Detail |
| --- | --- |
| Android emulator | `sdk_gphone64_x86_64`, Android 16 (API 36), build `BE2A.250530.026.F3/13894323` |
| Physical phone | Samsung Galaxy S25 FE — not attached, not tested |

The APK was downloaded from the GitHub release and installed on the emulator
after uninstalling the debug build, because the debug and release builds use
different signing keys. SMS were injected with `adb emu sms send`; the emulator
console splits messages at newlines, so the Bank Melli bodies were sent as
single lines with the same fields. A saved contact (`Sara`, `09121234567`) was
added to the emulator's contacts for the contact-list checks.

## Checklist

| # | Criterion | Result | Evidence |
| --- | --- | --- | --- |
| 1 | Signed APK installs and has no `INTERNET` | Pass (emulator); S25 FE pending | `adb install` succeeded and the app launched. `aapt dump permissions` returned 0 matches for `android.permission.INTERNET`. |
| 2 | Bank Melli OTP updates the code card and posts a code notification, exact code | Pass (emulator, injected OTP); S25 FE real OTP pending | `رمز 0162622` produced the card and `Code 0162622` on the `codes` channel, with the leading zero intact. The card was present when checked after a 2 s wait; latency was not instrumented. |
| 3 | Notification tap copies the code after the app is killed, dismisses the notification, does not open Quill | Pass | The app process was killed with `SIGKILL` (`pidof` empty). Tapping `Code 5551234` left `5551234` on the clipboard, removed the notification, and Quill did not open. |
| 4 | Balance uses floor with separators and adds a history row | Pass | `13,264,896` displayed as `1,326 T`; history showed `−379 T` and the resulting `1,326 T`. `12,609,896` displayed as `1,260 T`. |
| 5 | OTP merchant pairs with its confirmation; unpaired confirmation shows the bank | Pass | A `3,790,000` OTP followed by its confirmation showed `اسنپ` on the card, notification, and history. A `666,000` charge dated 20 minutes earlier did not pair; the row showed `Bank Melli`. |
| 6 | Saved contacts appear newest-first with name, relative time, and three-line clamp; unknown senders and promos are not stored | Pass | `Sara` appeared newest-first; a long body ended in an ellipsis after three lines. The unknown sender and bank promo bodies both returned 0 rows in SQLite. |
| 7 | Three cards, then +5 per tap, then Show less | Pass | `3 → 8 → 12` cards; the control read `Show fewer messages` at 12 and collapsed back to 3. |
| 8 | Two notification channels; disabling one stops only that type | Pass | Android settings listed `Balance` and `Codes`. With `Codes` off, a new OTP posted no `id=1001` notification while the balance posted `id=1002`. `Codes` was re-enabled. |
| 9 | Revoking SMS replaces main with the guide; Continue anyway works | Pass | Revoking both SMS permissions and relaunching showed `3 of 4 ready` with SMS marked missing. `Continue anyway` opened main; re-granting SMS and relaunching opened main directly. |
| 10 | Data survives reboot; caps hold at 200 balances and 100 messages | Pass | After reboot the balance, code, and messages were intact. Seeded 224 balances and 112 messages; one new balance and one new contact SMS pruned them to exactly 200 and 100, keeping the newest message. |
| 11 | History sheet groups by day, scrolls independently, closes by scrim | Pass | The sheet opened at 81% height, showed day totals and delta/after rows, scrolled to earlier rows while main stayed still, and closed when the scrim was tapped. |
| 12 | Malformed or unknown messages change nothing, post nothing, do not crash | Pass | A malformed Bank Melli promo and an unknown-sender SMS produced no UI change, no Quill notification, and no crash; neither body was stored. |
| 13 | A `v*` tag publishes a signed `Quill-v<version>.apk` plus `.sha256`; the workflow rejects a version mismatch | Pass | The release contains `Quill-v0.1.0.apk` and `Quill-v0.1.0.apk.sha256`; the downloaded checksum passed, the APK is signed by `Quill Release`, and its version is `0.1.0`/`100`. The workflow verifies `versionName`, `versionCode`, the signature, and the absence of `INTERNET` before publishing. |

## Outstanding

- The physical S25 FE was not attached, so the install check on that phone and a
  real Bank Melli login OTP were not run. All other items were exercised on the
  emulator.
- Samsung-specific battery-optimization behavior was not exercised. The
  emulator was added to the device-idle whitelist to match the guide's
  "Unrestricted battery" state.
- `v0.1.0` is already public. Any defect found during the physical-phone check
  must be fixed and released as `v0.1.1`.
