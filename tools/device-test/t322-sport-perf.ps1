<#
 T-322 step 0: measures on the Fire TV stick how long the Sports Hub Overview takes to appear (docs/tasks/T-322-sports-hub-faster-overview-PLAN.md,
 register B-375). Everything runs from this PC:

   1. CI build: starts build.yml for -Branch (workflow_dispatch) and waits for it, or uses the run given with -Run;
   2. install: the debug APK of that run with "adb install -r" (the test app keeps its playlist). When the test app is missing or has
      another signing key, or with -ForceAdd, weak1-autotest.ps1 -Quick installs it and adds the playlist from
      %USERPROFILE%\.ipvio-autotest-url (about 5 minutes);
   3. cold opening: app stopped, started, -HomeSeconds wait, Sports Hub opened by the test-build extra autotest_sport, SportPerf lines
      read from logcat until the "shown" line (at most -HubSeconds), then -AfterSeconds more for the late lines;
   4. -Warm warm openings: back to Home (autotest_home), hub opened again, same reading;
   5. SUMMARY-sport.txt (one row per opening) and the raw lines in t322-sport-perf-<date>-<HHmm>\; with -Push they are copied to
      docs\quality\ and committed and pushed on the branch that is checked out (only when it is -Branch).

 The lines hold numbers and league paths only (no channel names, no playlist address). The playlist address is only read by
 weak1-autotest.ps1 and never printed here.
 Needs: adb, gh logged in, the stick connected (adb connect <ip>:5555, or -StickIp), TV on and showing the stick, screensaver off.
 The Sports Hub must open on its Overview tab (Settings > Sports Hub, start tab); otherwise there is no "shown" line.
 About 20 minutes with the CI build (about 12 of them waiting for CI), 5 more when the playlist has to be added.
 PowerShell 5.1 syntax, no modules. Not run by its author (no Windows in the cloud session): the first run may need small fixes.
 Start it with tools\device-test\t322-sport-perf.cmd.
#>
param(
  # an existing CI run (build.yml) of the branch; empty = start a new build of -Branch and wait for it
  [string]$Run = "",
  [string]$Branch = "claude/gifted-planck-togyk5",
  [string]$Repo = "Emrodev/IPVIO-Stream",
  # address of the stick on the local network; "adb connect <ip>:5555" is run first. Not written to any file.
  [string]$StickIp = "",
  # warm openings after the cold one
  [int]$Warm = 2,
  # wait after the app start before the hub opens (the playlist loads in this time)
  [int]$HomeSeconds = 60,
  # longest reading time per opening
  [int]$HubSeconds = 180,
  # the reading of an opening ends when "all-leagues" is there and no new SportPerf line came for this long
  # (before: a fixed wait after "shown", which cut off late builds of the cold opening)
  [int]$AfterSeconds = 20,
  # always add the playlist with weak1-autotest.ps1 (replaces the test app and its data)
  [switch]$ForceAdd,
  # copy the result to docs\quality, commit and push (only on -Branch)
  [switch]$Push
)
$ErrorActionPreference = "Continue"
$Pkg = "com.ipvio.stream.test"
$Act = "com.ipvio.stream.MainActivity"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoDir = (Resolve-Path (Join-Path $here "..\..")).Path
Set-Location $repoDir
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$env:Path = "$sdk\platform-tools;$env:Path"
$stamp = Get-Date -Format "yyyyMMdd-HHmm"
$out = Join-Path $repoDir "t322-sport-perf-$stamp"
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY-sport.txt"
function Log($m) { $l = (Get-Date -Format "HH:mm:ss") + "  " + $m; Write-Host $l; Add-Content -Path (Join-Path $out "run.log") -Value $l }
function Die($m) { Log "ERROR: $m"; Add-Content $summary "ERROR: $m"; exit 2 }

