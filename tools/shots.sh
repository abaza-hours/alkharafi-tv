#!/usr/bin/env bash
# Takes the screenshot set on the emulator: login, filled login, start screen and a provider category list.
# Runs from the repository root inside the android-emulator-runner script. Never fails the run on a missing tap:
# every screen it managed to capture is uploaded anyway.
set -u
PKG=com.alkharafi.tv
ACT=$PKG/com.ipvio.stream.MainActivity
mkdir -p shots

dump() { # dump <host path>
  local out="$1" i
  for i in 1 2 3 4 5; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb pull /sdcard/ui.xml "$out" >/dev/null 2>&1
    if [ -s "$out" ]; then return 0; fi
    sleep 2
  done
  return 1
}

find_xy() { # find_xy <host xml> <text...> -> "x y" or empty
  local xml="$1"; shift
  python3 tools/tap.py "$xml" "$@"
}

tap() { # tap <text> [alt text]
  dump /tmp/ui.xml || true
  local xy
  xy=$(find_xy /tmp/ui.xml "$@")
  if [ -z "$xy" ]; then echo "MISS tap: $*"; return 1; fi
  echo "tap $* -> $xy"
  adb shell input tap $xy
  sleep 2
}

waitfor() { # waitfor <tries> <text> [alt text]
  local secs="$1"; shift
  local i xy
  for i in $(seq 1 "$secs"); do
    dump /tmp/ui.xml || true
    xy=$(find_xy /tmp/ui.xml "$@")
    if [ -n "$xy" ]; then echo "seen: $1"; return 0; fi
    sleep 2
  done
  echo "TIMEOUT waiting for: $*"
  return 1
}

shot() { adb exec-out screencap -p > "shots/$1"; echo "shot shots/$1 $(stat -c%s "shots/$1" 2>/dev/null) bytes"; }

# A fake Xtream panel on the host, so the app can log in and show real provider categories
nohup python3 tools/fake_xtream.py 8000 > shots/panel.log 2>&1 &
sleep 2
curl -s "http://127.0.0.1:8000/player_api.php?username=demo&password=demo" | head -c 120; echo

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell run-as $PKG mkdir -p shared_prefs
adb push tools/prefs-ar.xml /data/local/tmp/prefs-ar.xml
adb shell run-as $PKG cp /data/local/tmp/prefs-ar.xml shared_prefs/ipvio_general.xml
adb shell am start -n $ACT
sleep 10

waitfor 20 "إضافة" "Add" || true
shot 01-login.png
dump shots/01-login.xml || true

WIDE=1 tap "الخادم" "Server" || true
adb shell input text "http://10.0.2.2:8000"
sleep 1
WIDE=1 tap "اسم المستخدم" "Username" || true
adb shell input text "demo"
sleep 1
WIDE=1 tap "كلمة المرور" "Password" || true
adb shell input text "demo"
sleep 1
# Dismiss the soft keyboard by tapping the title area; BACK would leave the screen (or the app) instead
adb shell input tap 360 250
sleep 2
shot 02-filled.png

tap "إضافة" "Add" || true
if waitfor 30 "قائمة التشغيل الحالية" "البث المباشر"; then
  sleep 2
  shot 03-home.png
  dump shots/03-home.xml || true
  tap "قنوات" "Live" || true
  if waitfor 15 "قنوات عربية" "أخبار"; then
    sleep 2
    shot 04-categories.png
    dump shots/04-categories.xml || true
  fi
  adb shell input keyevent KEYCODE_BACK
  sleep 3
  tap "أفلام" "Movies" || true
  if waitfor 15 "أفلام عربية" "أفلام أجنبية"; then
    sleep 2
    shot 05-movies.png
    dump shots/05-movies.xml || true
  fi
else
  shot 03-home.png
  dump shots/03-home.xml || true
fi

adb logcat -d > shots/logcat.txt
ls -l shots
exit 0
