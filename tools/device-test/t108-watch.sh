#!/usr/bin/env bash
# T-110: unattended test loop on the maintainer's PC. No AI involved: plain polling.
#
#   tools/device-test/t108-watch.sh        (in Git Bash, in the repository folder, emulator running)
#
# Every 5 minutes: fetch feature/T-108-playlist-database. When it has a new commit that changes app code or the test
# tools, fast-forward the local branch, build the debug APK, run t108-autotest.sh on the emulator and push the report to
# the branch "device-reports" (folder reports/, newest also as latest.txt). The cloud session reads the reports there,
# fixes, pushes to the feature branch, and the next round starts by itself. Stop with Ctrl+C.
#
# The playlist address stays in ~/.ipvio-autotest-url; the report never contains it. Local changes are never discarded:
# if the branch cannot be fast-forwarded, the round is skipped and the reason is pushed as a report.
set -uo pipefail

# Run from a copy, so a new version of this file pulled while running does not break the running loop.
if [ -z "${T108_WATCH_COPY:-}" ]; then
  tmp="${TMPDIR:-/tmp}/t108-watch-$$.sh"
  cp "$0" "$tmp" && T108_WATCH_COPY=1 exec bash "$tmp" "$@"
fi

# Windows (Git Bash): use the Java and adb of Android Studio when they are not in the PATH.
if ! command -v java >/dev/null 2>&1 && [ -z "${JAVA_HOME:-}" ]; then
  for d in "/c/Program Files/Android/Android Studio/jbr" "/c/Program Files/Android/Android Studio/jre" "$HOME/AppData/Local/Programs/Android Studio/jbr"; do
    if [ -x "$d/bin/java" ] || [ -x "$d/bin/java.exe" ]; then export JAVA_HOME="$d"; break; fi
  done
fi
if ! command -v adb >/dev/null 2>&1; then
  for d in "${ANDROID_HOME:-}/platform-tools" "$HOME/AppData/Local/Android/Sdk/platform-tools" "$HOME/Library/Android/sdk/platform-tools" "$HOME/Android/Sdk/platform-tools"; do
    if [ -x "$d/adb" ] || [ -x "$d/adb.exe" ]; then export PATH="$PATH:$d"; break; fi
  done
fi

BRANCH=feature/T-108-playlist-database
REPORTS=device-reports
POLL="${IPVIO_WATCH_POLL:-300}"
ROOT=$(git rev-parse --show-toplevel) || { echo "run this in the repository folder"; exit 2; }
cd "$ROOT"
WT="$ROOT/../IPVIO-Stream-reports"
STATE="$WT/last-tested"

log() { echo "$(date +%H:%M:%S)  $*"; }

retry() { local i; for i in 1 2 3 4; do "$@" && return 0; sleep $((i * 10)); done; return 1; }

# Reports worktree on its own branch (created once; history of the feature branch stays clean).
git fetch -q origin || true
if [ ! -e "$WT/.git" ]; then
  if git ls-remote --exit-code --heads origin "$REPORTS" >/dev/null 2>&1; then
    git fetch -q origin "$REPORTS"
    git worktree add -q -B "$REPORTS" "$WT" "origin/$REPORTS"
  else
    git worktree add -q --detach "$WT"
    ( cd "$WT" && git checkout -q --orphan "$REPORTS" && git rm -rfq . \
      && mkdir -p reports && echo "Device test reports of T-108 (written by tools/device-test/t108-watch.sh)." > README.md \
      && printf 'build.log\n' > .gitignore && git add README.md .gitignore && git commit -qm "device-reports: start" && retry git push -q -u origin "$REPORTS" )
  fi
fi
mkdir -p "$WT/reports"

publish() {   # file, summary
  cp "$1" "$WT/latest.txt"
  ( cd "$WT" && git add -A && git commit -qm "report: $2" && retry git push -q origin "$REPORTS" ) \
    && log "report pushed: $2" || log "report NOT pushed (kept in $WT)"
}

