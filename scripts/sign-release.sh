#!/usr/bin/env bash
# Sign the unsigned full release APK with the release keystore from secrets (never committed).
# The unsigned APK is found by pattern; the signed one lands beside it.
set -euo pipefail
cd "$(dirname "$0")/.."

UNSIGNED=$(ls app/build/outputs/apk/full/release/*-unsigned.apk 2>/dev/null | head -1 || true)
if [ -z "$UNSIGNED" ]; then
  if ls app/build/outputs/apk/full/release/*.apk >/dev/null 2>&1; then
    echo "no unsigned APK; signing not needed"; exit 0
  fi
  echo "no release APK found" >&2; exit 1
fi
OUT="${UNSIGNED%-unsigned.apk}.apk"

echo "$KEYSTORE_B64" | base64 -d > /tmp/tv-clean-release.keystore
BUILD_TOOLS=$(ls -d "$ANDROID_HOME"/build-tools/*/ | sort | tail -1)
"$BUILD_TOOLS/apksigner" sign --ks /tmp/tv-clean-release.keystore --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASSWORD" --key-pass "pass:$KEY_PASSWORD" --out "$OUT" "$UNSIGNED"
rm -f /tmp/tv-clean-release.keystore
"$BUILD_TOOLS/apksigner" verify "$OUT"
echo "signed: $OUT"
sha256sum "$OUT"
