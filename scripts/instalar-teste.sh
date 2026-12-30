#!/usr/bin/env bash
# Atualização local sem instalação incremental ou streaming.
set -euo pipefail
cd "$(dirname "$0")/.."
apk=app/build/outputs/apk/performance/DSxtrose-arm64-debug.apk
[[ -s "$apk" ]] || { echo "APK ausente: $apk" >&2; exit 1; }
device=(adb)
if [[ -n ${1:-} ]]; then device+=(-s "$1"); fi
"${device[@]}" get-state
remote="/data/local/tmp/dsxtrose-$$.apk"
cleanup() { "${device[@]}" shell rm -f "$remote" >/dev/null 2>&1 || true; }
trap cleanup EXIT
"${device[@]}" push "$apk" "$remote"
status=0
result=$("${device[@]}" shell pm install -r "$remote" 2>&1) || status=$?
printf '%s\n' "$result"
if [[ $status == 0 && $result == *Success* ]]; then
    echo "DSxtrose atualizado."
    exit 0
fi
echo "Falha ao instalar. Diagnóstico do aparelho:"
"${device[@]}" shell getprop ro.product.cpu.abilist || true
"${device[@]}" shell df -h /data || true
"${device[@]}" shell dumpsys package com.capixabaapps.dsxtrose | grep -E 'versionCode=|versionName=' || true
"${device[@]}" logcat -d -t 500 | grep -iE 'INSTALL_FAILED|INSTALL_PARSE_FAILED|dsxtrose.*(failed|invalid|signature)|PackageManager.*(fail|error|signature)' | tail -15 || true
exit 1
