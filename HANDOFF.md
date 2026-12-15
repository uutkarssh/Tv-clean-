# HANDOFF — Tv-clean, state of the fork at v0.6.0

Written 2026-12-15, after the 0.6.0 session. Read this file alone and you can continue the work.
It is honest: where something was never tested on real hardware, it says so.

---

## 0. Read this first

- **Task 1 of the last session is DONE**: the §10.1 wart is closed. The CI-rebuilt curtain and
  launcher assets and the regenerated `Pins.kt` are committed to main (commit `e1028e8`, from
  green run 49600743609's `tv-assets-and-pins` artifact), so the committed tree carries ONE
  signer (the fork's `4350d638...`) for both TV apps. A fresh clone passes `:core:trust` /
  `:core:probe` (committed pins = committed assets' hashes, from one artifact). Verification
  build on `e1028e8` is green (run 49602096458).
- **Stale docs cleaned**: README "Check the download" shows the fork's signer; docs/release-signer.sha256 is the fork's key; docs/phone-steps.md deleted; DECISIONS.md token section rewritten as resolved; versionCode comment documents the fork's numbering.
- **The workflow uploads `tv-assets-and-pins` on every run** (both bundled APKs + Pins.kt), so the commit-back can be repeated.
- **The look fix is STILL unproven on the TV.** No TV was ever connected to any of this. That remains checklist item 4.

## 1. What 0.6.0 added on top of 0.5.1

1. **Debugging really switches off (the Xiaomi path).** `Op.DebugOff` also runs
   `setprop persist.adb.tcp.port 0` (Xiaomi Android 11: adbd keeps listening on 5555 after
   `adb_enabled` 0 while that property survives; an empty string is not a safe shell token, so 0).
   `SessionEnd.readBack` reads `adb_wifi_enabled` too — OFF only when BOTH settings read 0.
   Manage shows a "Debugging on the TV" card: the recorded state, a "Turn debugging off now"
   button (the same `SessionEnd.switchOff` Finish runs: DebugOff plan, 5555 probe, read-back),
   and the checked result on screen ("Debugging is off. Port 5555 is closed."). The switch-off
   never touches Home — the TV is never left without a home screen.
2. **A Themes page in Make it yours** (`HubPage.THEMES`). Every bundled theme as a card with a
   live preview drawn from the same bytes a push would send (`LookPreview.of` over
   `DockLayers.applyTo(theme.doc, dock, columns)`), plus one-tap Apply — the existing guarded
   `SetTheme` write, so a failed send keeps the TV's current look and the open-run card names
   the exact failed step with the TV's answer and Copy error. Applied shows "On the TV".
   Customisation: wallpaper on/off, apps in a row 4-6 (`SetTheme` gained a `columns` override,
   unit-tested), clock style (link to the Widgets page's ClockFormat), Reset to default
   (Mono Lime, no picture). No blur, no video, no polling; previews are static draws.
3. **Eight new original themes** (artwork drawn with PIL for this fork, no third-party images,
   1280x720 JPEGs, 6.7-35 KB, far under the 300 KB cap): Ocean, Sunset, Forest, Neon Night,
   Retro, Minimal Grey, Midnight Blue, Sand — config.json with the launcher's real keys under
   `core/spec/src/main/resources/.../looks/<id>/`, registered in `BundledSources.kt`. The six
   existing themes unchanged. 22 own looks total.
4. Version 34 / "0.6.0"; release notes and test checklist rewritten.

## 2. Deliberately NOT done (honest limits)

- **Accent colour control**: the launcher has NO plain-accent key; only the festival skin's
  `accent_color`, which also swaps pill icons (diya/bell/marigold), replaces the greeting and
  starts a petal animation — wrong on a 1 GB TV. Not offered; code comment says why. Later: add
  a real launcher key (launcher bump: versionCode 14, LauncherPinTest literals, pin regen).
- **Dock size control**: `dock_opacity` rides the theme docs; a standalone control needs the
  same doc-edit machinery as columns. Deferred.
- Roborazzi goldens not regenerated for the new page (suite stays excluded); e2e stays excluded.
- Preview cost: each card decodes its wallpaper at sample=16, cached by remember(t.id, dock,
  columns) — acceptable on paper, untested on a low-end phone.

## 3. Every file changed this session (b1729c2, e1028e8, 62dfdb5, 1db40f6, a256f12 + this)

- `.github/workflows/build-apk.yml` — `tv-assets-and-pins` artifact upload.
- `README.md`, `docs/release-signer.sha256` (fork signer `4350d638...`), `docs/phone-steps.md`
  (deleted), `DECISIONS.md`, `docs/release/RELEASE-NOTES.md`, `docs/test-checklist.md`.
- Bundled assets + `Pins.kt` committed back (curtain now the fork's: 61,859 B, sha `df2f7e77...`;
  launcher 934,489 B, sha `b92232ce...`; both signer `4350d638...`).
- `app/build.gradle.kts` — 34 / "0.6.0".
- `core/ops/.../ShellRenderer.kt` + golden `52-debug-off.txt` — the setprop line.
- `core/flows/.../SessionEnd.kt` — readBack covers adb_wifi_enabled.
- `core/flows/.../ManageMachine.kt` — `ManageIntent.DebugOffNow`, `debugOffWorking`/`debugOffResult`.
- `core/flows/.../HomeScreenMachine.kt` — `SetTheme(columns: Int? = null)`.
- Tests: `SessionEndReadBackTest.kt` (+3), `ManageMachinesTest.kt` (+3),
  `LauncherConfigCodecTest.kt` (3 catalogue pins extended).
- `core/spec/.../BundledSources.kt` (+8 entries); 16 new resource files under looks/{ocean,
  sunset,forest,neon-night,retro,minimal-grey,midnight-blue,sand}/. Wallpapers made by
  gen_wallpapers.py (kept OUTSIDE the repo, at /home/z/my-project/scripts/).
- `feature/manage/.../ManageScreens.kt` (+DebugCard), strings.xml (+10).
- `feature/launcher/.../MakeItYoursScreen.kt` (Themes page), strings.xml (+13).
- `HANDOFF.md` — this file.

## 4. Tested — and not

**Green in CI (full `./gradlew check` minus the two standing exclusions) at this session's
commits:** DebugOff golden, readBack wifi logic, Manage debug-off machine behaviour, SetTheme
columns override, the 8 new themes' decode/caps, launcher/curtain rebuild + pin verify.

**NOT tested by anyone:** anything on a real TV (the look flow — the project's whole point —
the new debug-off on the MiTV-AXFR0, the Themes page on a real phone); a literal fresh-clone
`./gradlew check` without the rebuild step (believed green: committed pins are the committed
assets' hashes); Roborazzi goldens for the new page; the play flavour.

## 5. Next release (unchanged)

Bump versionCode/versionName; if the launcher version changed also bump
`third_party/.../app/build.gradle` AND `LauncherPinTest.kt` literals; rewrite
`docs/release/RELEASE-NOTES.md`; push main; `workflow_dispatch` FIRST, wait green; then tag
`vX.Y.Z` (the tag build publishes); verify the APK sha256 against the notes.

## 6. Open items

1. Prove the look fix on the MiTV-AXFR0 (checklist 4-6); the Copy error text starts any debugging.
2. The debug-off on the real TV (checklist 3).
3. Optional: a real accent key in the launcher; a standalone dock-size control; Themes-page
   goldens; the write-template shell test.
4. LauncherPinTest/SignerAndWifiTest pin version+signer in literals — update on every launcher bump.

## 7. THE 0.6.0 RELEASE IS OUT (end-of-session update)

- **Green CI:** `5244978` on main (workflow_dispatch run 49612492317) and the same commit tagged
  `v0.6.0` (tag push run 49614659120) — both GREEN, full `./gradlew check` minus the two standing
  exclusions, launcher/curtain rebuild + pin verify, APK built and signed.
- **Release:** https://github.com/uutkarssh/Tv-clean-/releases/tag/v0.6.0 — `app-full-release.apk`,
  8,611,611 bytes, **SHA-256 `218d4ced6749a947d69ad1faffc553b8d557d96cf3d58c5d30ff633056e2bdbc`**
  (in the notes, re-verified by downloading the asset and hashing it: exact match).
- **Signer verified independently:** the APK's v2 signer certificate hashes to
  `4350d638aedb757c1cd0907c5b2e6726f5c1ebf205fd60189bbe08f42f9ca31e` — the fork's release key, the
  same value as PinnedLauncher/PinnedCurtain.SIGNER_SHA256 in the committed Pins.kt, so the phone
  app updates in place over 0.5.1 and both TV apps keep one signer. v2+v3 only, no v1, as before.
- **The fix commits after the first HANDOFF write:** `1df84f9` (a stray top-level brace my
  themePreview patch left — the CI compile error), `7bcb169` (the 52-debug-off golden must be
  exactly GoldenText.render's output: the title comment line comes from the case, extra prose
  lines are not part of it; state() is a test-local helper, and the columns test needed the TV's
  installed-launcher record), `5244978` (two catalogue pins: minimal-grey carried a wallpaper.jpg
  while its config said wallpaper false — the file is removed, the theme is honestly "no picture";
  ConfigDifferentialTest's matrix is now 125 docs / 125 applied, 25 bundled looks). Every one of
  those was found by CI, fixed, and the fix proven by the next green run.
- **NOT changed by any of this:** the app IDs, the install-beside rule, the signing key (the same
  GitHub secrets, never rotated, never committed), the safety rules, no ads/tracking/new
  permissions. Nothing has still been run on a real TV — the look fix, the new debug-off and the
  Themes page are all CI-proven only. `docs/test-checklist.md` is the next step.

## 8. Environment (new sandbox)

Token: given in chat, kept at `/home/z/my-project/.token` (never printed/committed; sandbox
recycled between messages — a NEW session needs it re-sent). `/home/z/my-project/bin/gha` is a
curl wrapper for the GitHub API. Build only on Actions; the sandbox has no Android SDK. Green
reference runs: 49600743609, 49600728556 (b1729c2), 49602096458 (e1028e8).
