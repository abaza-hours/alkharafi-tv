#!/usr/bin/env bash
# Screenshot run for the one app: phone size and 1920x1080 TV size, start screen, live TV and the poster grid.
# Seeds the saved playlist and the layout choice so the app boots straight to its start screen.
# Runs from the repository root inside the android-emulator-runner script. Never fails the run on a missed tap.
set -u
ACT=com.ipvio.stream.MainActivity
mkdir -p shots

dump() {
  local out="$1" i
  for i in 1 2 3 4 5; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb pull /sdcard/ui.xml "$out" >/dev/null 2>&1
    if [ -s "$out" ]; then return 0; fi
    sleep 2
  done
  return 1
}

tap() {
  dump /tmp/ui.xml || true
  local xy
  xy=$(python3 tools/tap.py /tmp/ui.xml "$@")
  if [ -z "$xy" ]; then echo "MISS tap: $*"; return 1; fi
  echo "tap $* -> $xy"
  adb shell input tap $xy
  sleep 2
}

waitfor() {
  local secs="$1"; shift
  local i xy
  for i in $(seq 1 "$secs"); do
    dump /tmp/ui.xml || true
    xy=$(python3 tools/tap.py /tmp/ui.xml "$@")
    if [ -n "$xy" ]; then echo "seen: $1"; return 0; fi
    sleep 2
  done
  echo "TIMEOUT waiting for: $*"
  return 1
}

shot() { adb exec-out screencap -p > "shots/$1"; echo "shot shots/$1 $(stat -c%s "shots/$1" 2>/dev/null) bytes"; }

times() {
  echo "== $1" >> shots/timings.txt
  adb logcat -d -s ALKTIME:I | grep ALKTIME | tail -12 >> shots/timings.txt
  adb logcat -d | grep -m1 "Displayed $2" >> shots/timings.txt
  adb logcat -d | grep "IPVIO-PL" | tail -4 >> shots/timings.txt
}

# Fake Xtream panel with a realistic large playlist: 60 live categories / 1500 channels, 3150 movies, 1260 series
mkdir -p /tmp/media
if command -v ffmpeg >/dev/null 2>&1; then
  ffmpeg -y -loglevel error -f lavfi -i testsrc=size=640x360:rate=25 -f lavfi -i sine=frequency=440 \
    -t 20 -c:v libx264 -preset ultrafast -pix_fmt yuv420p -c:a aac -shortest /tmp/media/test.mp4
fi
SCALE=20 MEDIA_DIR=/tmp/media nohup python3 tools/fake_xtream.py 8000 > shots/panel.log 2>&1 &
sleep 2

: > shots/timings.txt

capture() { # capture <label> <package>
  local F="$1" PKG="$2"
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  adb shell am force-stop "$PKG"
  adb shell run-as "$PKG" mkdir -p shared_prefs
  adb push tools/prefs-ar.xml /data/local/tmp/prefs-ar.xml >/dev/null
  adb push tools/prefs-playlist.xml /data/local/tmp/prefs-playlist.xml >/dev/null
  adb shell run-as "$PKG" cp /data/local/tmp/prefs-ar.xml shared_prefs/ipvio_general.xml
  adb shell run-as "$PKG" cp /data/local/tmp/prefs-playlist.xml shared_prefs/ipvio.xml
  adb logcat -c
  adb shell am start -W -n "$PKG/$ACT" | tee "shots/$F-startup.txt"
  sleep 9
  if waitfor 25 "البث المباشر" "مباشر" "Live"; then
    sleep 2
    shot "$F-01-start.png"
    dump "shots/$F-01-start.xml" || true
    times "phone $F" "$PKG"
    tap "البث المباشر" "مباشر" || true
    sleep 8
    shot "$F-02-live.png"
    dump "shots/$F-02-live.xml" || true
    tap "قنوات عربية" "أخبار" "كل القنوات" || true
    sleep 6
    shot "$F-03-list.png"
    dump "shots/$F-03-list.xml" || true
  else
    shot "$F-01-start.png"
    dump "shots/$F-01-start.xml" || true
    times "phone $F (stuck)" "$PKG"
  fi
  # Films: the poster grid with the year and country rail
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/$ACT"
  sleep 6
  if waitfor 20 "الأفلام" "Filme"; then
    tap "الأفلام" "Filme" || true
    sleep 8
    shot "$F-06-movies.png"
    dump "shots/$F-06-movies.xml" || true
  fi
  # Same app at TV dimensions (1920x1080 landscape, 320 dpi)
  adb shell wm size 1920x1080
  adb shell wm density 320
  adb shell am force-stop "$PKG"
  adb push tools/prefs-tv.xml /data/local/tmp/prefs-tv.xml >/dev/null
  adb shell run-as "$PKG" cp /data/local/tmp/prefs-tv.xml shared_prefs/ipvio_general.xml
  adb shell am start -n "$PKG/$ACT"
  sleep 10
  shot "$F-04-tv-start.png"
  dump "shots/$F-04-tv-start.xml" || true
  tap "البث المباشر" "مباشر" || true
  sleep 8
  shot "$F-05-tv-live.png"
  dump "shots/$F-05-tv-live.xml" || true
  times "tv $F" "$PKG"
  adb shell am force-stop "$PKG"
  adb shell am start -n "$PKG/$ACT"
  sleep 6
  if waitfor 20 "الأفلام" "Filme"; then
    tap "الأفلام" "Filme" || true
    sleep 8
    shot "$F-07-tv-movies.png"
    dump "shots/$F-07-tv-movies.xml" || true
  fi
  adb shell wm size reset
  adb shell wm density reset
}

capture app com.alkharafi.tv

adb logcat -d > shots/logcat.txt
ls -l shots
exit 0
