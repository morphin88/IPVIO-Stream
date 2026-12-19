#!/bin/sh
# Starts the mock IPTV server (if not running), installs the APK fresh on the emulator and adds a mock playlist
# through the app's phone page, the same way a user adds one from a phone.
# Usage: DEVICE=emulator-5556 APK=app/build/outputs/apk/debug/app-debug.apk [SOURCE=xtream|m3u|stalker] sh setup.sh
#   PKG   app ID (default com.ipvio.stream.test, the debug build)
#   PORT  mock port (default 8098)   STATE  folder for generated videos and config.json (default docs/testing/mock/.state)
set -u
DIR=$(cd "$(dirname "$0")" && pwd)
: "${DEVICE:?set DEVICE, e.g. emulator-5556}"
: "${APK:?set APK to the debug APK}"
: "${PKG:=com.ipvio.stream.test}"
: "${PORT:=8098}"
: "${STATE:=$DIR/.state}"
: "${SOURCE:=xtream}"
mkdir -p "$STATE"

if ! curl -s -m 2 "http://127.0.0.1:$PORT/player_api.php?username=demo&password=demo" >/dev/null; then
  nohup python3 "$DIR/mock_iptv.py" --port "$PORT" --state "$STATE" > "$STATE/server.log" 2>&1 &
  echo $! > "$STATE/server.pid"
  echo "starting mock (first start makes the test videos, about a minute) ..."
  i=0; until grep -q "mock IPTV on port" "$STATE/server.log" 2>/dev/null; do
    sleep 2; i=$((i+1)); [ $i -gt 150 ] && { echo "mock did not start, see $STATE/server.log"; exit 1; }
  done
fi
tail -1 "$STATE/server.log" | grep "mock IPTV" || true

adb -s "$DEVICE" uninstall "$PKG" >/dev/null 2>&1
adb -s "$DEVICE" install -r "$APK" | tail -1
adb -s "$DEVICE" shell input keyevent KEYCODE_WAKEUP
adb -s "$DEVICE" shell am start -n "$PKG/com.ipvio.stream.MainActivity" >/dev/null
sleep 10

CODE=$(adb -s "$DEVICE" exec-out uiautomator dump /dev/tty 2>/dev/null | tr '>' '\n' | grep -oE 'text="[0-9]{4}"' | head -1 | grep -oE '[0-9]{4}')
[ -n "$CODE" ] || { echo "No 4-digit code on screen (is the add-playlist screen showing?)"; exit 1; }
adb -s "$DEVICE" forward tcp:18765 tcp:8765 >/dev/null
H="http://10.0.2.2:$PORT"
case "$SOURCE" in
  xtream)  set -- --data-urlencode "url=$H/get.php?username=demo&password=demo&type=m3u_plus" ;;
  m3u)     set -- --data-urlencode "url=$H/playlist.m3u" ;;
  stalker) set -- --data-urlencode "url=stalker:$H/c/#mac=00:1A:79:00:00:01" ;;   # stored login form (StalkerLogic)
  *) echo "SOURCE must be xtream, m3u or stalker"; exit 1 ;;
esac
curl -s -m 20 -X POST "http://127.0.0.1:18765/send" --data-urlencode "code=$CODE" "$@" | sed 's/<[^>]*>/ /g' | tr -s ' \n' ' ' | cut -c1-120; echo
sleep 20
adb -s "$DEVICE" exec-out uiautomator dump /dev/tty 2>/dev/null | tr '>' '\n' | grep -oE 'text="[0-9,]+ (channels|movies|series)"' | sed 's/text=//'
echo "Done. Stop the mock later with: kill \$(cat $STATE/server.pid)"
