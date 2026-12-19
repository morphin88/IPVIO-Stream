#!/bin/sh
# Enters the mock Stalker portal on the TV's own add-playlist screen ("Stalker portal" tab); the phone page has no
# Stalker form. Needs the app open on the add-playlist screen with nothing typed yet.
# Usage: DEVICE=emulator-5556 [PORT=8098] [MAC_END=00:00:01] sh add_stalker.sh
set -u
: "${DEVICE:?set DEVICE}"; : "${PORT:=8098}"; : "${MAC_END:=00:00:01}"
a() { adb -s "$DEVICE" "$@"; }
k() { for x in "$@"; do a shell input keyevent "KEYCODE_$x"; sleep 0.7; done; }
dump() { a exec-out uiautomator dump /dev/tty 2>/dev/null | tr '>' '\n'; }
# Focus sits on a wrapper without text, so fields are told apart by position (left column x=83)
focused_box() { dump | grep 'focused="true"' | grep -oE 'bounds="[^"]*"' | head -1; }
fields() { dump | grep EditText | grep -oE 'text="[^"]*"' | tr '\n' ' '; echo; }
# Closes the keyboard; Back without a keyboard would leave the screen
close_ime() { a shell dumpsys input_method | grep -q "mInputShown=true" && k BACK; }
tab_xy() { dump | grep "text=\"$1\"" | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' '; }

[ -n "$(tab_xy "Stalker portal")" ] || { echo "add-playlist screen not showing"; exit 1; }
# Focus starts on the first tab ("M3U link"): Right twice + OK selects "Stalker portal"; Down = portal field, OK = edit
k DPAD_RIGHT DPAD_RIGHT DPAD_CENTER
[ "$(fields | wc -w)" -ge 3 ] || { echo "Stalker form did not open: $(fields)"; exit 1; }
k DPAD_DOWN DPAD_CENTER
a shell input text "http://10.0.2.2:$PORT/c/"; sleep 0.5; close_ime
# The MAC field is below-left of the portal field; Down lands on the right column, Left goes back to the MAC
k DPAD_DOWN
case "$(focused_box)" in *'"[83,'*) ;; *) k DPAD_LEFT ;; esac
case "$(focused_box)" in *'"[83,'*) ;; *) echo "MAC field not focused: $(focused_box)"; exit 1 ;; esac
k DPAD_CENTER MOVE_END
a shell input text "$MAC_END"; sleep 0.5; close_ime
echo "fields: $(fields)"
# Add: two rows down (Device ID row, then the buttons)
k DPAD_DOWN DPAD_DOWN DPAD_LEFT
echo "pressing OK on $(focused_box) (Add)"
k DPAD_CENTER
echo "sent; loading ..."
