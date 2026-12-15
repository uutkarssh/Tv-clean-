#!/usr/bin/env bash
# Build the fork's launcher, put it into the app as the bundled asset and regenerate the launcher
# pin (Pins.kt) from the built APK. The trust check itself stays: it fails the build when the asset
# on disk ever differs from the pinned bytes.
set -euo pipefail
cd "$(dirname "$0")/.."
( cd third_party/cleanyourtv/launcher && ./gradlew --no-daemon assembleRelease )
cp third_party/cleanyourtv/launcher/app/build/outputs/apk/release/app-release.apk \
   android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk
python3 scripts/regen_pin.py
./gradlew --no-daemon :core:trust:verifyLauncherPin