# ---- checks
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Die "adb not found (Android SDK platform-tools)" }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Die "GitHub CLI gh not found" }
function Connected { ((& adb get-state 2>$null) -join "").Trim() -eq "device" }
function Reconnect {
  if (Connected) { return $true }
  if ($StickIp) { & adb connect "$($StickIp):5555" 2>&1 | Out-Null; Start-Sleep 3 }
  return (Connected)
}
if (-not (Reconnect)) { Die "no device connected (adb connect <stick-ip>:5555, or start with -StickIp <ip>)" }
$devs = @((& adb devices) | Where-Object { $_ -match "\tdevice$" })
if ($devs.Count -gt 1) { Die "more than one device connected; disconnect the others (adb disconnect) so only the stick is left" }

# adb with a time limit (a call that does not return is ended and gives "")
function AdbT([int]$sec, [string[]]$a) {
  $tmp = [System.IO.Path]::GetTempFileName()
  $p = Start-Process -FilePath "adb" -ArgumentList $a -RedirectStandardOutput $tmp -NoNewWindow -PassThru
  if (-not $p.WaitForExit($sec * 1000)) {
    try { $p.Kill() } catch { }
    Log "  adb $($a -join ' ') did not return in $sec s: skipped"
  }
  $o = Get-Content $tmp -Raw -ErrorAction SilentlyContinue
  Remove-Item $tmp -ErrorAction SilentlyContinue
  if ($o) { $o } else { "" }
}
function Wake { AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null }
# Fire OS sets persist.log.tag=I, which drops Log.d; the SportPerf lines are debug lines. Allow them for this tag (until the next reboot).
AdbT 10 @("shell", "setprop", "log.tag.SportPerf", "D") | Out-Null

Add-Content $summary "T-322 step 0: Sports Hub timing, $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
Add-Content $summary ("device: " + ((& adb shell getprop ro.product.model 2>$null) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release 2>$null) -join "").Trim())

# ---- 1. CI build
if (-not $Run) {
  Log "step 1: starting build.yml on $Branch (CI, about 10 to 15 minutes)"
  $before = (& gh run list -R $Repo -w build.yml -b $Branch -e workflow_dispatch -L 1 --json databaseId -q ".[0].databaseId" 2>$null) -join ""
  & gh workflow run build.yml -R $Repo --ref $Branch 2>&1 | ForEach-Object { Log "  $_" }
  if ($LASTEXITCODE -ne 0) { Die "gh workflow run failed (logged in with gh? branch pushed?)" }
  for ($i = 0; $i -lt 30 -and -not $Run; $i++) {
    Start-Sleep 5
    $id = (& gh run list -R $Repo -w build.yml -b $Branch -e workflow_dispatch -L 1 --json databaseId -q ".[0].databaseId" 2>$null) -join ""
    if ($id -and $id -ne $before) { $Run = $id }
  }
  if (-not $Run) { Die "the new CI run did not show up within 150 s (see the Actions page)" }
  Log "  CI run $Run; waiting until it ends"
  & gh run watch $Run -R $Repo --interval 30 --exit-status 2>&1 | Out-Null
  if ($LASTEXITCODE -ne 0) { Die "CI run $Run failed (build or unit tests); nothing installed. See: gh run view $Run -R $Repo --log-failed" }
  Log "  CI run $Run green"
} else { Log "step 1: using CI run $Run" }
Add-Content $summary "CI run $Run (branch $Branch)"