command -v adb >/dev/null 2>&1 || { log "adb not found (Android SDK platform-tools)"; exit 2; }
{ command -v java >/dev/null 2>&1 || [ -n "${JAVA_HOME:-}" ]; } || { log "Java not found: set JAVA_HOME to the jbr folder of Android Studio"; exit 2; }
log "Java: ${JAVA_HOME:-java in PATH}; adb: $(command -v adb); device: ${ANDROID_SERIAL:-the only one}"
log "watching $BRANCH every $POLL s (Ctrl+C to stop)"
while :; do
  if ! git fetch -q origin "$BRANCH"; then log "fetch failed, next try in $POLL s"; sleep "$POLL"; continue; fi
  head=$(git rev-parse "origin/$BRANCH")
  last=$(cat "$STATE" 2>/dev/null || true)
  if [ "$head" = "$last" ]; then sleep "$POLL"; continue; fi
  short=${head:0:7}
  stamp=$(date +%Y%m%d-%H%M)
  out="$WT/reports/$stamp-$short.txt"

  # Only documentation changed since the last tested commit: nothing to test.
  if [ -n "$last" ] && git cat-file -e "$last" 2>/dev/null && git diff --quiet "$last" "$head" -- app tools gradle build.gradle.kts settings.gradle.kts; then
    log "$short: documentation only, not tested"; echo "$head" > "$STATE"; continue
  fi

  if [ "$(adb get-state 2>/dev/null || true)" != "device" ]; then log "no emulator (adb), next try in $POLL s"; sleep "$POLL"; continue; fi

  log "$short: new commit, updating"
  if [ "$(git rev-parse --abbrev-ref HEAD)" != "$BRANCH" ] && ! git checkout -q "$BRANCH"; then
    { echo "commit: $head"; echo "RESULT: SKIPPED (could not switch to $BRANCH: local changes?)"; git status --short | head -20; } > "$out"
    publish "$out" "$short SKIPPED (checkout)"; echo "$head" > "$STATE"; sleep "$POLL"; continue
  fi
  if ! git merge -q --ff-only "origin/$BRANCH"; then
    { echo "commit: $head"; echo "RESULT: SKIPPED (local branch cannot be fast-forwarded: local commits or changes)"; git status --short | head -20; } > "$out"
    publish "$out" "$short SKIPPED (fast-forward)"; echo "$head" > "$STATE"; sleep "$POLL"; continue
  fi

  log "$short: building"
  if ! ./gradlew -q assembleDebug > "$WT/build.log" 2>&1; then
    { echo "commit: $head"; echo "RESULT: BUILD FAILED"; echo; tail -n 60 "$WT/build.log"; } > "$out"
    publish "$out" "$short BUILD FAILED"
    # a missing Java or SDK is the PC's setup, not the commit: try the same commit again after the next poll
    if grep -qE 'JAVA_HOME|SDK location not found|ANDROID_HOME' "$WT/build.log"; then sleep "$POLL"; else echo "$head" > "$STATE"; fi
    continue
  fi
  apk=$(ls -t app/build/outputs/apk/debug/*.apk 2>/dev/null | head -n 1)

  log "$short: device test (25-35 min)"
  rm -f autotest-report-*.txt
  script_out=$(tools/device-test/t108-autotest.sh "$apk" 2>&1); rc=$?
  rep=$(ls -t autotest-report-*.txt 2>/dev/null | head -n 1)
  result=$( { [ -n "$rep" ] && grep -h '^RESULT' "$rep"; } | tr '\n' ' ' )
  { echo "commit: $head"; echo "script exit code: $rc"; echo "script output (last lines):"; echo "$script_out" | tail -n 25; echo
    echo "=================================================="; echo; [ -n "$rep" ] && cat "$rep" || echo "RESULT: NO REPORT"; } > "$out"
  rm -f autotest-report-*.txt
  publish "$out" "$short ${result:-NO REPORT}"
  echo "$head" > "$STATE"
  sleep 60
done
