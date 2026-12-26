#!/bin/sh
# Average process CPU over one minute, 100% means one logical core.
set -eu
case "${ANDROID_SERIAL:-}" in emulator-*) ;; *) echo 'Set ANDROID_SERIAL to a test emulator.' >&2; exit 1;; esac
pkg=com.kinkuaien.kintv.lite.preview
adb shell run-as "$pkg" sh -s <<'DEVICE'
set -eu
pid=$(pidof com.kinkuaien.kintv.lite.preview)
hz=$(getconf CLK_TCK)
read_ticks() { awk '{print $14+$15}' "/proc/$pid/stat"; }
start=$(read_ticks)
t0=$(date +%s)
sleep 60
end=$(read_ticks)
t1=$(date +%s)
awk -v delta="$((end-start))" -v hz="$hz" -v start="$t0" -v end="$t1" 'BEGIN {printf "CPU %.3f%% (%d ticks / %.2fs)\n",100*delta/hz/(end-start),delta,end-start}'
DEVICE
