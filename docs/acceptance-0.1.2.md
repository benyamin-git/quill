# Quill v0.1.2 acceptance

Launcher icon refresh. The app behaviour, database, and permissions are
unchanged from v0.1.1.

**Date:** 2026-12-03
**Release:** [v0.1.2](https://github.com/benyamin-git/quill/releases/tag/v0.1.2) (draft for review)
**Artifact:** `Quill-v0.1.2.apk`
**Package:** `com.benyamin.quill`, versionName `0.1.2`, versionCode `102`
**Signer:** `CN=Quill Release, O=Quill, C=IR`

## Launcher icon

The approved pcon two-sign mark replaces the single `ku` launcher artwork:

- `ku` U+103A4 at 63.5% and `i` U+103A1 at 30%, side-low, ink-bottom aligned,
  pair centred. The outlines come from Noto Sans Old Persian at the approved
  geometry.
- Pure white `#FFFFFF` on pure black `#000000`. The adaptive foreground and
  monochrome layers share the same outlines; Android tints the themed layer.
- The notification small icon and splash keep the single `ku` mark.
- `docs/mockups/icons-final.html` and `docs/mockups/shots/icon-final.png` show
  the new mark.

## Verification

| Check | Result |
| --- | --- |
| Resource compile and debug build | `:app:processDebugResources` and `:app:assembleDebug` pass. |
| JVM tests | `:app:testDebugUnitTest` passes. |
| Lint | `:app:lintDebug` passes with 0 errors. |
| Emulator | Icon check on the API 36 emulator passes: the launcher shows the two-sign mark and the themed icon renders with the system tint. |
| Release package | `:app:packageReleaseApk -PquillVersion=0.1.2` produces a signed APK with versionName `0.1.2`, versionCode `102`, and no `INTERNET` permission. |

## Local artifact

`./gradlew :app:packageReleaseApk -PquillVersion=0.1.2` produced
`dist/Quill-v0.1.2.apk` (2,983,187 bytes,
`16e49261cc4db0844fb7ba47d786830d3d5c006a35ad9e90b1b7322f9b4c537f`), version
`0.1.2` / `102`, signed `CN=Quill Release, O=Quill, C=IR`, with 0 `INTERNET`
permissions.

## Release workflow

The release workflow now creates a draft GitHub release on a `v*` tag instead of
publishing it immediately. It uploads the APK and its `.sha256` and leaves the
release unmarked as latest. The version, signature, and permission checks are
unchanged.

## Workflow artifact

The v0.1.2 workflow
([run 47152702441](https://github.com/benyamin-git/quill/actions/runs/47152702441))
produced the draft release asset `Quill-v0.1.2.apk` (2,985,275 bytes,
`f280618434c0c553433da98adff3b2d62a9f8b0bfde09ea16ccdee7095507a96`), which
matches its `.sha256` and has the same version, signer, and permission set as
the local build.

## Still outstanding

- Install v0.1.2 on the S25 FE and confirm the launcher and themed icon.
- The v0.1.1 physical-phone check is still pending.
- Publish the draft manually after review.
