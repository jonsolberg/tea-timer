#!/usr/bin/env bash
# Installs the debug APK on the emulator and captures screenshots of the app's different screens.
set -x
mkdir -p shots
PKG=se.jonsolberg.teatimer
adb shell settings put global hide_error_dialogs 1
sleep 20
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell appops set $PKG USE_FULL_SCREEN_INTENT allow || true
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1500
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false

shot() { adb exec-out screencap -p > "shots/$1.png"; adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "shots/$1.xml" >/dev/null 2>&1; }
# centre of the first view whose text (or content-desc) matches
find_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local b; b=$(grep -o "<node[^>]*\(text\|content-desc\)=\"$1\"[^>]*" /tmp/ui.xml | head -1 | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
  [ -z "$b" ] && { echo "not found: $1"; return 1; }
  set -- $b; echo "$(( ($1+$3)/2 )) $(( ($2+$4)/2 ))"
}
tap_text() { local p; p=$(find_text "$1") || return 1; adb shell input tap $p; sleep 1.5; }
hold_text() { local p; p=$(find_text "$1") || return 1; set -- $p; adb shell input swipe $1 $2 $1 $2 1200; sleep 1.5; }

adb shell am start -n $PKG/.MainActivity; sleep 6
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS; sleep 1
tap_text "Not now" || true          # the lock-screen alarm question, if it shows
shot 01-main

# Long-press a tea to change its steep time
hold_text "Sencha"
shot 02-set-time
tap_text "Cancel" || tap_text "CANCEL" || adb shell input keyevent KEYCODE_BACK

# Pick Sencha, shorten it to 30 s and start
tap_text "Sencha"
tap_text "−30 s"; tap_text "−30 s"
tap_text "Start"
sleep 3
shot 03-steeping

# The notification while it steeps
adb shell cmd statusbar expand-notifications; sleep 2
shot 04-notification
adb shell cmd statusbar collapse; sleep 1

# Wait for the alarm
sleep 35
shot 05-ready
tap_text "Stop alarm" || tap_text "STOP ALARM" || true
sleep 2

# The bottom of the list: Support and links
adb shell am start -n $PKG/.MainActivity; sleep 2
for i in 1 2 3; do adb shell input swipe 540 1800 540 500 400; sleep 1; done
shot 06-support

adb logcat -d | grep -E "AndroidRuntime|FATAL" > shots/crashes.txt || true
exit 0
