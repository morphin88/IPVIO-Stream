#!/usr/bin/env bash
# T-110: automatic device test of T-108 (playlist database) on an emulator or device connected with adb.
#
# Usage:  tools/device-test/t108-autotest.sh [APK file | CI run id]
#   no argument: the newest green CI run of feature/T-108-playlist-database (needs the GitHub CLI "gh", logged in)
#
# The playlist address is read from ~/.ipvio-autotest-url (one line; other file: IPVIO_AUTOTEST_URL_FILE). It is copied into
# the private folder of the test app and deleted there at once; it never goes on a command line, into the repository or into
# the report. Works in Linux, macOS and Git Bash on Windows (adb in the PATH).
#
# Steps: install the test APK, clear its data, phase 1 (add, guide, favorite, reload, cancelled reload), restart the app,
# phase 2 (no new download, favorite kept). Result: autotest-report-<date>.txt in the current folder.
set -euo pipefail

PKG=com.ipvio.stream.test
ACT=com.ipvio.stream.MainActivity
REPO=emrodev/ipvio-stream
BRANCH=feature/T-108-playlist-database
URLFILE="${IPVIO_AUTOTEST_URL_FILE:-$HOME/.ipvio-autotest-url}"

die() { echo "ERROR: $*" >&2; exit 2; }

command -v adb >/dev/null || die "adb not found (Android SDK platform-tools in the PATH)"
[ -s "$URLFILE" ] || die "put the playlist address (one line) into $URLFILE"
[ "$(adb get-state 2>/dev/null || true)" = "device" ] || die "no emulator or device connected (adb devices)"

APK=""
ARG="${1:-}"
if [ -n "$ARG" ] && [ -f "$ARG" ]; then
  APK="$ARG"
else
  command -v gh >/dev/null || die "pass the APK file, or install and log in to the GitHub CLI (gh)"
  RUN="$ARG"
  if [ -z "$RUN" ]; then
    RUN=$(gh api "repos/$REPO/actions/runs?branch=$BRANCH&status=success&per_page=1" --jq '.workflow_runs[0].id')
  fi
  TMP=$(mktemp -d)
  echo "Downloading the test APK of CI run $RUN ..."
  gh run download "$RUN" -R "$REPO" -n ipvio-stream-debug -D "$TMP"
  APK=$(find "$TMP" -name '*.apk' | head -n 1)
  [ -n "$APK" ] || die "no APK in the artifact of run $RUN"
fi
echo "APK: $APK"

echo "Installing and clearing the test app's data ..."
if ! install_out=$(adb install -r "$APK" 2>&1); then
  # The test app on the device was signed with another key (e.g. a CI build after a local build): uninstall the
  # test app (test data only, cleared below anyway) and install again once.
  case "$install_out" in
    *INSTALL_FAILED_UPDATE_INCOMPATIBLE*|*signatures\ do\ not\ match*)
      echo "Signature differs from the installed test app: uninstalling it once and installing again ..."
      adb uninstall "$PKG" >/dev/null 2>&1 || true
      adb install "$APK" >/dev/null || die "install failed after uninstall"
      ;;
    *) echo "$install_out" >&2; die "install failed" ;;
  esac
fi
adb shell pm clear "$PKG" >/dev/null
# Written through a pipe into "adb shell": "adb exec-in" wrote nothing on the test emulator (exit code 0 anyway).
cat "$URLFILE" | adb shell "run-as $PKG sh -c 'mkdir -p files && cat > files/autotest.url'"
# Check the size only (never the content): the file must be on the device with the same number of bytes.
want=$(wc -c < "$URLFILE" | tr -d ' ')
got=$(adb shell "run-as $PKG sh -c 'wc -c < files/autotest.url'" 2>/dev/null | tr -d '[:space:]' || true)
[ "$got" = "$want" ] || die "address file was not copied to the test app (sizes $want / ${got:-none}); nothing was run"

app_cat() { adb exec-out "run-as $PKG cat files/$1" 2>/dev/null || true; }

wait_done() {   # phase, limit in seconds
  local phase=$1 limit=$2 t0 st prog last=""
  t0=$(date +%s)
  while :; do
    st=$(app_cat "autotest-$phase.done")
    prog=$(app_cat autotest-progress.txt | grep -E '^[0-9]{2}:' | tail -n 1 || true)
    if [ -n "$prog" ] && [ "$prog" != "$last" ]; then echo "  $prog"; last=$prog; fi
    case "$st" in PASS*|FAIL*) return 0 ;; esac
    if [ $(( $(date +%s) - t0 )) -gt "$limit" ]; then echo "  timeout after $limit s"; return 1; fi
    sleep 20
  done
}

echo "Phase 1 (about 20-30 minutes on the weak emulator) ..."
adb shell am start -n "$PKG/$ACT" --es autotest 1 >/dev/null
wait_done 1 5400 || true

echo "Restart, phase 2 (about 3 minutes) ..."
adb shell am force-stop "$PKG"
sleep 3
adb shell am start -n "$PKG/$ACT" --es autotest 2 >/dev/null
wait_done 2 900 || true

REPORT="autotest-report-$(date +%Y%m%d-%H%M).txt"
{ app_cat autotest-1.txt; echo; echo "=================================================="; echo; app_cat autotest-2.txt; } > "$REPORT"
echo
grep -E '^RESULT|^  FAIL' "$REPORT" || echo "(no result lines: see the report)"
echo
echo "Report: $REPORT  -> send this file."