# ---- 2. install
$installed = ((AdbT 15 @("shell", "pm", "path", $Pkg)) -match "package:")
$needAdd = $ForceAdd -or -not $installed
if (-not $needAdd) {
  Log "step 2: debug APK of run $Run, install over the test app (playlist kept)"
  $dl = Join-Path $out "apk"
  & gh run download $Run -R $Repo -n "ipvio-stream-debug" -D $dl 2>&1 | Out-Null
  $f = Get-ChildItem $dl -Recurse -Filter *.apk -ErrorAction SilentlyContinue | Select-Object -First 1
  if (-not $f) { Die "the debug APK of run $Run was not found (artifact ipvio-stream-debug)" }
  $ins = (& adb install -r $f.FullName 2>&1) -join " "
  if ($ins -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match") {
    Log "  the installed test app has another signing key: adding the playlist instead"
    $needAdd = $true
  } elseif ($ins -notmatch "Success") { Die "install failed: $ins" }
  else { Log "  installed"; Add-Content $summary "debug APK installed over the test app (playlist kept)" }
  Remove-Item $dl -Recurse -Force -ErrorAction SilentlyContinue
}
if ($needAdd) {
  if (-not (Test-Path "$env:USERPROFILE\.ipvio-autotest-url")) { Die "%USERPROFILE%\.ipvio-autotest-url is missing (one line with the playlist address), needed to add the playlist" }
  Log "step 2: installing the debug APK of run $Run and adding the playlist (weak1-autotest.ps1, about 5 minutes)"
  $t0 = Get-Date
  & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $here "weak1-autotest.ps1") -Quick -NoEmulatorStart -KeepAvdConfig -Run $Run -Restarts 1
  $rc = $LASTEXITCODE
  $d = Get-ChildItem $repoDir -Directory -Filter "weak1-report-*" | Where-Object { $_.CreationTime -ge $t0.AddSeconds(-5) } | Sort-Object CreationTime | Select-Object -Last 1
  if ($d) { Rename-Item $d.FullName ("t322-add-" + $stamp) -ErrorAction SilentlyContinue }
  Log "  playlist step ended with exit code $rc (folder t322-add-$stamp)"
  if ($rc -eq 2) { Die "the playlist step stopped with an error (see t322-add-$stamp\SUMMARY.txt); nothing was measured" }
  Add-Content $summary "debug APK installed and playlist added (exit code $rc)"
}

# ---- 3./4. openings
function OpenHub([string]$name) {
  Wake
  AdbT 10 @("logcat", "-c") | Out-Null
  $t = Get-Date
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_sport", "true") | Out-Null
  $lines = @()
  $lastNew = Get-Date
  $quiet = $false
  while (((Get-Date) - $t).TotalSeconds -lt $HubSeconds) {
    Start-Sleep 2
    $now = @((AdbT 15 @("logcat", "-d", "-s", "SportPerf:D")) -split "`r?`n" | Where-Object { $_ -match "SportPerf [a-z]" })
    if ($now.Count -ne $lines.Count) { $lines = $now; $lastNew = Get-Date }
    $all = $lines | Where-Object { $_ -match "SportPerf all-leagues " }
    if ($all -and ((Get-Date) - $lastNew).TotalSeconds -ge $AfterSeconds) { $quiet = $true; break }
  }
  if (-not $quiet) { Log "  reading stopped after $HubSeconds s while lines still came (or no all-leagues line)" }
  if (-not ($lines | Where-Object { $_ -match "SportPerf shown " })) { Log "  no 'shown' line (hub not on the Overview tab?)" }
  # keep only the part from "SportPerf" on (logcat time, pid and tag are dropped)
  # (the tag may be padded with spaces in logcat, so the message is found by "SportPerf" and a lower-case event name)
  $clean = @($lines | ForEach-Object { $_.Substring([regex]::Match($_, "SportPerf [a-z]").Index) })
  Set-Content -Path (Join-Path $out "$name.txt") -Value $clean
  Log "  $name`: $($clean.Count) lines"
  return ,$clean
}
function Val([string[]]$lines, [string]$ev, [string]$field) {
  $l = $lines | Where-Object { $_ -match "^SportPerf $ev " } | Select-Object -First 1
  if (-not $l) { return "-" }
  if ($field -eq "at") { $m = [regex]::Match($l, " \+(\S+)ms") } else { $m = [regex]::Match($l, " $field=(\S+)") }
  if ($m.Success) { $m.Groups[1].Value } else { "-" }
}
function Row([string]$name, [string[]]$lines) {
  $builds = @($lines | Where-Object { $_ -match "^SportPerf build#" })
  $maxCh = 0; $maxMs = 0
  foreach ($b in $builds) {
    $c = [regex]::Match($b, " chMs=(\d+)"); if ($c.Success -and [int]$c.Groups[1].Value -gt $maxCh) { $maxCh = [int]$c.Groups[1].Value }
    $c = [regex]::Match($b, " ms=(\d+)"); if ($c.Success -and [int]$c.Groups[1].Value -gt $maxMs) { $maxMs = [int]$c.Groups[1].Value }
  }
  # "full": end of the first build with the most games (what the user sees as the complete Overview); "shown" is the first
  # model, which can be the empty one (games=0)
  $maxG = -1; $full = "-"
  foreach ($b in $builds) {
    $g = [regex]::Match($b, " games=(\d+)"); $a = [regex]::Match($b, " \+(\d+)ms")
    if ($g.Success -and $a.Success -and [int]$g.Groups[1].Value -gt $maxG) { $maxG = [int]$g.Groups[1].Value; $full = $a.Groups[1].Value }
  }
  "{0,-7} {1,8} {2,8} {3,8} {4,8} {5,6} {6,8} {7,8} {8,9} {9,9} {10,7}" -f $name, (Val $lines "shown" "at"), $full, (Val $lines "first-league" "at"),
    (Val $lines "all-leagues" "at"), $maxG, (Val $lines "guide-slots" "ms"), $builds.Count, $maxMs, $maxCh, (Val $lines "feed" "peeked")
}

