<#
 T-318 comparison on the Fire TV stick in one go: baseline build against the new build (docs/tasks/HANDOFF-T318-measure-on-pc.md).
 For each build: add the playlist with the debug APK of that CI run, then the bench start test with 3 restarts; for the new build
 also one run with the daily refresh due. Every step is weak1-autotest.ps1 with the arguments of the handoff file.
 At the end the readable result files (no APK, no logcat) are copied to docs/quality/fire-tv-runs-<date>/, with Windows user paths,
 LAN addresses and web addresses replaced, and committed and pushed to the branch (skip with -NoPush).

 Needs: what weak1-autotest.ps1 needs (adb, gh logged in, the playlist address in %USERPROFILE%\.ipvio-autotest-url), the stick
 connected with adb (or pass -StickIp), the TV on and showing the stick, screensaver off. Takes about 1 to 1.5 hours.
 Start it with tools\device-test\t318-compare.cmd. Not run by its author (no Windows in the cloud session).
#>
param(
  [string]$Baseline = "49888224342",
  [string]$New = "49930126124",
  # only these steps (1 to 5), e.g. -Steps 3,4,5 to go on after a stop
  [int[]]$Steps = @(1, 2, 3, 4, 5),
  # address of the stick on the local network; "adb connect <ip>:5555" is run first. Not written to any file.
  [string]$StickIp = "",
  [switch]$NoPush
)
$ErrorActionPreference = "Continue"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = (Resolve-Path (Join-Path $here "..\..")).Path
Set-Location $repo
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$env:Path = "$sdk\platform-tools;$env:Path"
$stamp = Get-Date -Format "yyyyMMdd-HHmm"
$log = Join-Path $repo "t318-compare-$stamp.log"
function Say($m) { $l = (Get-Date -Format "HH:mm:ss") + "  " + $m; Write-Host $l; Add-Content -Path $log -Value $l }

$plan = @(
  @{ N = 1; Label = "baseline-add";   Args = @("-Quick", "-NoEmulatorStart", "-KeepAvdConfig", "-Run", $Baseline, "-Restarts", "1") },
  @{ N = 2; Label = "baseline-bench"; Args = @("-StartOnly", "-NoEmulatorStart", "-KeepAvdConfig", "-Bench", "-Run", $Baseline, "-Restarts", "3") },
  @{ N = 3; Label = "new-add";        Args = @("-Quick", "-NoEmulatorStart", "-KeepAvdConfig", "-Run", $New, "-Restarts", "1") },
  @{ N = 4; Label = "new-bench";      Args = @("-StartOnly", "-NoEmulatorStart", "-KeepAvdConfig", "-Bench", "-Run", $New, "-Restarts", "3") },
  @{ N = 5; Label = "new-refresh";    Args = @("-StartOnly", "-NoEmulatorStart", "-KeepAvdConfig", "-Bench", "-Run", $New, "-Restarts", "1", "-RefreshDue") }
)

# checks before the first step
if (-not (Test-Path "$env:USERPROFILE\.ipvio-autotest-url")) { Say "ERROR: %USERPROFILE%\.ipvio-autotest-url is missing (one line with the playlist address)"; exit 2 }
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Say "ERROR: adb not found (Android SDK platform-tools)"; exit 2 }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Say "ERROR: GitHub CLI gh not found"; exit 2 }
function Connected { ((& adb get-state 2>$null) -join "").Trim() -eq "device" }
function Reconnect {
  if (Connected) { return $true }
  if ($StickIp) { & adb connect "$($StickIp):5555" 2>&1 | Out-Null; Start-Sleep 3 }
  return (Connected)
}
if (-not (Reconnect)) { Say "ERROR: no device connected (adb connect <stick-ip>:5555, or start with -StickIp <ip>)"; exit 2 }
$devs = @((& adb devices) | Where-Object { $_ -match "\tdevice$" })
if ($devs.Count -gt 1) { Say "ERROR: more than one device connected; disconnect the others (adb disconnect) so only the stick is left"; exit 2 }
Say ("device: " + ((& adb shell getprop ro.product.model 2>$null) -join "").Trim() + ", steps " + ($Steps -join ","))
Say "baseline CI run $Baseline, new CI run $New. Keep the TV on and showing the stick; do not use the remote."

