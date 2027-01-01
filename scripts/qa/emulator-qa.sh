#!/usr/bin/env bash
# Drives Needle on a running emulator with adb: plays a tune, moves it to another medium, records and marks it,
# walks through the history, the ideas, the shelf and the settings, and starts the app again.
# Usage: emulator-qa.sh <apk> <output dir>. Exits 1 if any step failed, or the app crashed or hung.
set -u
APK=$1
OUT=$2
PKG=io.github.l0gic0l.phonograph
HERE=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$OUT"
FAILS=0

log() { echo "[qa] $*" | tee -a "$OUT/steps.txt"; }
# Without the emulator every further step would only wait, some of them for ever.
fail() {
  log "FAIL: $*"
  FAILS=$((FAILS + 1))
  if [ "$(timeout 10 adb get-state 2>/dev/null)" != device ]; then log "the emulator is gone"; exit 1; fi
  # What is on the screen instead, and whether Android itself has just started again.
  { adb shell "dumpsys activity activities | grep -m2 -iE 'ResumedActivity'; ps -A -o ETIME,NAME | grep -E ' (system_server|surfaceflinger|$PKG)$'; uiautomator dump /sdcard/why.xml 2>&1 | tail -1"
    adb pull /sdcard/why.xml "$OUT/why.xml" >/dev/null 2>&1 && python3 "$HERE/ui.py" summary "$OUT/why.xml" | head -30
    adb logcat -b crash -d | grep -E "Process:|Cmdline|signal|Abort|Error|Exception" | tail -6; } 2>&1 | tr -d '\r' | sed 's/^/[qa]      /' | tee -a "$OUT/steps.txt"
}
# A failed dump (common mid-animation) still exits 0 and leaves the last file behind, so both
# copies are removed first and success is read from what uiautomator prints.
dump() {
  rm -f "$OUT/ui.xml"
  adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1
  adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to" && adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
}
find_node() { python3 "$HERE/ui.py" find "$OUT/ui.xml" "$@"; }

shot() {
  sleep 1
  adb exec-out screencap -p >"$OUT/$1.png"
  for _ in 1 2 3; do dump && break; sleep 1; done
  if [ -f "$OUT/ui.xml" ]; then
    cp "$OUT/ui.xml" "$OUT/$1.xml"
    python3 "$HERE/ui.py" summary "$OUT/$1.xml" >"$OUT/$1.txt"
  else
    fail "no UI dump for $1"
  fi
  log "screenshot $1.png"
}

# Taps the node whose text or description is $1 (pass --contains to match part of it).
tap() {
  for _ in $(seq 1 20); do
    dump
    if xy=$(find_node "$@"); then
      adb shell input tap $xy
      log "tap '$1' at $xy"
      sleep 1
      return 0
    fi
    sleep 0.5
  done
  fail "'$1' not found to tap"
  return 1
}

# uiautomator reads a screen only once it is still, and a turning machine never is. So while the app plays or records,
# places are looked up beforehand with this, tapped with tap_at, and Android is asked whether there is sound.
where_is() {
  for _ in 1 2 3 4 5; do dump; find_node "$@" && return 0; sleep 1; done
}
tap_at() {
  if [ -z "$2" ]; then fail "'$1' has no place on the screen"; return 1; fi
  adb shell input tap $2; log "tap '$1' at $2"; sleep 1
}
picture() { sleep 1; adb exec-out screencap -p >"$OUT/$1.png"; log "screenshot $1.png"; }
expect_sound() {
  PID=$(adb shell pidof -s "$PKG" | tr -d '\r')
  for _ in $(seq 1 20); do
    if adb shell dumpsys audio | grep -q "/$PID state:started"; then log "ok: it plays"; return 0; fi
    sleep 0.5
  done
  adb shell dumpsys audio | grep "AudioPlaybackConfiguration" | tail -5
  fail "nothing plays"
}

# Waits up to 30 s for $1 to be on screen.
expect() {
  for _ in $(seq 1 30); do
    dump
    if find_node "$@" >/dev/null; then
      log "ok: '$1' is shown"
      return 0
    fi
    sleep 1
  done
  fail "'$1' never appeared"
  return 1
}

