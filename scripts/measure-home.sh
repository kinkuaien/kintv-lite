#!/bin/sh
# Run with a consistent set of favorites, desktop prompts dismissed and bridge off.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Set ANDROID_SERIAL to the test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
device_shell() { adb -s "$ANDROID_SERIAL" shell "$@"; }
for run in 1 2 3 4 5; do
    device_shell am force-stop "$pkg"
    sleep .4
    device_shell am start -W -n "$pkg/.HomeActivity" | grep TotalTime
    sleep .9
    device_shell dumpsys meminfo "$pkg" | grep 'TOTAL PSS'
done
