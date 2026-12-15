# Tv-clean v0.6.0

## What changed
- **Debugging really switches off now.** On Xiaomi Android 11 TVs (MiTV-AXFR0 and similar) the
  Finish step left `persist.adb.tcp.port` set, so adbd kept listening on port 5555 after USB
  debugging was turned off. The switch-off now also resets that property, reads both
  `adb_enabled` and `adb_wifi_enabled` (wireless debugging) back before believing "off", and
  Manage shows a **Debugging on the TV** card with the recorded state, the checked result
  ("Debugging is off. Port 5555 is closed."), and a **Turn debugging off now** button you can
  tap at any time. The same button runs after every job; the TV is never left without a home
  screen — the switch-off never touches the Home setting.
- **A Themes page in Make it yours.** Every bundled theme as a card with a live preview drawn
  from the same bytes a push would send, and a one-tap **Apply**. Six new themes this release
  plus the two you have: **Ocean, Sunset, Forest, Neon Night, Retro, Minimal Grey, Midnight
  Blue, Sand** (all original artwork made for this fork, bundled in the APK, no internet
  needed), alongside Mono Lime, Pure Black, Paper, Diwali lights, Cricket Night, Monsoon and
  the rest. Simple customisation on the page: wallpaper on or off, apps in a row (4-6), the
  clock style (on the Widgets page), and **Reset to default** (Mono Lime, no picture). Every
  apply is the same guarded write the Look sheet uses: a failure keeps the TV's current look
  and the card names the exact failed step with the TV's answer and the Copy error button.
- **A fresh clone passes the tests** (the 10.1 wart): the rebuilt curtain and launcher assets
  and their pins are committed to main, both carrying the fork's one release key.
- Stale docs cleaned: the README's signer section shows this fork's key
  (`4350d638...`), `docs/phone-steps.md` is gone, and DECISIONS.md no longer says the token
  never arrived.

## What did NOT change
- The app ids, the install-beside rule, the signing key, the safety rules (disable-only, no
  system uninstalls, the Home checks, backup and undo), no ads, no tracking, no new permissions.
- The look-bug fix of v0.5.1 is unchanged — and it is still **not proven on your TV**. Nothing
  in this release was tested on a real TV; everything is unit tests and CI only.

## How to install
Install over v0.5.1 (same key): download `app-full-release.apk` below, open it, allow the
update. Your TVs, docks and choices are kept.

## How to go back
Uninstall the update or install the v0.5.1 APK again; on the TV, Settings > Apps > default apps
> Home screen chooses the old home screen any time. Everything the app changed can be undone
from the app itself (Undo everything, Restore point).
