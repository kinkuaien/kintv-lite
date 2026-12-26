#!/bin/sh
# Start on the home shelf with one or more pinned apps and no open dialog.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Set ANDROID_SERIAL to a test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
adb shell dumpsys window | grep 'mCurrentFocus.*HomeActivity' | grep -F "$pkg" >/dev/null
adb shell dumpsys gfxinfo "$pkg" reset >/dev/null
adb shell input keyevent 20
sleep 1
adb shell dumpsys gfxinfo "$pkg" |grep -E 'Total frames rendered|Janky frames:|percentile:'
