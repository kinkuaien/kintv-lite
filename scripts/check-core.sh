#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to a test emulator serial}"
case "$ANDROID_SERIAL" in emulator-*) ;; *) echo 'Use an emulator to avoid installing a debug build on a real TV.' >&2; exit 1;; esac
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}
export ANDROID_HOME=${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}
adb_tool="$ANDROID_HOME/platform-tools/adb"
./gradlew assembleDebug assembleDebugAndroidTest
"$adb_tool" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb_tool" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
pkg=com.kinkuaien.kintv.lite.preview
result=$("$adb_tool" shell am instrument -w "$pkg.test/$pkg.CoreChecks")
printf '%s\n' "$result"
printf '%s\n' "$result" | grep -q 'PASS [0-9][0-9]* checks'