SIZE=$(adb shell wm size | tail -n 1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}
H=${SIZE#*x}
log "screen ${W}x${H}"
# Both swipes stay in the upper part of the screen, off Android's own keyboard.
scroll_down() { adb shell input swipe $((W / 2)) $((H * 11 / 20)) $((W / 2)) $((H / 5)) 300; sleep 1; }
scroll_up() { adb shell input swipe $((W / 2)) $((H / 4)) $((W / 2)) $((H * 11 / 20)) 300; sleep 1; }
back() { adb shell input keyevent 4; sleep 1.5; }

# Scrolls until $1 is on screen: down first, then up again.
scroll_to() {
  for way in down down down down down down down down up up up up up up up up up up; do
    dump
    find_node "$@" >/dev/null && return 0
    scroll_$way
  done
}

# Adds the log of the app's process, whose number is left in PID. Fails when the app is not running.
app_log() {
  PID=$(adb shell pidof -s "$PKG" | tr -d '\r')
  [ -n "$PID" ] && adb logcat -d --pid "$PID" >>"$OUT/logcat-app.txt"
}

adb logcat -c
# Written as it comes, so that a run which is cut off leaves its log too.
adb logcat >"$OUT/logcat.txt" 2>&1 &
trap "kill $!" EXIT
# An app that hangs puts a question over this one, which takes its taps. Pixel Launcher does so now and then
# while an emulator starts. Have Android close such an app without asking, and the one it may be asking about
# already. Whether this app hung is read from the log at the end.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS
adb install -r "$APK" >"$OUT/install.txt" 2>&1
cat "$OUT/install.txt" >>"$OUT/steps.txt"
if ! grep -q Success "$OUT/install.txt"; then fail "install failed"; exit 1; fi
# Fresh settings and inputs, so every toggle starts from its default on a reused emulator too.
adb shell pm clear "$PKG" >/dev/null
adb shell pm grant "$PKG" android.permission.RECORD_AUDIO
ACTIVITY=$(adb shell cmd package resolve-activity --brief "$PKG" | tail -n 1 | tr -d '\r')
log "launch $ACTIVITY"
adb shell am start -W -n "$ACTIVITY" >/dev/null
expect "Edison Voicewriter V.P." && shot 01-voicewriter
WAX=$(where_is "Brown wax")
PLAY=$(where_is "Play")
tap_at Play "$PLAY"
expect_sound && picture 02-playing
tap_at "Brown wax" "$WAX"
expect_sound && picture 03-moved-to-wax
tap_at Pause "$PLAY"
expect "Play"
expect "Perfected phonograph"
# The Voicewriter's card has moved out of sight.
adb shell input swipe $((W / 4)) 498 $((W * 9 / 10)) 498 200; sleep 1
tap "Voicewriter"
expect "Edison Voicewriter V.P."

# A few seconds of whatever the emulator's microphone hears, silence most likely. Record turns into Stop.
RECORD=$(where_is "Record")
tap_at Record "$RECORD"
sleep 3; picture 04-recording
tap_at Stop "$RECORD"
expect "Recording 1" && shot 05-recorded
scroll_to "C  Correction"
tap "C  Correction"
# The mark lands below the buttons, which may be below the edge of the screen.
scroll_to "Correction at" --contains
expect "Correction at" --contains && shot 05-marked

# Wax is shaved smooth and recorded on again, under the same name. The page goes up by itself to the button that stops it.
# Leaving the app would stop it too, but Android takes its time to tell an app that it is out of sight.
scroll_to "Brown wax"
tap "Brown wax"
scroll_to "Shave"
tap "Shave"
sleep 4; picture 05-shaving
tap_at Stop "$RECORD"
expect "Record"
# The ideas below are then tried from a recorder that was left further down.
scroll_to "Shaved once"
expect "Shaved once" && shot 05-shaved

tap "History"
expect "Announced" && shot 06-history
tap "Announced" && shot 07-history-open
scroll_to "Gold Moulded"
shot 08-history-below

tap "Ideas"
tap "Try it on Voicewriter"
expect "Dear sir" --contains && shot 09-idea
tap "Close"

tap "Shelf"
expect "5 recordings" --contains && shot 10-shelf
tap "Play Daisy Bell"
expect_sound && picture 11-daisy
sleep 25

# Another app shares a sound: stereo, compressed, and at another rate than the app's own.
adb push "$HERE/two-tones.m4a" /sdcard/Music/two-tones.m4a >/dev/null
# Without a scan the phone's list of music does not know it.
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/two-tones.m4a >/dev/null
for _ in $(seq 1 10); do
  SONG=$(adb shell "content query --uri content://media/external/audio/media --projection _id:_display_name" | grep two-tones | sed 's/.*_id=\([0-9]*\).*/\1/' | head -1 | tr -d '\r')
  [ -n "$SONG" ] && break
  sleep 1
done
if [ -z "$SONG" ]; then fail "the phone does not list the sound"; else
  # An app that shares grants the right to read along with the address. From the shell that works for the data of an intent only.
  adb shell am start -W -n "$ACTIVITY" -a android.intent.action.SEND -d "content://media/external/audio/media/$SONG" -t audio/mp4 --eu android.intent.extra.STREAM "content://media/external/audio/media/$SONG" --grant-read-uri-permission >"$OUT/share.txt" 2>&1
  grep -iE "error|exception" "$OUT/share.txt" | tee -a "$OUT/steps.txt"
  expect "two-tones" && expect "0:06" --contains && shot 11-shared-sound
  adb logcat -d -s Needle | tail -5 | tee -a "$OUT/steps.txt"
fi

tap "Shelf"
tap "More for two-tones"
tap "Trim"
expect "in all" --contains && shot 11-trim
back

# A video of it, six seconds long. The check at the end looks into the file.
tap "More for two-tones"
tap "Share as a video"
for _ in $(seq 1 60); do adb logcat -d -s Needle | grep -q "A video of" && break; sleep 2; done
if adb logcat -d -s Needle | tail -3 | tee -a "$OUT/steps.txt" | grep -q "A video of"; then
  sleep 2; shot 11-video-shared; back
  adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
  adb exec-out "cat '/data/data/$PKG/cache/shared/'*.mp4" >"$OUT/video.mp4"
  log "$(python3 "$HERE/film.py" "$OUT/video.mp4")" && python3 "$HERE/film.py" "$OUT/video.mp4" >/dev/null || fail "the video is not what it should be"
else fail "no video was made"; fi

tap "Settings"
tap "Dark" && shot 12-settings-dark

# The whole shelf into one file, with Android's own windows for files, and read again: nothing is there twice.
scroll_to "At hand"
scroll_to "Bring back a backup"
tap "Back up the shelf"
SAVE=$(where_is "SAVE"); [ -n "$SAVE" ] || SAVE=$(where_is "Save")
tap_at "Save" "$SAVE"
expect "backed up" --contains && shot 12-backed-up
sleep 4
tap "Bring back a backup"
# Android's window for files lies over the app, and may still be moving at the first tap.
for _ in 1 2 3; do
  # The whole name, as the button beside it that only shows the file has it as well.
  tap "Needle $(adb shell date +%F | tr -d '\r').zip"; sleep 2
  adb shell dumpsys activity activities | grep -m1 -i "ResumedActivity" | grep -q documentsui || break
done
adb shell dumpsys activity activities | grep -m1 -i "ResumedActivity" | grep -q documentsui && { fail "the window for files does not take the backup"; back; back; }
expect "on the shelf already" --contains && shot 12-brought-back
tap "Recorder"
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 3; shot 13-landscape
adb shell settings put system user_rotation 0
sleep 2

# The quick tile opens the app recording, from any screen and out of the home screen.
adb shell cmd statusbar add-tile "$PKG/com.l0gic0l.phonograph.RecordTile"; sleep 2
tap "Shelf"
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell cmd statusbar click-tile "$PKG/com.l0gic0l.phonograph.RecordTile"
sleep 8; picture 13-from-the-tile
# Out of sight the app stops, and keeps what it has: the proof that it did record.
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -W -n "$ACTIVITY" >/dev/null
tap "Shelf"
expect "Recording 2" && shot 13-recorded-from-the-tile

# Closed and opened again, the recording is still there.
app_log
adb shell am force-stop "$PKG"
adb shell am start -W -n "$ACTIVITY" >/dev/null
tap "Shelf"
expect "Recording 1" && shot 14-shelf-after-restart

# Evidence: crashes, hangs and whether the app is still running.
adb logcat -b crash -d >"$OUT/crash.txt"
if app_log; then log "app still running (pid $PID)"; else fail "app is not running at the end"; fi
if grep -q "$PKG" "$OUT/crash.txt"; then head -40 "$OUT/crash.txt"; fail "crash in the crash buffer"; fi
if grep -q "ANR in $PKG" "$OUT/logcat.txt"; then fail "the app stopped responding"; fi
log "$FAILS failure(s)"
[ "$FAILS" -eq 0 ]
