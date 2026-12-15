#!/usr/bin/env bash
# Build the fork's two TV apps, put them into the app as the bundled assets and regenerate their
# pins (Pins.kt) from the built APKs. The trust checks themselves stay: they fail the build when
# the assets on disk ever differ from the pinned bytes.
#
# The launcher signs itself with the keystore from the environment (TVCLEAN_KEYSTORE_FILE etc.;
# a build without it falls back to the debug key, as upstream's did). The curtain has no signing
# config of its own, so it is signed here with the SAME key (RFC-CURTAIN-1: one signer for both
# TV apps, as PinnedCurtain.SIGNER_SHA256 and CurtainPinTest.oneSignerForBothTvApps hold).
set -euo pipefail
cd "$(dirname "$0")/.."

( cd third_party/cleanyourtv/launcher && ./gradlew --no-daemon assembleRelease )
cp third_party/cleanyourtv/launcher/app/build/outputs/apk/release/app-release.apk \
   android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk

# Both TV apps are signed the way upstream signed them: apksigner, v2 and v3 only (no v1) —
# the certificate then appears once per scheme in the APK Signing Block, which the trust
# tests read (SignerAndWifiTest.onlyACertificateTheTvVerifiedCounts).
test -n "${TVCLEAN_KEYSTORE_FILE:-}" && test -s "$TVCLEAN_KEYSTORE_FILE" \
  || { echo "TVCLEAN_KEYSTORE_FILE is missing or empty: the TV apps cannot be signed" >&2; exit 1; }
BT=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort | tail -1)
sign() {  # sign() <in.apk> <out.apk>
  "$BT/apksigner" sign --ks "$TVCLEAN_KEYSTORE_FILE" \
    --ks-key-alias "${TVCLEAN_KEY_ALIAS:-tvclean}" \
    --ks-pass "pass:$TVCLEAN_KEYSTORE_PASSWORD" --key-pass "pass:${TVCLEAN_KEY_PASSWORD:-$TVCLEAN_KEYSTORE_PASSWORD}" \
    --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
    --out "$2" "$1"
}
sign android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk /tmp/tv-clean-launcher-signed.apk
mv /tmp/tv-clean-launcher-signed.apk android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk
"$BT/apksigner" verify --print-certs android/platform/src/main/assets/bundled/cleanyourtv-launcher.apk

# The curtain: built from this repo's :tv:curtain, signed with the same key as the launcher.
./gradlew --no-daemon :tv:curtain:assembleRelease
UNSIGNED=$(ls tv/curtain/build/outputs/apk/release/*unsigned*.apk | head -1)
sign "$UNSIGNED" android/platform/src/main/assets/bundled/cleanyourtv-curtain.apk
"$BT/apksigner" verify --print-certs android/platform/src/main/assets/bundled/cleanyourtv-curtain.apk

python3 scripts/regen_pin.py
./gradlew --no-daemon :core:trust:verifyLauncherPin :core:trust:verifyCurtainPin
