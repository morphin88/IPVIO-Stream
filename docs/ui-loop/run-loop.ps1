# UI loop driver (local only). Run from the repository root:
#   powershell -ExecutionPolicy Bypass -File docs/ui-loop/run-loop.ps1
# No branch switch, no commit, no push: all changes stay in the working tree for the maintainer's test.
# Each item's decisions and changed files go into docs/ui-loop/REPORT.md.
# Untested: check the claude flags against `claude --help` before the first run.
$ErrorActionPreference = "Stop"
$queue = "docs/ui-loop/QUEUE.md"
$prompt = Get-Content "docs/ui-loop/PROMPT.md" -Raw
$report = "docs/ui-loop/RUN-LOG.md"  # REPORT.md is written by hand and not overwritten

function Gate($name, $cmd) {
    Write-Host "gate: $name"
    bash -c $cmd
    if ($LASTEXITCODE -ne 0) { throw "gate failed: $name" }
}

Gate "behaviour" "bash .claude/scripts/behaviour-check.sh"
Gate "ui-check" "bash .claude/scripts/ui-check.sh"

$lines = Get-Content $queue | Where-Object { $_ -and -not $_.StartsWith("#") }
$results = @()
foreach ($line in $lines) {
    $parts = $line -split '\s*\|\s*'
    $id = $parts[0]; $status = $parts[1]
    if ($status -ne "open") { continue }
    Write-Host "item $id"
    $out = claude -p "$prompt`nItem: $line" --permission-mode acceptEdits 2>&1
    try {
        Gate "ui-check $id" "bash .claude/scripts/ui-check.sh"
        Gate "english $id" "bash .claude/scripts/english-check.sh"
        Gate "protected $id" "bash .claude/scripts/protected-check.sh HEAD"
        Gate "behaviour $id" "bash .claude/scripts/behaviour-check.sh"
        $results += "$id done (uncommitted; see changed files below)"
    } catch {
        # Stop without reverting or deleting anything: the changes stay in the working tree for review.
        $results += "$id stopped: $_"
        break
    }
}
"# Loop report" | Set-Content $report
$results | ForEach-Object { "- $_" } | Add-Content $report
Write-Host "report in $report"
