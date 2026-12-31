#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
repo=marcelosanto/DSxtrose
command -v gh >/dev/null || { echo 'Instale o GitHub CLI e execute gh auth login.' >&2; exit 1; }
gh auth status --hostname github.com >/dev/null
dir=keystores/dsxtrose
keytool -list -keystore "$dir/upload.p12" -storepass:file "$dir/password" -alias dsxtrose-upload >/dev/null
existing=$(gh secret list --repo "$repo" --json name --jq '.[].name')
if grep -Eq '^ANDROID_KEYSTORE_(BASE64|PASSWORD)$' <<<"$existing"; then
  echo 'Já há segredo de assinatura. Confira os nomes no GitHub antes de substituir.' >&2
  exit 1
fi
base64 -w0 "$dir/upload.p12" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$repo"
tr -d '\r\n' < "$dir/password" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$repo"
