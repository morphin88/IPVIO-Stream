#!/bin/sh
# T-357 set L on a device or emulator (T-356): a Stalker portal that has "Michael 4K" (English, deep in its category) and
# "Michael 4K (French)" (on page 1 of its category). Checks that search finds the title, which version the detail page
# plays, and which language file the mock serves. Needs the mock running with the replica profile:
#   echo '{"profile": "replica"}' > docs/testing/mock/.state/config.json; python3 docs/testing/mock/mock_iptv.py &
# Usage: [HOST=192.168.0.10] DEVICE=emulator-5556 APK=app/build/outputs/apk/debug/app-debug.apk PKG=com.ipvio.stream.test sh tools/device-test/eval-language-versions.sh
#        (the debug build is com.ipvio.stream.test and sits next to the installed app; a release APK is com.ipvio.stream)
# Clears the app's data on the device. Writes eval-language-<date>-<device>.txt and exits 1 when a check fails.
set -u
: "${DEVICE:?set DEVICE}"; : "${APK:=}"; : "${PORT:=8098}"
# HOST: the Mac as the device sees it (10.0.2.2 on the emulator, the Mac's LAN address on a real TV)
: "${HOST:=10.0.2.2}"
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
LOG="$ROOT/docs/testing/mock/.state/server.log"
OUT="$ROOT/eval-language-$(date +%Y%m%d-%H%M)-$(echo "$DEVICE" | tr ':.' '__').txt"
: "${PKG:=com.ipvio.stream.test}"
a() { adb -s "$DEVICE" "$@"; }
dump() { a exec-out uiautomator dump /dev/tty 2>/dev/null | tr '>' '\n'; }
texts() { dump | grep -oE 'text="[^"]+"' | sed 's/text=//' | tr '\n' ' '; }
center() { grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' '; }
tap_xy() { set -- $1; [ -n "${1:-}" ] && a shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); }
tap_text() { tap_xy "$(dump | grep "text=\"$1" | center)"; }
tap_desc() { tap_xy "$(dump | grep "content-desc=\"$1\"" | center)"; }
key() { tap_xy "$(dump | grep "text=\"$1\"" | tail -1 | center)"; sleep 1.5; }
wait_for() { i=0; while [ $i -lt "$2" ]; do texts | grep -q "$1" && return 0; sleep 2; i=$((i + 1)); done; return 1; }
PASS=0; FAIL=0
res() { if [ "$1" = ok ]; then PASS=$((PASS + 1)); echo "PASS  $2" | tee -a "$OUT"; else FAIL=$((FAIL + 1)); echo "FAIL  $2" | tee -a "$OUT"; fi; }

echo "T-357 set L (language versions) on $DEVICE, $(date)" > "$OUT"
if [ -n "$APK" ]; then a uninstall $PKG >/dev/null 2>&1; a install -r "$APK" | tail -1; fi
echo "app $(a shell dumpsys package $PKG | grep -m1 versionName | tr -d ' ')" | tee -a "$OUT"
a shell media volume --stream 3 --set 1 >/dev/null 2>&1
# Other IPVIO apps on the device would hold the phone-import port: stop them
for p in $(a shell pm list packages | grep -o 'com\.ipvio\.stream[a-z.]*'); do a shell am force-stop "$p"; done
a shell pm clear $PKG >/dev/null; sleep 3
a shell am start -n "$PKG/com.ipvio.stream.MainActivity" >/dev/null
wait_for "Enter manually" 30 || { a shell am start -n "$PKG/com.ipvio.stream.MainActivity" >/dev/null; false; } || wait_for "Enter manually" 30 || { echo "first-run screen missing" | tee -a "$OUT"; exit 1; }
tap_text "Enter manually"; wait_for "Code" 10
CODE=$(texts | grep -oE '"Code" "[0-9]{4}"' | grep -oE '[0-9]{4}')
a forward tcp:18765 tcp:8765 >/dev/null
curl -s -m 20 -o /dev/null --data-urlencode "code=$CODE" --data-urlencode "portal=http://$HOST:$PORT/c/" \
  --data-urlencode "mac=00:1A:79:00:00:01" http://127.0.0.1:18765/send
