#!/usr/bin/env bash
# Uso: bash scripts/treinar-pgo.sh jogo1.nds jogo2.nds
set -euo pipefail
[[ $# -gt 0 ]] || { echo 'Forneça ao menos uma ROM .nds própria.' >&2; exit 1; }
for rom in "$@"; do [[ -s "$rom" && "${rom,,}" == *.nds ]] || exit 1; done
root=$(cd "$(dirname "$0")/.." && pwd)
frames=${FRAMES:-3600}
[[ "$frames" =~ ^[1-9][0-9]{0,5}$ ]] || exit 1
for sdk in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk"; do
    ndk="$sdk/ndk/26.3.11579264"
    [[ -d "$ndk" && -x "$sdk/cmake/3.22.1/bin/cmake" ]] && break
done
export PATH="$sdk/cmake/3.22.1/bin:$sdk/platform-tools:$PATH"
[[ "$(adb shell getprop ro.product.cpu.abi | tr -d '\r')" == arm64-v8a ]] || {
    echo 'Selecione um Android ARM64 com ANDROID_SERIAL.' >&2; exit 1;
}
out="$root/build/pgo"
cmake -S "$root/app/src/main/cpp" -B "$out/train" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DCMAKE_BUILD_TYPE=RelWithDebInfo \
    -DDSXTROSE_TRAIN=ON -DDSXTROSE_THINLTO=OFF
cmake --build "$out/train" --target dsxtrose_train -j 3
remote=$(adb shell mktemp -d /data/local/tmp/dsxtrose.XXXXXXXX | tr -d '\r')
[[ "$remote" =~ ^/data/local/tmp/dsxtrose\.[a-zA-Z0-9]+$ ]] || exit 1
trap 'adb shell rm -rf "$remote"' EXIT
adb push "$out/train/dsxtrose_train" "$remote/train"
adb shell chmod 700 "$remote/train"
profiles=()
for rom in "$@"; do
    index=${#profiles[@]}
    adb push "$rom" "$remote/game.nds"
    adb shell "cd $remote && LLVM_PROFILE_FILE=$remote/data.profraw ./train game.nds $frames"
    adb pull "$remote/data.profraw" "$out/$index.profraw"
    adb shell rm "$remote/data.profraw"
    profiles+=("$out/$index.profraw")
done
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-profdata" merge -o "$out/core.profdata" "${profiles[@]}"
echo 'Perfil pronto. Compile com ./gradlew :app:assembleRelease -Pdsxtrose.profile=build/pgo/core.profdata'
