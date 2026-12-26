#!/bin/sh
# Test emulator with the stock launcher, no bridge, pinned apps and no startup prompts.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Use a test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME |grep -q "$pkg" && exit 1
adb shell settings get secure enabled_accessibility_services |grep -q "$pkg" && exit 1
sample() {
    echo "$1"
    adb shell dumpsys meminfo "$pkg" |grep -E 'TOTAL PSS:|Activities:|Views:'
}
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.HomeActivity" >/dev/null
sleep 1
adb shell input keyevent 20
sleep 1
sample expanded
adb shell input keyevent 3
sleep 2
adb shell dumpsys window |grep mCurrentFocus |grep -v "$pkg"
sample background2
sleep 12
sample background14
adb shell am send-trim-memory "$pkg" RUNNING_CRITICAL
sleep 1
sample pressure
adb shell am start -W -n "$pkg/.HomeActivity" 2>/dev/null
sleep 1
sample restored
