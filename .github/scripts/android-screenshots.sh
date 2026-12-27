#!/usr/bin/env bash
# Install DropPilot on the CI emulator, walk the four bottom tabs
# (Home / Explore / Assets / Bills), Community from the Home tool row and
# Profile from the top-bar avatar, and
# capture a screenshot + UI hierarchy dump for each. Layout review only;
# this script never fails the job just because a tap missed, it records
# what happened in screenshots/summary.txt instead.
set -u

PKG="com.airdrophunter.app"
APK="android/app/build/outputs/apk/debug/app-debug.apk"
OUT="screenshots"
mkdir -p "$OUT"
SUMMARY="$OUT/summary.txt"
: > "$SUMMARY"

log() { echo "$*" | tee -a "$SUMMARY"; }

shot() {
  local name="$1"
  adb exec-out screencap -p > "$OUT/$name.png" 2>/dev/null
  adb shell uiautomator dump /sdcard/window_dump.xml >/dev/null 2>&1
  adb pull /sdcard/window_dump.xml "$OUT/$name.xml" >/dev/null 2>&1 || true
  log "screenshot $name.png bytes=$(stat -c%s "$OUT/$name.png" 2>/dev/null || echo 0)"
}

# Tap the bottom-most on-screen element whose text/content-desc equals $1
# (the bottom navigation labels). Falls back to equal-width slot maths.
tap_tab() {
  local label="$1" slot="$2"
  adb shell uiautomator dump /sdcard/window_dump.xml >/dev/null 2>&1
  adb pull /sdcard/window_dump.xml /tmp/window_dump.xml >/dev/null 2>&1
  local coords
  coords=$(python3 - "$label" <<'PY'
import re, sys
label = sys.argv[1]
try:
    xml = open('/tmp/window_dump.xml', encoding='utf-8', errors='ignore').read()
except OSError:
    sys.exit(0)
best = None
for node in re.finditer(r'<node [^>]*>', xml):
    tag = node.group(0)
    text_m = re.search(r' text="([^"]*)"', tag)
    desc_m = re.search(r' content-desc="([^"]*)"', tag)
    bounds_m = re.search(r' bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if not bounds_m:
        continue
    if label not in ((text_m.group(1) if text_m else ''), (desc_m.group(1) if desc_m else '')):
        continue
    x1, y1, x2, y2 = map(int, bounds_m.groups())
    if best is None or y1 > best[1]:
        best = ((x1 + x2) // 2, (y1 + y2) // 2)
if best:
    print(best[0], best[1])
PY
)
  if [ -n "$coords" ]; then
    log "tap tab '$label' via ui-dump at $coords"
    adb shell input tap $coords
  elif [ "$slot" -lt 0 ]; then
    log "tap target '$label' not found in ui dump, skipping"
  else
    local size w h density x y
    size=$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1)
    w=${size%x*}; h=${size#*x}
    density=$(adb shell wm density | grep -o '[0-9]*' | tail -1)
    x=$(( w * (2 * slot + 1) / 8 ))
    y=$(( h - 76 * density / 160 ))
    log "tap tab '$label' via fallback slot $slot at $x $y (screen $size density $density)"
    adb shell input tap "$x" "$y"
  fi
}

adb wait-for-device
log "device: $(adb shell getprop ro.product.model) android $(adb shell getprop ro.build.version.release)"
log "screen: $(adb shell wm size | tail -1) density: $(adb shell wm density | tail -1)"

adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0

log "installing $APK"
adb install -r "$APK" | tee -a "$SUMMARY"

# Fresh installs default to English (AppLocale.DEFAULT_LANGUAGE); the user
# runs the app in Chinese, so seed the same preference the in-app language
# switch writes, before first launch.
printf '%s' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?><map><string name=\"app_language\">zh-CN</string></map>" > /tmp/droppilot_preferences.xml
adb push /tmp/droppilot_preferences.xml /data/local/tmp/droppilot_preferences.xml >/dev/null
if adb shell run-as "$PKG" mkdir -p shared_prefs \
   && adb shell run-as "$PKG" cp /data/local/tmp/droppilot_preferences.xml shared_prefs/droppilot_preferences.xml; then
  log "seeded zh-CN language preference: $(adb shell run-as "$PKG" cat shared_prefs/droppilot_preferences.xml)"
else
  log "WARNING: could not seed language preference, screenshots may be English"
fi

adb logcat -c
log "launching $PKG/.MainActivity"
adb shell am start -W -n "$PKG/.MainActivity" | tee -a "$SUMMARY"

sleep 15
shot "01-home-early"
# Render free instance cold start can take 50s+; give the first data load room.
sleep 75
shot "02-home"

tap_tab "导航" 1; sleep 12; shot "02-nav"
tap_tab "资产" 2; sleep 12; shot "03-assets"
tap_tab "账单" 3; sleep 12; shot "04-bills"
tap_tab "首页" 0; sleep 8
tap_tab "社区" -1; sleep 30; shot "05-community"
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "05b-community-scrolled"
adb shell input keyevent 4; sleep 6
tap_tab "profile-avatar" -1; sleep 12; shot "06-profile"
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "06b-profile-scrolled"
adb shell input keyevent 4; sleep 6
tap_tab "首页" 0; sleep 6
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "07-home-scrolled"

log "pid: $(adb shell pidof "$PKG" || echo 'NOT RUNNING')"
adb shell dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' > "$OUT/focus.txt" || true
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true
grep -E 'FATAL EXCEPTION|Process: com\.airdrophunter.*has died|am_crash.*com\.airdrophunter' "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
log "crash lines: $(wc -l < "$OUT/crashes.txt")"
log "done"
ls -la "$OUT" | tee -a "$SUMMARY"
