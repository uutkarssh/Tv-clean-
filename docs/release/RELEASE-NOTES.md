# Tv-clean v0.5.1

## What changed
- **The look bug fix**: on Xiaomi Android 11 TVs (MiTV-AXFR0 and similar), a look (wallpaper or
  theme) often never reached the TV. The home screen's file provider now writes into the launcher's
  own private storage, which no firmware can lock; the phone retries the write and falls back more
  robustly; and if a look ever fails again, the card on the phone shows the exact failed step and
  the TV's answer, with a **Copy error** button.
- **New design** (Mono Lime): near-black charcoal, thin 1px lines, one electric-lime accent,
  Inter Tight for headings and body, JetBrains Mono for small labels, pinstripes behind the clock,
  flat 6dp panels, 2dp lime focus border with a small scale-up.
- **Six original themes**: Mono Lime (default), Pure Black, Paper, Diwali Gold, Cricket Night,
  Monsoon — each with a preview in the app's theme picker.
- The app installs beside the original app (`com.uutkarssh.tvclean`), and the new home screen
  installs beside the current one (`com.uutkarssh.tvhome`): nothing you have now is replaced.

## How to install (on the TV, from your phone)
1. Install this APK on your phone (it installs beside the old app; keep both or remove the old one later).
2. Open Tv-clean, connect to the TV (same steps as before: TV's debugging on, allow the phone).
3. Run the setup it offers: it installs the NEW home screen beside the old one and switches Home
   to it. Your current home screen is never removed.
4. Send a look. If it fails, the card now says exactly what the TV answered.

## How to go back
- In the app: Home screen -> put the old home screen back (the app's own undo), or
- On the TV: Settings -> Apps -> default apps -> Home screen -> choose the old one,
- Uninstall "Tv-clean home" from the TV's app list any time; the old home screen stays.

## Not tested
Everything here is verified by unit tests and shell-level tests of the send command, not on a
real TV. The test checklist is in docs/test-checklist.md — please try it and send screenshots.
