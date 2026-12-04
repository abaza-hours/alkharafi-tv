#!/usr/bin/env bash
# Screenshot + timing run on the emulator: login screen, start screen, category list, channel list, player.
# Seeds the saved playlist so the app boots straight to the start screen (typing into Compose fields does not work here).
# Runs from the repository root inside the android-emulator-runner script. Never fails the run on a missing tap:
# every screen it managed to capture is uploaded anyway.
set -u
PKG=com.alkharafi.tv.a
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

times() { # times <label> -> appends the ALKTIME lines and the system first-frame line so far
  echo "== $1" >> shots/timings.txt
  adb logcat -d -s ALKTIME:I | grep ALKTIME | tail -20 >> shots/timings.txt
  adb logcat -d | grep -m1 "Displayed $PKG" >> shots/timings.txt
  adb logcat -d | grep "IPVIO-PL" | tail -6 >> shots/timings.txt
}

# A fake Xtream panel on the host with a realistic large playlist: 60 live categories / 1500 channels,
# 3150 movies, 1260 series. Every stream address serves test.mp4 so the player really starts.
mkdir -p /tmp/media
if command -v ffmpeg >/dev/null 2>&1; then
  ffmpeg -y -loglevel error -f lavfi -i testsrc=size=640x360:rate=25 -f lavfi -i sine=frequency=440 \
    -t 20 -c:v libx264 -preset ultrafast -pix_fmt yuv420p -c:a aac -shortest /tmp/media/test.mp4
fi
ls -l /tmp/media/test.mp4 2>/dev/null || echo "no test.mp4 (ffmpeg missing): player timing will be skipped"
SCALE=20 MEDIA_DIR=/tmp/media nohup python3 tools/fake_xtream.py 8000 > shots/panel.log 2>&1 &
sleep 2
curl -s "http://127.0.0.1:8000/player_api.php?username=demo&password=demo&action=get_live_streams" | head -c 120; echo

adb install -r app/build/outputs/apk/a/debug/app-a-debug.apk
adb shell am force-stop $PKG
adb shell run-as $PKG mkdir -p shared_prefs
adb push tools/prefs-ar.xml /data/local/tmp/prefs-ar.xml
adb push tools/prefs-tv.xml /data/local/tmp/prefs-tv.xml
adb shell run-as $PKG cp /data/local/tmp/prefs-ar.xml shared_prefs/ipvio_general.xml
# Seed the saved playlist so the app boots straight to the start screen
adb push tools/prefs-playlist.xml /data/local/tmp/prefs-playlist.xml
adb shell run-as $PKG cp /data/local/tmp/prefs-playlist.xml shared_prefs/ipvio.xml
echo "seeded prefs:"; adb shell run-as $PKG cat shared_prefs/ipvio.xml

: > shots/timings.txt
adb logcat -c
adb shell am start -W -n $ACT | tee shots/startup.txt
sleep 8

if waitfor 30 "قائمة التشغيل الحالية" "البث المباشر" "Live"; then
  sleep 3
  shot 01-start.png
  dump shots/01-start.xml || true
  times "after start screen"
  tap "البث المباشر" "Live" || true
  sleep 8
  shot 02-categories.png
  dump shots/02-categories.xml || true
  times "after categories"
  tap "قنوات عربية" "أخبار" "ARABIC" || true
  sleep 8
  shot 03-list.png
  dump shots/03-list.xml || true
  times "after channel list"
  tap "كل القنوات" "قن" "قنوات عربية 1" || true
  sleep 4
  tap "قن" "قنوات عربية 1" "قنوات عربية1" || true
  sleep 14
  shot 04-player.png
  dump shots/04-player.xml || true
  times "after player"
else
  echo "first launch did not reach the start screen - reseeding and restarting once"
  shot 00-login-instead.png
  adb shell am force-stop $PKG
  adb shell run-as $PKG cp /data/local/tmp/prefs-playlist.xml shared_prefs/ipvio.xml
  adb shell am start -n $ACT
  sleep 10
  if waitfor 20 "قائمة التشغيل الحالية" "البث المباشر" "Live"; then
    sleep 2
    shot 01-start.png
    dump shots/01-start.xml || true
    times "after start screen (second try)"
  else
    shot 01-start.png
    dump shots/01-start.xml || true
    times "stuck before start screen"
  fi
fi

# Same screens at TV dimensions (1920x1080 landscape, 320 dpi), so the layout is checked on a 16:9 screen as well
adb shell wm size 1920x1080
adb shell wm density 320
adb shell am force-stop $PKG
adb shell run-as $PKG cp /data/local/tmp/prefs-tv.xml shared_prefs/ipvio_general.xml
sleep 2
adb shell am start -n $ACT
sleep 10
shot 05-tv-start.png
dump shots/05-tv-start.xml || true
tap "البث المباشر" "Live" || true
sleep 8
shot 06-tv-categories.png
dump shots/06-tv-categories.xml || true
tap "كل القنوات" "قنوات عربية" "أخبار" || true
sleep 6
shot 07-tv-list.png
dump shots/07-tv-list.xml || true
tap "قن" "قنوات عربية 1" || true
sleep 14
shot 08-tv-player.png
dump shots/08-tv-player.xml || true
adb shell wm size reset
adb shell wm density reset
times "after TV size"

adb logcat -d > shots/logcat.txt
cat shots/timings.txt
ls -l shots
exit 0
