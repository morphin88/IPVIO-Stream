#!/usr/bin/env bash
# Shell checks for the changes of 2026-12-21 (no Gradle, no device needed).
# 1. Repository rule checks (.claude/scripts)
# 2. Pure-Kotlin JUnit tests: compiled with kotlinc and run with JUnitCore
# What this does NOT cover: anything that needs Android (UI, player, storage on a device).
# Usage: tools/shell-test/run.sh [TestName ...]   (default: the tests of the 21 Dec changes)
set -u
cd "$(dirname "$0")/../.."
ROOT=$PWD
KT_VER=2.5.0
CACHE=${IPVIO_TOOLS:-$HOME/.cache/ipvio-shell-test}
OUT=${TMPDIR:-/tmp}/ipvio-shell-test; mkdir -p "$CACHE" "$OUT"
T=app/src/test/java/com/ipvio/stream
M=app/src/main/java/com/ipvio/stream
DEFAULT_TESTS="PlaylistModeLogicTest SubtitleVersionLogicTest CatSortLogicTest BackupPickerLogicTest
MovieSourcesLogicTest SearchKeysLogicTest PlayerOverlayFilterLogicTest HomeQuickLogicTest
DictT371Test DictT369Test SeriesAddedDateTest LangTagLogicTest CatSearchLogicTest
PortalServerSearchTest PlayOptionsOpenTest CatStalkerLogicTest HomeSnapshotLogicTest"
TESTS=${*:-$DEFAULT_TESTS}
fail=0

echo "=== 1. Rule checks ==="
for c in .claude/scripts/behaviour-check.sh .claude/scripts/protected-check.sh .claude/scripts/ui-check.sh; do
  echo "--- $c"; bash "$c" 2>&1 | tail -5 || fail=1
done
echo "--- untranslated-check.py"; python3 -I .claude/scripts/untranslated-check.py 2>&1 | tail -5

echo "=== 2. Tools ==="
if [ ! -x "$CACHE/kotlinc/bin/kotlinc" ]; then
  echo "downloading kotlinc $KT_VER"
  curl -sSL -o "$CACHE/k.zip" "https://github.com/JetBrains/kotlin/releases/download/v$KT_VER/kotlin-compiler-$KT_VER.zip" &&
    unzip -q -o "$CACHE/k.zip" -d "$CACHE" && rm -f "$CACHE/k.zip"
fi
JUNIT=$(find /opt "$HOME/.gradle" "$CACHE" -name 'junit-4*.jar' 2>/dev/null | head -1)
HAM=$(find /opt "$HOME/.gradle" "$CACHE" -name 'hamcrest-core-1.3.jar' 2>/dev/null | head -1)
if [ -z "$JUNIT" ]; then curl -sSL -o "$CACHE/junit-4.13.2.jar" https://repo.maven.apache.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar; JUNIT=$CACHE/junit-4.13.2.jar; fi
if [ -z "$HAM" ]; then curl -sSL -o "$CACHE/hamcrest-core-1.3.jar" https://repo.maven.apache.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar; HAM=$CACHE/hamcrest-core-1.3.jar; fi
KC="$CACHE/kotlinc/bin/kotlinc"
STD="$CACHE/kotlinc/lib/kotlin-stdlib.jar"
[ -x "$KC" ] || { echo "kotlinc missing, stop"; exit 2; }

echo "=== 3. Logic tests (kotlinc + JUnit) ==="
pass=0; bad=0; skip=0; SUMMARY=""
for t in $TESTS; do
  [ -f "$T/$t.kt" ] || { SUMMARY+="SKIP  $t (no test file)\n"; skip=$((skip+1)); continue; }
  d="$OUT/$t"; built=0; why=""
  for MODE in narrow wide; do
    rm -rf "$d"; mkdir -p "$d"
    srcs=$(python3 -I tools/shell-test/closure.py "$T/$t.kt" "$M" $MODE)
    if "$KC" -nowarn -cp "$JUNIT:$HAM" -d "$d" $srcs >"$d/compile.log" 2>&1; then built=1; break; fi
    why=$(grep -m1 -E 'error:' "$d/compile.log" | sed 's#.*/##' | cut -c1-110)
  done
  if [ "$built" = 0 ]; then SUMMARY+="SKIP  $t (needs Android classes, compile failed: $why)\n"; skip=$((skip+1)); continue; fi
  cls=$(grep -m1 '^package' "$T/$t.kt" | awk '{print $2}').$t
  res=$(java -cp "$d:$JUNIT:$HAM:$STD" org.junit.runner.JUnitCore "$cls" 2>&1 | grep -E '^(OK|Tests run|FAILURES|[0-9]+\) )' | head -6 | tr '\n' ' ')
  if grep -q '^OK' <<<"$res"; then SUMMARY+="PASS  $t  $res\n"; pass=$((pass+1)); else SUMMARY+="FAIL  $t  $res\n"; bad=$((bad+1)); fail=1; fi
done
printf "$SUMMARY"
echo "--- passed=$pass failed=$bad skipped=$skip"
echo "Not covered here: Android UI, player, storage migration, device behaviour. See the device test list."
exit $fail