# content choice (T-324): close the "Choose on the phone" dialog, then "Load everything". A second language question can
# follow while the list loads; left alone it keeps only the device language (French would be hidden), so answer it too.
i=0; while [ $i -lt 90 ]; do
  T=$(texts)
  if echo "$T" | grep -q "Choose on the TV"; then tap_text "Choose on the TV"; sleep 2
  elif echo "$T" | grep -q "Load everything"; then tap_text "Load everything"; sleep 3
  elif echo "$T" | grep -q "Recently added"; then break; fi
  sleep 2; i=$((i + 1))
done
wait_for "Recently added" 120 || { echo "list did not load" | tee -a "$OUT"; exit 1; }
sleep 5

# L9: search finds the title (the English version is not loaded at start)
n0=$(wc -l < "$LOG" | tr -d " ")
a shell input tap 420 46; sleep 3
for ch in m i c h a e l; do key "$ch"; done
sleep 25     # portal look-up of the search text (T-356), then the hits are made again
HITS=$(texts)
echo "search: $(echo "$HITS" | grep -oE '"[0-9]+ hits in [0-9]+ categories"')" | tee -a "$OUT"
nd=$(wc -l < "$LOG" | tr -d " ")
SREQ=$(tail -n "+$n0" "$LOG" | grep -c "sortby=name" || true)
echo "portal look-up requests (sortby=name) for the search: $SREQ" | tee -a "$OUT"
echo "$HITS" | grep -q '"Michael"' && res ok "L9 search shows Michael" || res fail "L9 search shows Michael"

# L1/L5: the detail page plays the English version, the French one stays reachable
tap_desc "Michael"; sleep 20   # detail page, then its look-up (T-356)
DET=$(texts); echo "detail: $(echo "$DET" | cut -c1-200)" | tee -a "$OUT"
a exec-out screencap -p > "${OUT%.txt}-detail.png"
# L5: both language versions are offered on the detail page
OPT=""
if echo "$DET" | grep -q '"Playback options"'; then   # shown only when the title has more than one source
  tap_text "Playback options"; sleep 3
  tap_text "Source"; sleep 3      # the source list names the language of each version (T-099)
  OPT=$(texts)
  a shell input keyevent BACK; sleep 2; tap_text "Hide options"; sleep 2
fi; echo "options: $(echo "$OPT" | cut -c1-300)" | tee -a "$OUT"
a exec-out screencap -p > "${OUT%.txt}-options.png"
echo "$OPT" | grep -qi 'English' && echo "$OPT" | grep -qi 'Fran' && res ok "L5 detail page offers the English and the French version" \
  || res fail "L5 detail page offers the English and the French version"
n1=$(wc -l < "$LOG" | tr -d " ")
tap_text "Play"; sleep 15
SERVED=$(tail -n "+$n1" "$LOG" | grep -oE "/replica/movie/[a-z]+/" | tail -1)
echo "served: ${SERVED:-nothing}" | tee -a "$OUT"
a exec-out screencap -p > "${OUT%.txt}-play.png"
case "$SERVED" in */en/) res ok "L1 Play starts the English version" ;; *) res fail "L1 Play starts the English version (served ${SERVED:-nothing})" ;; esac
a shell input keyevent BACK; sleep 2; a shell input keyevent BACK; sleep 2
DREQ=$(tail -n "+$nd" "$LOG" | grep -c "sortby=name" || true)
echo "portal look-up requests (sortby=name) for the detail page: $DREQ" | tee -a "$OUT"
# Only the T-356 look-up sends sortby=name; the normal load and paging use sortby=added
[ "$SREQ" -le 60 ] && [ "$DREQ" -le 40 ] && res ok "L6 look-ups stay within budget (search $SREQ/60, detail $DREQ/40)" \
  || res fail "L6 look-ups stay within budget (search $SREQ/60, detail $DREQ/40)"
echo "$PASS passed, $FAIL failed" | tee -a "$OUT"
[ "$FAIL" -eq 0 ]
