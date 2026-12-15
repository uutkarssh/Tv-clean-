# HANDOFF — Tv-clean, state of the fork at v0.5.1

Written 2026-12-15, after the v0.5.1 release went out. Read this file alone and you can continue
the work. It is honest: where something was never tested on real hardware, it says so.

---

## 0. Read this first

- **The pipeline is done and green.** One GitHub Actions workflow builds the two TV apps, signs
  them, runs the full test suite, builds and signs the phone APK, and publishes releases on
  `v*` tags. Latest release: **v0.5.1** (2026-12-15), APK verified.
- **The actual goal is NOT yet proven.** Everything exists to fix "Your look didn't reach the
  TV" on a Xiaomi/Redmi **MiTV-AXFR0 (Android TV 11, 1 GB RAM)**. The fix is implemented and
  unit-tested, but **no one has ever run it on that TV.** That is next step #1.
- **The signing key exists ONLY as the GitHub Actions secret `CYT_RELEASE_KEYSTORE_B64`.** The
  local sandbox copies were wiped (see §14). If you still have the keystore file anywhere
  (email, phone, cloud), save a backup — with a new key, Android would treat the apps as new
  ones and updates would not install over the current builds.
- **One known wart, do not trip over it:** on a fresh clone, `:core:trust` and `:core:probe`
  tests FAIL (the committed curtain APK is upstream's, signed with upstream's key, while the
  launcher is signed with this fork's key — the "one signer for both TV apps" rule). CI is green
  because the workflow rebuilds BOTH apps before the tests. Details and the fix in §10.1.

## 1. What this project is

A personal fork for one TV (MiTV-AXFR0) of two upstream MIT-licensed projects:

- **Phone app**: [cleanyourtv-app](https://github.com/udhaykumarbala/cleanyourtv-app) by
  udhaykumarbala — based on its `rel050` branch (0.5.0-beta1). The app on the phone cleans the
  TV over Wi-Fi (ADB), shows the plan, and can install a new home screen.
- **TV launcher**: [cleanyourtv](https://github.com/Gathin23/cleanyourtv) by Gathin23 — the
  launcher 3.3 at commit `d7b0d4a5`, vendored at `third_party/cleanyourtv` as a **plain
  directory** (NOT a git submodule), so one repo holds the fork and Actions needs no submodule
  checkout.

The fork: fixes the look bug (§9.1), redesigns the phone app and the TV home screen in the
"Mono Lime" minimal developer-tool style, adds six original themes, and installs **beside**
the originals (new app IDs). Repository: **https://github.com/uutkarssh/Tv-clean-** (public).

## 2. Where everything is

| What | Where | State |
| --- | --- | --- |
| This handoff | `HANDOFF.md` (repo root) | current |
| Decision log | `DECISIONS.md` | **partly stale**: "The missing GitHub token" section describes a state before the token arrived; the token DID arrive later, everything WAS pushed, secreted, built and released |
| README | `README.md` | fork note on top (accurate); body is upstream's README kept as-is — its "Check the download" section shows **upstream's** signer SHA-256 (`eaf7af38…`), not this fork's |
| Release notes | `docs/release/RELEASE-NOTES.md` | what v0.5.1 says; reused by the release step (with the APK's SHA-256 appended) |
| Test checklist | `docs/test-checklist.md` | the 10 things to try on the TV — the next step |
| Publish-from-phone guide | `docs/phone-steps.md` | **stale** (written when the token was missing; no longer needed) |
| Mockups | `design/mockups/*.png` | six theme previews |
| Theme assets | `core/spec/src/main/resources/tv/cleanyour/core/spec/looks/` | config.json + wallpaper.jpg per look |
| Pins (trust) | `core/trust/src/main/kotlin/tv/cleanyour/core/trust/Pins.kt` | see §4.3 |
| Build scripts (fork's) | `scripts/rebuild-launcher-pin.sh`, `scripts/regen_pin.py`, `scripts/sign-release.sh` | see §5 |
| Workflow | `.github/workflows/build-apk.yml` | green, see §5 |
| Upstream scripts | everything else in `scripts/` (build-*-on-forge.sh, verify-release.sh, …) | untouched upstream code, needs a "forge" server that does not exist here |

**Latest release: https://github.com/uutkarssh/Tv-clean-/releases/tag/v0.5.1**
Asset `app-full-release.apk`, 8,487,302 bytes,
SHA-256 `6bbd80936b20cb4648d0b82a06c1731ecc3fd9cd185619b5c269932f1c04f969`
(verified: downloaded and hashed after publishing).

## 3. Identity, versions, and what installs where

Everything installs BESIDE the originals — nothing the user has is replaced:

| App | applicationId | versionCode / Name | Signs with |
| --- | --- | --- | --- |
| Phone app (this fork) | `com.uutkarssh.tvclean` (namespace `tv.cleanyour.app`) | 33 / 0.5.1 (flavour `full`; a `play` flavour exists, unused) | fork release key |
| TV launcher (rebuilt) | `com.uutkarssh.tvhome` (java package renamed from `com.gathin.tvhome`) | 13 / 3.3.1 (upstream 3.3 was 12) | fork release key |
| TV curtain (rebuilt) | `tv.cleanyour.curtain` (upstream's own package) | 1 / 0.1 | fork release key |
| Originals (upstream, on the user's phone/TV) | `tv.cleanyour.app`, `com.gathin.tvhome` | — | upstream keys |

Deliberate choice (DECISIONS.md): an in-place update is impossible across signing keys, so
install-beside keeps the current home screen working the whole time; Home is only switched
when the user chooses. Risk noted there: a few Xiaomi firmwares allowlist Home packages —
upstream's device notes say MiTV-AXFR0 accepted a custom Home, but **this build has not been
tried** (§10.3).

## 4. Signing setup

### 4.1 The key
- One keystore, one key, alias `tvclean`, generated in the first working session.
- **Certificate SHA-256 (this is the fork's TV-app signer, pinned in `Pins.kt`):**
  `4350d638aedb757c1cd0907c5b2e6726f5c1ebf205fd60189bbe08f42f9ca31e`
- **Where it lives now: ONLY in GitHub Actions secrets** (the sandbox copies were wiped):
  `CYT_RELEASE_KEYSTORE_B64` (keystore, base64), `CYT_RELEASE_KEYSTORE_PASSWORD`,
  `CYT_RELEASE_KEY_ALIAS` (`tvclean`), `CYT_RELEASE_KEY_PASSWORD`. All four are set; do not
  rotate them.
- The phone APK is signed with the same key by `scripts/sign-release.sh` (apksigner defaults).

### 4.2 How each APK is signed
- **Launcher and curtain**: built, then signed with `apksigner`, **v2 + v3 only (v1 disabled)**
  — exactly how upstream signed them, because `SignerAndWifiTest.onlyACertificateTheTvVerifiedCounts`
  reads one certificate per scheme from the APK Signing Block. Done inside
  `scripts/rebuild-launcher-pin.sh` on every CI run.
- **Phone APK**: unsigned `assembleFullRelease` output, then `scripts/sign-release.sh` signs
  with apksigner (default schemes) from the secrets.

### 4.3 The pin system (upstream's design, kept intact)
`Pins.kt` pins the two bundled TV APKs (sha256, size, version, signer). Gradle tasks
`:core:trust:verifyLauncherPin` / `verifyCurtainPin` fail the build if the asset on disk
differs from the pin. `scripts/regen_pin.py` rewrites the pins from the freshly built APKs
after every CI build (patches `PinnedLauncher` and `PinnedCurtain` separately — they share
constant names, see §9.5). Committed values today:

- `PinnedLauncher`: 13 / 3.3.1 / size 931961 / sha `72ba7883e0c0498f…26ef8ff` / signer `4350d638…` (fork key) — matches the committed launcher asset.
- `PinnedCurtain`: 1 / 0.1 / size 65955 / sha `eb21e112…4651662e` / signer `57641815…505132` (**upstream's** key) — matches the committed (upstream) curtain asset, but violates the one-signer rule together with the launcher's pin → §10.1.

Two tests pin values in literals and must be updated whenever the launcher version or key
changes: `core/trust/…/LauncherPinTest.kt` (`13L`, `"3.3.1"`) and
`core/probe/…/SignerAndWifiTest.kt` (`k1` = the fork signer).

## 5. The GitHub Actions workflow (`.github/workflows/build-apk.yml`)

`ubuntu-latest`, JDK 21 (Temurin), gradle/actions cache. Triggers: `workflow_dispatch` and
push of `v*` tags. Steps, in order:

1. checkout, setup-java, setup-gradle
2. **Decode the release keystore** — `CYT_RELEASE_KEYSTORE_B64` → `$RUNNER_TEMP/tv-clean-release.keystore`
3. **Build the TV apps and update their pins** — `bash scripts/rebuild-launcher-pin.sh`:
   builds the launcher (its own Gradle 8.9 wrapper in `third_party/cleanyourtv/launcher`),
   copies it into `android/platform/src/main/assets/bundled/`, re-signs it v2+v3, builds
   `:tv:curtain`, signs it with the same key, runs `regen_pin.py`, then both verify pin tasks.
   The keystore path is passed as `${{ runner.temp }}/…` — **never** `${{ env.HOME }}`, which
   is EMPTY in a step's `env:` block (that bug caused silent debug-signing; §9.4).
4. **Unit tests and lint** — `./gradlew check -x :e2e:emulatorTest -x verifyRoborazziDebug -x recordRoborazziDebug`
   (a failed test fails the build; the e2e emulator suite and Roborazzi golden comparison are
   excluded — they need an emulator/goldens, §12)
5. **Build the full release APK** — `./gradlew :app:assembleFullRelease`
6. **Sign the release APK** — `scripts/sign-release.sh` (finds the `*-unsigned.apk`, signs from secrets)
7. **The APK's SHA-256** — captured to an output and echoed
8. `actions/upload-artifact` (name `release-apk`)
9. **Publish the release (tag builds only)** — `gh release create` from
   `docs/release/RELEASE-NOTES.md` with the SHA-256 appended, attaching the APK.

Green runs to trust as reference: main `49501602573`, tag `49504299231` (v0.5.1).

## 6. How to make the next release

1. Bump `versionCode`/`versionName` in `app/build.gradle.kts` (currently 33 / "0.5.1").
2. If the bundled launcher version changed: bump it in
   `third_party/cleanyourtv/launcher/app/build.gradle` **and** the literals in
   `LauncherPinTest.kt` (13L / "3.3.1").
3. Rewrite `docs/release/RELEASE-NOTES.md` (it is used verbatim by the release step).
4. Commit, push to `main`, then **run a `workflow_dispatch` build first** and wait for green
   (this catches the fresh-clone-invisible problems; the rebuild step keeps the runner tree
   consistent even when the committed tree is not, §10.1).
5. `git tag vX.Y.Z && git push origin vX.Y.Z` — the tag build publishes the release.
6. Verify: download the APK, check `sha256sum` equals the release notes' SHA-256.

## 7. Every change, file by file

The fork is 9 commits on top of nothing (the first commit is the import). `git log --name-status`
gives the same list. Base commit first, then chronologically.

### 9cdc37d — Base: CleanYourTV app 0.5.0-beta1 (rel050) with the launcher (3.3, d7b0d4a5) in-tree
The whole upstream tree of both projects plus the fork's foundational changes, in one commit
(made after the work, so the fork delta is not a separate diff; the delta is exactly what
`cd99b9c`'s commit message + DECISIONS.md enumerate, quoted/summarised here):
- `build-logic/convention/…/AndroidConventionPlugins.kt` — phone `applicationId` changed to
  `com.uutkarssh.tvclean` (namespace kept `tv.cleanyour.app`, so every upstream file keeps
  compiling).
- The launcher vendored at `third_party/cleanyourtv/` with its java package renamed
  `com.gathin.tvhome` → `com/uutkarssh/tvhome` throughout, and
  `third_party/cleanyourtv/launcher/app/build.gradle`: `applicationId com.uutkarssh.tvhome`,
  version bumped 12/"3.3" → 13/"3.3.1", and a release `signingConfig` reading
  `TVCLEAN_KEYSTORE_FILE/PASSWORD`, `TVCLEAN_KEY_ALIAS` (`tvclean` default), `TVCLEAN_KEY_PASSWORD`
  from the environment, falling back to the debug key when absent (the fallback is why the CI
  bug in §9.4 was silent).
- **The look-bug fix (phase 2), the heart of the fork:**
  - `third_party/…/tvhome/ThemeProvider.java` — writes looks into the launcher's **own private
    storage** (`files/theme/`), which no firmware can lock an app out of; reads answer the
    private copy first and fall back to the old external folder; deletes take both places.
  - `third_party/…/tvhome/Config.java` — reads the overlay, wallpaper, collection and revision
    token private-copy-first (`pickThemeFile` / `collectionImages`).
  - Phone side: the `THEME_PROVIDER` write line (in `:core:ops`' command template, `RunLines`)
    tries the provider **twice** (a cold provider races the first `content write` on a 1 GB
    TV), then falls back to the direct copy the way upstream's `theme.sh` does it (making the
    folder first); on failure it prints **both** answers (`provider: …; copy: …`) to stderr.
  - The look card in `feature/manage/…/ManageScreens.kt` (+ its `strings.xml`) names the failed
    step and the TV's answer, with a **Copy error** button (`RunLines.lookStop`;
    `OpenWrite.failedStep/failedAnswer/copyError`).
  - The send stays all-or-nothing: wallpaper only after the config checksum passed; Home only
    restarts after both checks passed.

### cd99b9c — Look bug fix (docs)
- `DECISIONS.md` (new) — the decision log (read it; its "missing token" section is now stale).
- `README.md` — replaced upstream's header with the fork's header (what this fork is, credits,
  install-beside statement). The rest of the README is upstream's, kept.

### a56a921 — Design: Inter Tight + JetBrains Mono, charcoal palette, lime focus, pinstriped header, six themes
- Fonts bundled under `third_party/…/launcher/app/src/main/res/font/` (`intertight*.xml/.ttf`,
  `jetbrainsmono*.xml/.ttf`) and `ui/design/src/main/res/font/` (`cyt_intertight.ttf`,
  `cyt_mono.ttf`); OFL licence files in `third_party/cleanyourtv/launcher/FONT-LICENCES/` and
  later `ui/design/FONT-LICENCES/`. Upstream's Outfit stays as the fallback family for
  languages the new fonts cannot draw (`values-vi/fonts.xml` untouched for it).
- Launcher look: `drawable/pill_bg.xml`, `tile_bg.xml` + new `tile_focus.xml`, `tile_state.xml`,
  `pinstripe_tile.xml`, `pinstripe_tile_png.png` (6dp flat tiles, 2dp lime focus border with
  1.05 scale-up, pinstriped header), `layout/activity_main.xml`, `layout/item_app.xml`,
  `AppAdapter.java` (tile metrics), `values/fonts.xml`.
- Phone palette: `ui/design/…/theme/Color.kt` (#141416 bg, #1E1E21 surfaces, #2C2C30 lines,
  #EDEDEF text, #9B9BA3 secondary, #CCFF00 accent) and `Type.kt`.
- Six original looks under `core/spec/…/looks/`: `mono-lime` (default), `pure-black`, `paper`,
  `monsoon`, `cricket-night`, plus upstream's `diwali` reworked — each with `config.json`,
  preview and small wallpaper (<300 KB, 1280x720); registered in the catalogue via
  `core/spec/…/BundledSources.kt`.
- Deleted `ui/design/src/main/res/font/cyt_outfit.ttf` (replaced).

### d2d20cd — Quality pass: two launcher bugs fixed, themes corrected, pins and tests green
- **Two launcher bugs** (found by the differential tests): `third_party/…/tvhome/Config.java` —
  `syncThemeChoices`' arguments were swapped (config into the revision parameter) and the
  `'own'` flag tested the external file after the fallback, so every push read the external
  copy directly and skipped the pre-mount write. Both fixed; `TileFitTest.java` updated.
- Theme corrections: upstream's **Diwali** look restored as `looks/diwali/` (my earlier theme
  renamed to `diwali-lights` — the release notes call it "Diwali Gold"); theme `config.json`s
  rewritten with the launcher's real keys; unused `preview.png`s dropped (previews now live in
  `design/mockups/`); `wallpaper.jpg`s refreshed for diwali, cricket-night, monsoon.
- Vendored launcher copies (`core/spec/src/test/java/com/uutkarssh/tvhome/**` — v27/pinned/
  previous reference builds) regenerated from their upstream commits with only the package
  line renamed, digests recomputed; `ConfigDifferentialTest`, `LauncherConfigCodecTest`,
  `LookDifferentialTest`, `LookGatesTest` updated to match.
- Pinning: `Pins.kt` now pins the fork-built launcher (13/3.3.1/931961/`72ba7883…`,
  signer `4350d638…`), asset `cleanyourtv-launcher.apk` replaced with the fork build;
  `PinnedCurtain` left at upstream's (see §10.1 for the consequence).
- `app/build.gradle.kts` — version 33 / "0.5.1".
- `feature/manage/…/ManageScreens.kt` — look card compile fixes (Text import, null-safe
  step/answer).
- New fork scripts: `scripts/rebuild-launcher-pin.sh`, `scripts/regen_pin.py`,
  `scripts/sign-release.sh`; new `.github/workflows/build-apk.yml` (first version);
  new `docs/release/RELEASE-NOTES.md`, `docs/test-checklist.md`, `docs/phone-steps.md`.
- Font tidy-up: `jetbrainsmono.ttf` → `jbmono.ttf` (+ `jbmono_medium.xml`), new
  `intertight_extralight.xml`, deleted `jetbrainsmono.xml`; licences moved
  `ui/design/src/main/res/font/` → `ui/design/FONT-LICENCES/`; `layout-iw/activity_main.xml`
  for the Hebrew layout.
- Suite results at that commit (local sandbox): launcher 320, core:spec 203, core:flows,
  ui:design, feature:manage, feature:launcher — all green.

### 35edc40 — Mockups: the six themes' preview images in `design/mockups/`
- `cricket-night.png`, `diwali-lights.png`, `mono-lime.png`, `monsoon.png`, `paper.png`,
  `pure-black.png` (new; also copied to the delivery folder of the session).

### 0d080fc — regen_pin.py: patch only PinnedLauncher
- `scripts/regen_pin.py` — the pin patterns (`VERSION_CODE`, `SIZE`, …) match BOTH objects in
  `Pins.kt`, so the assert-exactly-one crashed on CI. Now splits the file at
  `object PinnedCurtain` and patches the launcher part only.

### 2153b93 — CI fixes: the fork's launcher signer in :core:probe, and the keystore path on the runner
- `.github/workflows/build-apk.yml` — keystore path changed from
  `${{ format('{0}/…', env.HOME) }}` (empty in a step `env:` block → silent debug-key
  fallback) to `${{ runner.temp }}/…`; decode step writes to `$RUNNER_TEMP`.
- `core/probe/…/SignerAndWifiTest.kt` — `k1` (the signer the tests pin for both bundled TV
  APKs) changed from upstream's key to the fork's `4350d638…`.

### 4114650 — One signer for both TV apps: rebuild the curtain with the fork key too
- `CurtainPinTest.oneSignerForBothTvApps` enforces upstream's rule (RFC-CURTAIN-1) that BOTH
  TV apps carry ONE signer; keeping upstream's curtain broke it.
- `scripts/rebuild-launcher-pin.sh` — now also builds `:tv:curtain:assembleRelease`, signs the
  unsigned curtain with the same keystore (v2+v3), installs it as the bundled asset;
  `scripts/regen_pin.py` — also rewrites `PinnedCurtain` (size/sha from the fresh asset,
  signer := the launcher's).
- `SignerAndWifiTest.kt` — one `k1` for both bundled APKs again; `LauncherPinTest.kt` — pins
  `13L` / `"3.3.1"`.
- `.github/workflows/build-apk.yml` — step renamed "Build the TV apps and update their pins".

### 975c381 — Sign the launcher v2+v3 with apksigner, exactly as upstream did
- `scripts/rebuild-launcher-pin.sh` — the launcher's Gradle signing config signs v1+v2 by
  default, so the certificate appeared once (not once per scheme) in the APK Signing Block
  and `onlyACertificateTheTvVerifiedCounts` failed. The script now re-signs BOTH TV apps with
  `apksigner --v1-signing-enabled false --v2… true --v3… true` via a `sign()` helper, and
  fails loudly when the keystore env is missing.

## 8. What was only read, never modified

- **All of upstream's code outside the files listed above**: `core/ops`, `core/engine`,
  `core/planner`, `core/session`, `core/backup`, `core/registry`, `core/model`, `adb/*`,
  `android/*` (except the bundled assets), `feature/connect`, `feature/setup`,
  `feature/modules`, `feature/launcher`, `feature/backup`, `e2e`, `benchmark`, `site`,
  `testing/*`, `tools`, `build-logic` (except the one line in §7), and the whole of
  `third_party/cleanyourtv` outside the launcher's res/config/font files named above —
  including the curtain module's sources (`tv/curtain/**`, rebuilt but never edited).
- Upstream's docs: `CHANGELOG.md`, `CONTRIBUTING.md`, `PRIVACY.md`, `SECURITY.md`,
  `THIRD-PARTY-NOTICES.md`, `docs/**` (except the three fork docs), `LICENSE`.
- Upstream's `scripts/**` (the forge/fdroid/emulator scripts — unusable here, no forge server).
- The two upstream GitHub repositories during the fork work (read for the import and the
  device notes about MiTV-AXFR0); GitHub's API (runs, logs, releases) during the CI fixing.

## 9. Bugs fixed

1. **The MiTV-AXFR0 look bug (the reason this fork exists).** Symptom: "Your look didn't reach
   the TV" — sending a theme or wallpaper often did nothing on Xiaomi Android 11 firmware.
   Cause (diagnosed from upstream's code and the TV's behaviour): the write went through a
   file provider into an external folder the firmware can lock down, and the first `content
   write` can race the provider's cold start on a 1 GB TV. Fix: the launcher now reads/writes
   its own private `files/theme/` (no firmware can lock an app out of it, external kept as
   fallback), the phone retries and falls back to the direct copy, and any failure now shows
   the exact step and the TV's answer with a Copy error button. **Status: implemented,
   unit-tested; NOT verified on the TV.**
2. **`syncThemeChoices` swapped arguments** and **`'own'` flag order** in the launcher's
   `Config.java` (found by the differential tests) — every push read the external copy and
   skipped the pre-mount write. Fixed.
3. **The look card did not compile** against the new step/answer fields (Text import,
   null-safety). Fixed.
4. **CI: launcher debug-signed on runners** — `${{ env.HOME }}` is empty in a step's `env:`
   block, so the keystore path was wrong and the launcher's signing config silently fell back
   to the runner's random debug key (a different one each run!). Fixed with `${{ runner.temp }}`.
5. **CI: `regen_pin.py` crashed** — the pin regexes matched both objects in `Pins.kt`.
   Fixed by splitting at `object PinnedCurtain`.
6. **CI: curtain signer mismatch** — the one-signer-for-both-TV-apps rule; the curtain is now
   rebuilt and signed with the fork key every run.
7. **CI: launcher signed v1+v2** instead of upstream's v2+v3 — the per-scheme certificate test
   failed. Fixed by re-signing with apksigner.

## 10. Bugs and warts still open

1. **Fresh clone fails `:core:trust` / `:core:probe` tests.** The committed curtain asset +
   `PinnedCurtain` are upstream's (signer `576418…`), the committed launcher pin is the fork's
   (`4350d638…`), and `oneSignerForBothTvApps` + `SignerAndWifiTest.signerOfTheBundledApks`
   compare them. CI is green only because the workflow rebuilds both TV apps first. **Fix
   when wanted**: run the workflow's rebuild step, then commit the two refreshed assets +
   `Pins.kt` back to main (a small commit-back step, or once by hand from a runner artifact).
   Until then: never run `./gradlew check` on a fresh clone without
   `bash scripts/rebuild-launcher-pin.sh` first (needs the keystore env).
2. **The look fix is unproven on real hardware** — the project's whole point. No TV was ever
   connected to any of this. See §13, step 1.
3. **Home-switch allowlist risk** (DECISIONS.md): if MiTV-AXFR0's firmware ever refuses the
   Home switch, the app is designed to say so and leave the old home screen untouched — but
   this path is untested.
4. **README's "Check the download"** section still shows upstream's signer `eaf7af38…` and
   upstream download links/badges. The fork's signer is `4350d638…` (and the phone APK's
   release notes carry the per-release SHA-256). Cosmetic, but confusing.
5. **Stale docs**: `docs/phone-steps.md` (obsolete), the "missing token" section of
   `DECISIONS.md`, and the versionCode comment in `app/build.gradle.kts` (it explains
   upstream's 32/33 numbering; the fork took 33 for 0.5.1).
6. **`scripts/test_write_template.sh`** (the 6-scenario shell test of the write template,
   mentioned in `cd99b9c`'s message) was never committed and was lost with the sandbox. The
   write template itself is covered by the `:core:ops` tests; recreate the shell test only if
   the write path changes again.
7. **`LauncherPinTest`/`SignerAndWifiTest` pin the launcher version and signer in literals**
   — every launcher bump must update them (§6 step 2).

## 11. Decisions taken (all also in DECISIONS.md unless noted)

1. Install-beside with new IDs rather than in-place updates (signing keys differ; the old
   home screen stays as the way back).
2. Launcher vendored as a plain directory, not a submodule (one repo, no submodule checkout
   on Actions, one history).
3. Base versions: app `rel050` (0.5.0-beta1 — newest line; the look bug is not fixed there,
   so nothing newer to take), launcher 3.3 @ `d7b0d4a5` (what 0.5.0-beta1 pins).
4. Themes change colours, wallpaper and layout only (config.json); fonts and component
   shapes are launcher code, per the user's own requirement. Outfit kept as script fallback.
5. Six original themes, all artwork made for this fork (no third-party images).
6. One signing key for everything, including the curtain (upstream's RFC-CURTAIN-1 rule).
7. The keystore never committed; on CI it lives in secrets only. Locally it was a file under
   `download/keystore/` — wiped, see §14.
8. The workflow regenerates pins at build time instead of committing CI-built assets back
   (keeps history clean; the cost is wart §10.1 — revisit if it bites).
9. v0.5.1 shipped with the e2e emulator suite and Roborazzi golden comparison excluded from
   CI (no emulator on the runner; goldens not regenerated for the new design).
10. This handoff file was written in the last session (2026-12-15).

## 12. What was tested — and what was not

**Tested and green (GitHub Actions runs 49501602573 on main, 49504299231 on the v0.5.1 tag —
same commits as `975c381`):** launcher build + v2+v3 signing, curtain build + signing, pin
regeneration and both verify tasks, the FULL `./gradlew check` (every unit-test suite and lint,
all modules) minus the two exclusions, `:app:assembleFullRelease`, release signing, artifact
upload, release publishing, and — afterwards by hand — the published APK was downloaded and
its SHA-256 verified against the notes.

**Tested earlier in the (now wiped) sandbox, before CI existed:** the same suites as commit
`d2d20cd` lists (launcher 320, core:spec 203, core:flows, ui:design, feature:manage,
feature:launcher), a 6-scenario shell test of the THEME_PROVIDER write template, and a local
`assembleFullRelease` + signed-APK pin verification. Trust/probe test suites were first run
by CI, which found the bugs in §9.4–7.

**NOT tested, by anyone:**
- anything on a real TV — the look flow, the new home screen, the six themes, focus
  behaviour, restart survival, the failure card;
- the e2e emulator suite (`:e2e:emulatorTest`) and the Roborazzi golden comparison
  (`verifyRoborazziDebug`) — excluded on CI;
- the `play` flavour and the benchmark build (not built by the fork at all);
- what the app does on any phone other than by unit test (it installs and runs — the user has
  not reported otherwise — but no manual QA was done).

## 13. Exact next steps (in order)

1. **Install v0.5.1 on the phone** (from
   https://github.com/uutkarssh/Tv-clean-/releases/tag/v0.5.1 — `app-full-release.apk`;
   SHA-256 in the notes) and walk `docs/test-checklist.md` on the MiTV-AXFR0, in order:
   installs beside, connect, home screen switch + TV restart, then Mono Lime, then each theme,
   then "Classic, no picture" back, then the D-pad/focus checks.
2. **If a look fails**: the card now names the failed step and the TV's answer — tap
   **Copy error** and keep that text; it says exactly which layer failed. Start debugging
   from `ThemeProvider.java` (private storage) and the THEME_PROVIDER template in `:core:ops`.
3. If the Home switch is refused (allowlist firmware): the app should say so and leave the old
   home screen working — confirm that is what happens.
4. Report back (screenshots / the copied error text) — the fix loop for the actual TV starts
   from there.
5. Optional clean-ups when the TV work is settled: commit back a rebuilt curtain + pins to
   close §10.1; fix the README signer section; delete `docs/phone-steps.md` and the stale
   DECISIONS section; consider re-enabling Roborazzi goldens for the new design.
6. Next release: §6.

## 14. Environment notes for whoever continues (new sandbox)

- The working sandbox was **wiped** by the provider mid-project (local clone, keystore,
  built APKs, all of it). What survived lives in: the GitHub repository (code), the GitHub
  secrets (key), the release (APK). The delivery folder `download/` was rebuilt with
  `tv-clean-0.5.1.apk`, the mockups, and a README pointing at this state.
- To work on the code again: `git clone https://github.com/uutkarssh/Tv-clean-` (public). To
  push, the user's GitHub token is needed — it was provided in chat once (never print it; it
  lives, if anywhere, at `work/.token` in a surviving sandbox).
- Building locally needs JDK 21 + the Android SDK (build-tools for apksigner) and the keystore
  env from §4 — which no longer exists outside the secrets. In practice: **build on Actions**
  (`workflow_dispatch`), exactly what the workflow was built for.
- Upstream references: `https://github.com/udhaykumarbala/cleanyourtv-app` (branch `rel050`),
  `https://github.com/Gathin23/cleanyourtv` (launcher at `d7b0d4a5`).