$done = New-Object System.Collections.ArrayList
foreach ($s in $plan) {
  if ($Steps -notcontains $s.N) { continue }
  for ($try = 1; $try -le 2; $try++) {
    if (-not (Reconnect)) { Say "step $($s.N) $($s.Label): stick not connected, waiting 60 s"; Start-Sleep 60; if (-not (Reconnect)) { Say "step $($s.N): stick still not connected, skipped"; break } }
    Say "step $($s.N) of 5: $($s.Label) (try $try): weak1-autotest.ps1 $($s.Args -join ' ')"
    $t0 = Get-Date
    & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $here "weak1-autotest.ps1") @($s.Args)
    $rc = $LASTEXITCODE
    $dir = Get-ChildItem $repo -Directory -Filter "weak1-report-*" | Where-Object { $_.CreationTime -ge $t0.AddSeconds(-5) } | Sort-Object CreationTime | Select-Object -Last 1
    $mins = [Math]::Round(((Get-Date) - $t0).TotalMinutes, 1)
    if (-not $dir) { Say "step $($s.N): no report folder (exit code $rc, $mins min)"; if ($try -eq 1) { continue } else { break } }
    $name = "t318-{0}-{1}-{2}" -f $s.N, $s.Label, $dir.Name.Substring("weak1-report-".Length)
    Rename-Item $dir.FullName $name -ErrorAction SilentlyContinue
    if (Test-Path "$($dir.FullName).zip") { Rename-Item "$($dir.FullName).zip" "$name.zip" -ErrorAction SilentlyContinue }
    $full = Join-Path $repo $name
    $sum = Join-Path $full "SUMMARY.txt"
    $timeout = (Test-Path $sum) -and ((Get-Content $sum -Raw) -match "TIMEOUT|timeout after")
    Say ("step $($s.N): exit code $rc, $mins min, folder $name" + $(if ($timeout) { ", TIMEOUT in the summary" } else { "" }))
    [void]$done.Add([pscustomobject]@{ N = $s.N; Label = $s.Label; Dir = $full; Rc = $rc; Try = $try })
    # exit code 2 = the script stopped with an error; a timeout = a phase did not end: repeat once (handoff step 6)
    if (($rc -eq 2 -or $timeout) -and $try -eq 1) { Say "step $($s.N): repeating once"; continue }
    break
  }
}

# copy the readable files to the repository, without personal data
$dest = Join-Path $repo ("docs\quality\fire-tv-runs-" + (Get-Date -Format "yyyy-MM-dd"))
New-Item -ItemType Directory -Force $dest | Out-Null
$keep = @("SUMMARY.txt", "run.log", "autotest-*.txt", "files-ls.txt", "memory-samples.csv", "logcat-problems.txt", "exit-info.txt", "key-*.png")
$repoRx = [regex]::Escape($repo)
# the provider's host name from the playlist address (the app logs it, e.g. "<host>: Xtream, loaded ..."); read here, never printed
$hostRx = $null
try {
  $u = ((Get-Content "$env:USERPROFILE\.ipvio-autotest-url" -TotalCount 1) -join "").Trim()
  $h = ([uri]$u).Host
  if ($h) { $hostRx = [regex]::Escape($h) }
} catch { }
foreach ($d in $done) {
  if (-not (Test-Path $d.Dir)) { continue }
  $to = Join-Path $dest (Split-Path $d.Dir -Leaf)
  New-Item -ItemType Directory -Force $to | Out-Null
  foreach ($pat in $keep) {
    foreach ($f in (Get-ChildItem $d.Dir -File -Filter $pat -ErrorAction SilentlyContinue)) {
      if ($f.Extension -eq ".png") { Copy-Item $f.FullName (Join-Path $to $f.Name); continue }
      $t = Get-Content $f.FullName -Raw -ErrorAction SilentlyContinue
      if ($null -eq $t) { $t = "" }
      $t = [regex]::Replace($t, $repoRx, "<repo>", "IgnoreCase")
      if ($hostRx) { $t = [regex]::Replace($t, $hostRx, "<provider>", "IgnoreCase") }
      if ($env:USERPROFILE) { $t = [regex]::Replace($t, [regex]::Escape($env:USERPROFILE), "<home>", "IgnoreCase") }
      $t = [regex]::Replace($t, '[A-Za-z]:\\Users\\[^\\\s"]+', "<home>")
      $t = [regex]::Replace($t, '\b(?:192\.168(?:\.\d{1,3}){2}|(?:10|127)(?:\.\d{1,3}){3}|172\.(?:1[6-9]|2\d|3[01])(?:\.\d{1,3}){2})(?::\d+)?\b', "<lan-ip>")
      $t = [regex]::Replace($t, '(?i)\b(?:https?|rtmp|rtsp|udp)://[^\s"''<>]+', "<address>")
      [System.IO.File]::WriteAllText((Join-Path $to $f.Name), $t, (New-Object System.Text.UTF8Encoding($false)))
    }
  }
}
Say "result files copied to $($dest.Substring($repo.Length + 1))"
Write-Host ""
Write-Host "Overview:"
foreach ($d in $done) {
  $sum = Join-Path $d.Dir "SUMMARY.txt"
  $res = if (Test-Path $sum) { ((Get-Content $sum) | Where-Object { $_ -match "cold start|p95|Speed U1|stored list .* read in|NOT ON HOME|TIMEOUT|^ERROR" } | Select-Object -First 8) -join "`n    " } else { "(no SUMMARY.txt)" }
  Write-Host ("  step {0} {1} (try {2}, exit code {3})`n    {4}" -f $d.N, $d.Label, $d.Try, $d.Rc, $res)
}

if ($NoPush) { Say "not pushed (-NoPush). The folder $dest holds the files to send."; exit 0 }
$branch = ((& git rev-parse --abbrev-ref HEAD 2>$null) -join "").Trim()
if ($branch -ne "claude/pensive-feynman-4k6z11") { Say "not pushed: the repository is on branch '$branch', not claude/pensive-feynman-4k6z11. Send the folder $dest instead."; exit 0 }
& git add -- $dest
& git commit -q -m "Add T-318 Fire TV comparison runs (baseline CI $Baseline against CI $New)" -- $dest
& git pull -q --no-rebase origin $branch
& git push -q origin $branch
if ($LASTEXITCODE -eq 0) { Say "pushed to $branch" } else { Say "push failed: send the folder $dest instead" }
