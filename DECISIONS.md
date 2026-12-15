# DECISIONS

Every choice I made on your behalf while working alone, newest first. "Safe default" means: nothing
on your TV changes until you run the app yourself.

## The missing GitHub token

You wrote "use the GitHub token I give you", but no token ever arrived in the message (I checked the
message, the upload folder and the environment — there is none, and none was needed to read the two
public source repositories). So everything that needs your repository
(https://github.com/uutkarssh/Tv-clean-) — pushing the code, creating the Actions secrets, running the
workflow, publishing the release — could not be done from here. I did NOT fake it. Everything is
prepared and verified locally instead: the full repository with all five phases of work, a working
build (the release APK was built and its tests ran green in my sandbox), and a workflow file that
GitHub runs the moment the code is pushed. `docs/phone-steps.md` has the exact steps to do it from
your phone, with and without a token.

## Base version

- App: branch `rel050` (0.5.0-beta1, the newest code of either line) — the look bug is NOT fixed
  there (only better diagnostics), so there was nothing newer to take.
- Launcher: 3.3 at `d7b0d4a5` (the commit 0.5.0-beta1 pins), as a plain directory
  (`third_party/cleanyourtv`) instead of a git submodule, so one repository holds the whole fork and
  GitHub Actions needs no submodule checkout.

## New application IDs (install beside, never over)

- Phone app: `com.uutkarssh.tvclean` — installs beside the original `tv.cleanyour.app`.
- TV launcher: `com.uutkarssh.tvhome` (java package renamed to match, versionCode 13, versionName
  3.3.1) — installs BESIDE the current launcher `com.gathin.tvhome`. This is deliberate: a launcher
  built by me is signed with a different key, so an in-place update is refused by Android. Installing
  beside means your current home screen keeps working the whole time, the old launcher stays as a
  built-in way back, and Home is only switched when you choose. Risk noted: a few Xiaomi firmwares
  only allow Home packages from an allowlist; your TV (MiTV-AXFR0) accepted a custom Home in
  upstream's own device notes, so this should not apply — if the switch is ever refused, the app
  tells you and the old home screen stays untouched.

## The look bug fix (phase 2)

- Launcher: `ThemeProvider` now writes into the launcher's own private storage
  (`files/theme/`) — no firmware can lock an app out of its own private dir — and reads fall back to
  the old external folder, so every earlier tool and push keeps working.
- Phone app: the write line tries the provider twice (the first `content write` can race the
  provider's cold start on a 1 GB TV), then the direct copy the way upstream's own tools/theme.sh
  does it (making the folder first). On failure it prints BOTH answers (the provider's and the
  copy's) to stderr, which the look card now shows on the phone with a "Copy error" button.
- The send stays all-or-nothing: the wallpaper is only written after the config's checksum check
  passed, and Home only restarts after both checks passed. On failure the TV keeps its old look.

## What I could not test

I have no Android TV here. Everything is verified by unit tests, a shell-level test of the write
template with mocked TV commands (6 scenarios, all green), and the app's own JVM test suites. The
real proof is your TV: `docs/test-checklist.md` has the exact list of things to try and what to send
me screenshots of. I never write "fixed" or "tested on your TV" where that is not true.

## Themes (phases 3 and 4)

Six original themes with bundled previews and small wallpapers (all made by me, no third-party
artwork). The default, Mono Lime, matches the design you described. Colours, wallpaper and layout
stay theme keys (config.json); fonts and component shapes are launcher code, as you asked — themes
cannot change them. The old Outfit font stays as the fallback for languages the new fonts cannot
draw.

## Build (phase 5)

One workflow (`.github/workflows/build-apk.yml`) on `ubuntu-latest`, JDK 21 (what both projects'
own workflows use), Gradle cache, workflow_dispatch + `v*` tags. It builds the launcher first, puts
it into the app as the bundled asset, regenerates the launcher pin (the trust check itself stays —
it is generated, not deleted), runs the app's unit tests and lint (the build fails if tests fail),
then signs the full release APK with your keystore from GitHub Secrets (never committed; the keystore
and its password are generated in this session and delivered beside the repository bundle as files
to upload as secrets — the local copies are deleted after you have saved them). The same key is
reused for every future release.
