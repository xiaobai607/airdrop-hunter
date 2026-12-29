#!/usr/bin/env bash
# Install DropPilot on the CI emulator, walk the four bottom tabs
# (首页 / 社区中心 / 钱包 / 我的) and capture a screenshot + UI hierarchy
# dump for each. Layout review only;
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

# Dismiss a system "isn't responding" (ANR) dialog if one is covering the
# app. The Pixel Launcher ANR dialog blocked every tap in run 52481234450:
# the UI dump then contains only the dialog, so tab labels are not found
# and fallback taps land on the dialog. Prefer "Wait"; only tap
# "Close app" when the dialog is for the Pixel Launcher (never for
# DropPilot itself, closing it would end the run).
dismiss_anr() {
  local attempt=0
  while [ "$attempt" -lt 5 ]; do
    attempt=$((attempt + 1))
    adb shell uiautomator dump /sdcard/window_dump.xml >/dev/null 2>&1
    adb pull /sdcard/window_dump.xml /tmp/anr_dump.xml >/dev/null 2>&1 || return 0
    local action
    action=$(python3 - "$attempt" <<'PYEOF'
import re, sys
attempt = int(sys.argv[1])
try:
    xml = open('/tmp/anr_dump.xml', encoding='utf-8', errors='ignore').read()
except OSError:
    print('none'); sys.exit(0)
title = ''
wait_btn = close_btn = None
for node in re.finditer(r'<node [^>]*>', xml):
    tag = node.group(0)
    text_m = re.search(r' text="([^"]*)"', tag)
    rid_m = re.search(r' resource-id="([^"]*)"', tag)
    bounds_m = re.search(r' bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if not bounds_m:
        continue
    text = text_m.group(1) if text_m else ''
    rid = rid_m.group(1) if rid_m else ''
    x1, y1, x2, y2 = map(int, bounds_m.groups())
    center = ((x1 + x2) // 2, (y1 + y2) // 2)
    if rid == 'android:id/alertTitle':
        title = text
    elif rid == 'android:id/aerr_wait' or text in ('Wait', '等待'):
        wait_btn = center
    elif rid == 'android:id/aerr_close' or text in ('Close app', '关闭应用'):
        close_btn = center
is_anr = ("isn't responding" in title or 'isn\u2019t responding' in title
          or '无响应' in title or wait_btn or close_btn)
if not is_anr:
    print('none'); sys.exit(0)
is_launcher = 'Pixel Launcher' in title or 'Launcher' in title
# First try Wait (the launcher often recovers); if the dialog is still
# there on a later attempt and it belongs to the launcher, close it.
if attempt >= 2 and is_launcher and close_btn:
    print('close', close_btn[0], close_btn[1], title)
elif wait_btn:
    print('wait', wait_btn[0], wait_btn[1], title)
elif is_launcher and close_btn:
    print('close', close_btn[0], close_btn[1], title)
else:
    print('none')
PYEOF
)
    case "$action" in
      none|"") return 0 ;;
      wait\ *|close\ *)
        local kind x y
        kind=$(echo "$action" | cut -d' ' -f1)
        x=$(echo "$action" | cut -d' ' -f2)
        y=$(echo "$action" | cut -d' ' -f3)
        log "ANR dialog (attempt $attempt): tapping '$kind' at $x $y [$action]"
        adb shell input tap "$x" "$y"
        sleep 4
        ;;
      *) return 0 ;;
    esac
  done
  log "WARNING: ANR dialog still present after $attempt attempts"
}

shot() {
  local name="$1"
  dismiss_anr
  adb exec-out screencap -p > "$OUT/$name.png" 2>/dev/null
  adb shell uiautomator dump /sdcard/window_dump.xml >/dev/null 2>&1
  adb pull /sdcard/window_dump.xml "$OUT/$name.xml" >/dev/null 2>&1 || true
  log "screenshot $name.png bytes=$(stat -c%s "$OUT/$name.png" 2>/dev/null || echo 0)"
}

# Tap the bottom-most on-screen element whose text/content-desc equals $1
# (the bottom navigation labels). Falls back to equal-width slot maths.
tap_tab() {
  local label="$1" slot="$2"
  dismiss_anr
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

# Give the launcher a chance to settle and clear any ANR dialog before
# the app comes to the foreground.
adb shell wm dismiss-keyguard >/dev/null 2>&1 || true
dismiss_anr

sleep 15
shot "01-home-early"
# Render free instance cold start can take 50s+; give the first data load room.
sleep 75
shot "02-home"

tap_tab "社区中心" 1; sleep 15; shot "03-community"
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "03b-community-scrolled"
tap_tab "钱包" 2; sleep 12; shot "04-wallet"
tap_tab "我的" 3; sleep 12; shot "05-profile"
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "05b-profile-scrolled"
tap_tab "首页" 0; sleep 8
adb shell input swipe 540 1800 540 700 400; sleep 3; shot "06-home-scrolled"

log "pid: $(adb shell pidof "$PKG" || echo 'NOT RUNNING')"
adb shell dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' > "$OUT/focus.txt" || true
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null || true
grep -E 'FATAL EXCEPTION|Process: com\.airdrophunter.*has died|am_crash.*com\.airdrophunter' "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
log "crash lines: $(wc -l < "$OUT/crashes.txt")"
log "done"
ls -la "$OUT" | tee -a "$SUMMARY"
