# Quill v0.1.2 acceptance

## Fix

Balance notifications played a sound and appeared in the notification shade but
never showed a heads-up popup. The `balance` channel was default importance, and
Android cannot raise the importance of an existing channel. The channel id is now
`balance_v2` with `IMPORTANCE_HIGH`, the old `balance` channel is deleted on
startup, and the notification priority is high for consistency.

## Verification

- `./gradlew :app:testDebugUnitTest` passes.
- Emulator (`emulator-5554`, Android 16 / API 36): the app created the
  `balance_v2` channel at `mImportance=4`, and a test Bank Melli purchase SMS
  posted `id=1002` on `balance_v2` with `importance=4`.
- `./gradlew :app:lintDebug` is run by the release workflow.
- `./gradlew :app:packageReleaseApk -PquillVersion=0.1.2` produced
  `dist/Quill-v0.1.2.apk` (2,982,103 bytes,
  `924e949bd31e02cfa132cf095e57a9cc6679f25be305ffbfe1387e665537b1d6`), version
  `0.1.2` / `102`, signed `CN=Quill Release, O=Quill, C=IR`, with 0 `INTERNET`
  permissions. The CI artifact is the artifact of record; its checksum is in the
  published `.sha256`.

## Still outstanding

- Install v0.1.2 on the S25 FE (it updates over v0.1.1 and keeps data) and
  confirm a real Bank Melli balance SMS pops up over the current screen.
- If Android lists the Balance channel as **Sound** instead of **Sound and
  pop-up**, set it manually; the app cannot change a user-modified channel.
- Deleting the old `balance` channel also cancels any balance notification still
  showing at the first v0.1.2 launch.
