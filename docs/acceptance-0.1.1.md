# Quill v0.1.1 acceptance

Post-release fixes from the first S25 FE test of v0.1.0. Everything below was
verified on `emulator-5554` (`sdk_gphone64_x86_64`, Android 16 / API 36) and in
the JVM test suite. The physical S25 FE run is still pending.

## Fixes

| # | Reported | Fix | Regression test |
|---|----------|-----|-----------------|
| 1 | The message list could only collapse after expanding to the end. | The chevron becomes **Show fewer messages** as soon as the list is past three cards; tapping it collapses to three and scrolls to the top. | `MainScreenTest.collapsesAfterOneExpansionWithoutReachingTheEnd` |
| 2 | The code card showed `1609085` from 10 days ago; newer Bank Melli OTPs were not recognised. | See root cause below. The card is now the newest code by message time, and a re-scanned inbox can no longer move it backwards. | `SmsIngestorTest.re-ingesting the inbox repairs a stale code card`, `SmsIngestorTest.an older code cannot replace the latest code`, `QuillDatabaseTest.codeReplacementKeepsOnlyTheLatestByTime` |
| 3 | The "Only banks and saved contacts." footer added visual clutter. | Removed from the app, mockups, screenshots, spec, README, and AGENTS.md. | `MainScreenTest.privacyLineIsNotShown` |

## Root cause of the stale code

The first launch runs an SMS backfill, then a contacts backfill over the same
inbox. OTP charges are deduplicated by `raw_hash` and only the newest 20 are
retained. On the second pass, the 20 newest OTPs hit existing charges and were
skipped before `codes.replace`, so the card was rewritten only by OTPs older
than that 20-charge window. With the real usage rate, that landed on the code
from about 10 days earlier.

`SmsIngestor` now always updates the code (notification and revision still
require a new charge), and `CodeDao.replace` uses an upsert guarded by
`occurred_at`, so the card only moves forward. The SMS backfill flag is now
`sms_backfill_done_v2`: v0.1.0 installs rescan once on the first v0.1.1 launch
and repair the card. The contacts flag is unchanged, so the second pass does not
run again for existing installs.

## Evidence

- JVM: 13 `SmsIngestorTest` tests pass, including the 25-OTP repair scenario
  with a preloaded 20-charge window and the older-code guard.
- Instrumented: 25/25 tests pass on the emulator, including the DAO
  newest-wins test and the two new Compose tests.
- `:app:lintDebug`: 0 errors.
- Manual emulator check: three cards, one chevron tap shows eight and a
  **Show fewer messages** control, tapping it collapses to three; the footer
  line is gone and the code card is still pinned at the bottom.
- Manual repair check: with the card forced to `1609085` at 10 days old and the
  DataStore flags cleared, the next launch rescanned the inbox and restored the
  newest code (`5551234`) while the charge count stayed at 4, proving the
  duplicate-charge path now updates the card. Both backfill passes ran without
  moving the card backwards.

## Local artifact

`./gradlew :app:packageReleaseApk -PquillVersion=0.1.1` produced
`dist/Quill-v0.1.1.apk` (2,982,103 bytes,
`6a79b8045d44f05510cb0cf7640d7703a8a12a7227f52d4f8f614db71d7324b9`), version
`0.1.1` / `101`, signed `CN=Quill Release, O=Quill, C=IR`, with 0 `INTERNET`
permissions.

The workflow artifact of record is the published
[Quill-v0.1.1.apk](https://github.com/benyamin-git/quill/releases/download/v0.1.1/Quill-v0.1.1.apk)
(2,984,191 bytes,
`dc8e955432152eab4d89e54c498a45a28ad1b9c5943ab6d2192f6261bd030d79`), which
matches its `.sha256` and has the same version, signer, and permission set.

## Still outstanding

- Install v0.1.1 on the S25 FE (it updates over v0.1.0 and keeps data) and
  confirm a real Bank Melli OTP updates the code card.
- The first v0.1.1 launch re-scans the SMS inbox once; it may take longer than
  a normal launch.
