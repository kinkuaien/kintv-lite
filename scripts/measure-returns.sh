#!/bin/sh
# AVD only, one or more favorites, bridge off, no startup prompts.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Use a test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
memory() { adb shell dumpsys meminfo "$pkg" |grep 'TOTAL PSS'; }
if [ "${HOT_ONLY:-0}" = 0 ]; then
for i in 1 2 3 4 5; do
    # A stable foreground prevents the native launcher's video previews from affecting cold starts.
    adb shell am start -W -a android.settings.SETTINGS >/dev/null 2>&1
    sleep .5
    adb shell am force-stop "$pkg"
    sleep .4
    adb shell am start -W -n "$pkg/.HomeActivity" |grep TotalTime
    sleep .9
    memory
    "$(dirname "$0")/measure-grid.sh" |grep -E 'Total frames rendered|Janky frames:|^95th percentile'
done
adb shell input keyevent 19
sleep .6
fi
i=0
while [ "$i" -lt "${ROUNDS:-10}" ]; do
    i=$((i+1))
    adb shell am start -W -a android.settings.SETTINGS >/dev/null 2>&1
    sleep .45
    adb shell dumpsys gfxinfo "$pkg" reset >/dev/null
    adb shell am start -W -n "$pkg/.HomeActivity" >/dev/null 2>&1
    sleep .55
    adb shell dumpsys gfxinfo "$pkg" framestats | awk -F, '
    /^Flags,/ {for(n=1;n<=NF;n++) col[$n]=n; next}
    /^[01],/ && col["FrameCompleted"] {
        ms=($(col["FrameCompleted"])-$(col["IntendedVsync"]))/1000000
        if(ms>0 && ms<5000) {printf "First frame: %.2f ms\n",ms; exit}
    }'
    if [ $((i%5)) -eq 0 ]; then memory; fi
done
