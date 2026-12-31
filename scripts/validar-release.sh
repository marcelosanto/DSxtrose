#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
for sdk in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk"; do
    tools="$sdk/build-tools/36.0.0"
    if [[ -x "$tools/zipalign" && -x "$tools/apksigner" ]]; then break; fi
done
apk=app/build/outputs/apk/release/app-release.apk
aab=app/build/outputs/bundle/release/app-release.aab
python3 .github/scripts/check_native.py "$apk" "$aab"
"$tools/zipalign" -c -P 16 4 "$apk"
expected=49a1a466dc407e5b8cee1f043da31c00eea369c768ad53d13afcd24e56a1a073
"$tools/apksigner" verify --print-certs "$apk" | grep -Fi "certificate SHA-256 digest: $expected"
jarsigner -verify "$aab"
keytool -printcert -rfc -jarfile "$aab" | openssl x509 -outform DER | sha256sum | grep -F "$expected"
mkdir -p dist
cp "$apk" dist/DSxtrose-release.apk
cp "$aab" dist/DSxtrose-release.aab
(cd dist && sha256sum DSxtrose-release.{apk,aab} > SHA256SUMS)
