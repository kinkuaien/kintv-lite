#!/bin/sh
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Use a test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
for n in 1 2 3 4 5; do
    adb shell am start -W -a android.settings.SETTINGS >/dev/null 2>&1
    sleep .4
    output=$(adb shell am instrument -w -e measure grid "$pkg.test/$pkg.CoreChecks")
    printf '%s\n' "$output"
    printf '%s\n' "$output" |grep -q 'dispatch='
done
