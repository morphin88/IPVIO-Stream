#!/usr/bin/env bash
# Stops new hard-coded UI values from slipping in (docs/DESIGN.md section 6). Read only, except with --update.
#
# Counts per Kotlin file under app/src/main/java:
#   color   raw `Color(0x...)` (files Ui.kt, Look.kt and Brand.kt hold the tokens and are skipped)
#   radius  `RoundedCornerShape(<number>.dp)` with a raw number instead of a DS radius token
# and compares the counts with the baseline in .claude/scripts/ui-check-baseline.txt.
#
# Exit 1 if a file has more than its baseline (a new file's baseline is 0), 2 on a setup error, 0 otherwise.
# Lower counts are reported as progress; run with --update after a clean-up to lower the baseline.
# Never raise the baseline to make a check pass: use the tokens instead.
#
# Usage: .claude/scripts/ui-check.sh [--update]

set -u
cd "$(git rev-parse --show-toplevel)" || exit 2

SRC='app/src/main/java'
BASE='.claude/scripts/ui-check-baseline.txt'
[ -d "$SRC" ] || { echo "ui-check: $SRC not found" >&2; exit 2; }

current() {
  find "$SRC" -name '*.kt' | sort | while IFS= read -r f; do
    name=$(basename "$f")
    case "$name" in Ui.kt|Look.kt|Brand.kt) ;; *)
      n=$(grep -o 'Color(0x' "$f" | wc -l | tr -d ' ')
      [ "$n" -gt 0 ] && echo "color $f $n" ;;
    esac
    n=$(grep -oE 'RoundedCornerShape\([0-9.]+(\.dp|f)?\)' "$f" | wc -l | tr -d ' ')
    [ "$n" -gt 0 ] && echo "radius $f $n"
  done
}

if [ "${1:-}" = "--update" ]; then
  { echo "# ui-check baseline: metric file count. Lower only (see ui-check.sh)."; current; } > "$BASE"
  echo "ui-check: baseline written to $BASE ($(grep -vc '^#' "$BASE") entries)"
  exit 0
fi

[ -f "$BASE" ] || { echo "ui-check: $BASE not found, run with --update once" >&2; exit 2; }

now=$(current)
over=0; better=0; tc=0; tr=0
while read -r metric file n; do
  [ -n "$metric" ] || continue
  b=$(awk -v m="$metric" -v f="$file" '$1==m && $2==f {print $3}' "$BASE")
  b=${b:-0}
  [ "$metric" = color ] && tc=$((tc + n)) || tr=$((tr + n))
  if [ "$n" -gt "$b" ]; then
    echo "NEW $metric  $file  $n (baseline $b)"
    over=$((over + 1))
  elif [ "$n" -lt "$b" ]; then
    better=$((better + 1))
  fi
done <<< "$now"

# Files that dropped to zero are missing from the current counts; they count as progress.
while read -r metric file b; do
  case "$metric" in color|radius) ;; *) continue ;; esac
  echo "$now" | awk -v m="$metric" -v f="$file" '$1==m && $2==f {found=1} END {exit !found}' || better=$((better + 1))
done < "$BASE"

echo "ui-check: $tc raw colours, $tr raw radii; $over entries over baseline, $better entries below baseline"
[ "$better" -gt 0 ] && echo "ui-check: some entries improved; run with --update to lower the baseline"
[ "$over" -eq 0 ] && exit 0 || exit 1