$rows = @()
Log "step 3: cold opening (app stopped, started, $HomeSeconds s on Home, then the Sports Hub). Do not use the remote."
AdbT 15 @("shell", "am", "force-stop", $Pkg) | Out-Null
Wake
AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act") | Out-Null
Start-Sleep $HomeSeconds
$rows += Row "cold" (OpenHub "cold")
for ($w = 1; $w -le $Warm; $w++) {
  Log "step 4: warm opening $w (back to Home, 10 s, Sports Hub again)"
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_home", "true") | Out-Null
  Start-Sleep 10
  $rows += Row "warm$w" (OpenHub "warm$w")
}
AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_home", "true") | Out-Null

# ---- 5. summary
Add-Content $summary ""
Add-Content $summary "times in ms after the hub's feed start; '-' = no such line"
Add-Content $summary ("{0,-7} {1,8} {2,8} {3,8} {4,8} {5,6} {6,8} {7,8} {8,9} {9,9} {10,7}" -f "opening", "shown", "full", "1st-lg", "all-lg", "games", "guide", "builds", "maxBuild", "maxChMs", "peeked")
$rows | ForEach-Object { Add-Content $summary $_ }
Add-Content $summary ""
Add-Content $summary "shown = first Overview model (may be empty); full = end of the first build with the most games (games column)"
Add-Content $summary "guide = TV guide sports scan (ms); sports channel filter lines, if any, are in the raw files"
Add-Content $summary "maxChMs = longest time one Overview build spent matching channels; the raw lines are in cold.txt and warm*.txt"
Get-Content $summary | ForEach-Object { Write-Host $_ }

if ($Push) {
  $cur = ((& git rev-parse --abbrev-ref HEAD) -join "").Trim()
  if ($cur -ne $Branch) { Log "not pushed: checked out is $cur, not $Branch" }
  else {
    $dest = Join-Path $repoDir "docs\quality\t322-sport-perf-$stamp"
    New-Item -ItemType Directory -Force $dest | Out-Null
    Get-ChildItem $out -File | Where-Object { $_.Name -ne "run.log" } | Copy-Item -Destination $dest
    & git add $dest
    & git commit -m "Add T-322 step 0 Sports Hub timing run ($stamp)" | Out-Null
    & git push origin $Branch 2>&1 | ForEach-Object { Log "  $_" }
    if ($LASTEXITCODE -ne 0) { Log "push failed: run 'git pull' and 'git push' by hand" } else { Log "pushed to $Branch (docs\quality\t322-sport-perf-$stamp)" }
  }
}
Log "done: $out"
exit 0
