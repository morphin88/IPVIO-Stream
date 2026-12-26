<#
 T-339: "Is the app usable at once?" on the Fire TV stick, with the bench APK (optimized like the release, test app ID com.ipvio.stream.test).
 One run of this script answers the three questions of the maintainer, for every cold start:
   1. How fast does the app open and become usable?   (am start -W, StartPerf lines: first frame, Home rows shown)
   2. Can it be used right after the start, or does it lag?   (arrow keys from -KeyDelay s after the start for -KeySeconds s;
      frame times from gfxinfo: janky %, p90 / p99, frames of 200 ms or more; "Choreographer: Skipped N frames" lines)
   3. How long until the Sports Hub shows everything (games, channel hints)?   (Sports Hub opened by the test extra autotest_sport
      -HomeSeconds after the start, SportPerf lines: shown, all-leagues; the hub must start on its Overview tab)
 Does NOT install anything. Install the bench APK of the CI run first (artifact ipvio-stream-bench, adb install -r over the debug test app of the
 same run; the playlist is kept). Needs: adb, the stick connected (adb connect <ip>:5555, or -StickIp), TV on and showing the stick, screensaver off.
 Do not use the remote during a run. Result: t339-start-perf-<date>-<HHmm>\SUMMARY.txt (send this file).
 The script has not been run by the author (no PowerShell, no device); the first run may need small fixes.
#>
param(
  [string]$StickIp = "",
  [int]$Runs = 3,
  [int]$KeyDelay = 2,          # seconds after the start until the first key (question 2)
  [int]$KeySeconds = 20,       # length of the key test
  [int]$HomeSeconds = 45,      # seconds after the start until the Sports Hub is opened (question 3); the list needs time to load
  [int]$HubSeconds = 120,      # at most this long reading SportPerf lines
  [int]$AfterSeconds = 15,     # quiet time without new SportPerf lines that ends the reading
  [switch]$NoSports
)
$ErrorActionPreference = "Stop"
$Pkg = "com.ipvio.stream.test"
$Act = "com.ipvio.stream.MainActivity"
function Die($m) { Write-Host "ERROR: $m"; exit 1 }
function AdbT([int]$sec, [string[]]$a) {
  $tmp = [System.IO.Path]::GetTempFileName()
  $p = Start-Process -FilePath "adb" -ArgumentList $a -RedirectStandardOutput $tmp -NoNewWindow -PassThru
  if (-not $p.WaitForExit($sec * 1000)) { try { $p.Kill() } catch { }; Write-Host "  adb $($a -join ' ') did not return in $sec s: skipped" }
  $o = Get-Content $tmp -Raw -ErrorAction SilentlyContinue
  Remove-Item $tmp -ErrorAction SilentlyContinue
  if ($o) { $o } else { "" }
}
function Med($a) { $a = @($a | Where-Object { $_ -ne $null -and "$_" -match '^-?\d+(\.\d+)?$' } | ForEach-Object { [double]$_ }); if ($a.Count -eq 0) { return "n/a" }; $s = $a | Sort-Object; $n = $s.Count; if ($n % 2) { "$($s[[int](($n-1)/2)])" } else { "$(($s[$n/2-1] + $s[$n/2]) / 2)" } }
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Die "adb not found (Android SDK platform-tools)" }
if ($StickIp) { & adb connect "$($StickIp):5555" 2>&1 | Out-Null; Start-Sleep 3 }
if (((& adb get-state 2>$null) -join "").Trim() -ne "device") { Die "no device connected (adb connect <stick-ip>:5555, or use -StickIp <ip>)" }
if (((& adb shell pm list packages $Pkg) -join " ") -notmatch $Pkg) { Die "$Pkg is not installed (install the bench APK first)" }
$ver = ((& adb shell dumpsys package $Pkg) -join "`n"); $vn = [regex]::Match($ver, "versionName=(\S+)").Groups[1].Value
$out = Join-Path (Get-Location) ("t339-start-perf-" + (Get-Date -Format "yyyyMMdd-HHmm"))
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY.txt"
function S($t) { Add-Content $summary $t; Write-Host $t }
# Fire OS sets persist.log.tag=I, which drops Log.d; the StartPerf and SportPerf lines are debug lines (until the next reboot)
foreach ($t in "StartPerf", "SportPerf") { AdbT 10 @("shell", "setprop", "log.tag.$t", "D") | Out-Null }
S ("T-339 start check, " + (Get-Date -Format "yyyy-MM-dd HH:mm") + ", $Pkg $vn")
S ("device: " + ((& adb shell getprop ro.product.model) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release) -join "").Trim())
S ("runs: $Runs, keys from +$KeyDelay s for $KeySeconds s, Sports Hub at +$HomeSeconds s" + $(if ($NoSports) { " (skipped)" } else { "" }))

function Over200([string]$g) {
  $h = [regex]::Match($g, "HISTOGRAM:([^\r\n]*)").Groups[1].Value
  if (-not $h) { return "?" }
  $n = 0; foreach ($m in [regex]::Matches($h, "(\d+)ms=(\d+)")) { if ([int]$m.Groups[1].Value -ge 200) { $n += [int]$m.Groups[2].Value } }
  $n
}
function Ev([string[]]$lines, [string]$name) {
  $l = $lines | Where-Object { $_ -match "^$([regex]::Escape($name)) at=" } | Select-Object -First 1
  if ($l -and $l -match "at=(\d+)") { $Matches[1] } else { "-" }
}

$R = @()
for ($i = 1; $i -le $Runs; $i++) {
  Write-Host "--- run $i of $Runs (cold start, do not use the remote)"
  AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null   # wake
  AdbT 15 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 4
  AdbT 10 @("logcat", "-c") | Out-Null
  $t0 = Get-Date
  $w = AdbT 60 @("shell", "am", "start", "-W", "-n", "$Pkg/$Act")
  $tt = if ($w -match "TotalTime:\s*(\d+)") { [int]$Matches[1] } else { -1 }
  AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
  # question 2: arrow keys right after the start
  $wait = $KeyDelay - ((Get-Date) - $t0).TotalSeconds
  if ($wait -gt 0) { Start-Sleep -Milliseconds ([int]($wait * 1000)) }
  $pattern = @(20, 22, 22, 22, 22, 22, 20, 22, 22, 22, 22, 22, 19, 19)   # 20 down, 22 right, 19 up
  $k0 = Get-Date; $n = 0
  while (((Get-Date) - $k0).TotalSeconds -lt $KeySeconds) {
    AdbT 10 @("shell", "input", "keyevent", "$($pattern[$n % $pattern.Count])") | Out-Null
    $n++; Start-Sleep -Milliseconds 400
  }
  $g = AdbT 30 @("shell", "dumpsys", "gfxinfo", $Pkg)
  Set-Content (Join-Path $out "run$i-gfxinfo-keys.txt") $g
  function Num($re) { $m = [regex]::Match($g, $re); if ($m.Success) { $m.Groups[1].Value } else { "?" } }
  $fr = [pscustomobject]@{ Keys = $n; Frames = Num "Total frames rendered:\s+(\d+)"; Janky = Num "Janky frames:\s+\d+\s+\(([\d.]+)%\)"
    P90 = Num "90th percentile:\s+(\d+)ms"; P99 = Num "99th percentile:\s+(\d+)ms"; Over200 = Over200 $g }
  if ($g -match "Failure while dumping") { S "  run ${i}: gfxinfo: the app did not answer the dump (main thread busy)" }
  # the start lines: wait for Home rows (at most up to the Sports Hub time, or 60 s)
  $limit = if ($NoSports) { 60 } else { $HomeSeconds }
  $lines = @()
  while ($true) {
    $lines = @((AdbT 15 @("logcat", "-d", "-s", "StartPerf:D")) -split "`r?`n" | Where-Object { $_ -match "StartPerf\s*:" } | ForEach-Object { ($_ -replace '^.*StartPerf\s*:\s*', '').Trim() })
    $done = ($lines | Where-Object { $_ -match "^home-rows-shown " })
    if (($done -and ((Get-Date) - $t0).TotalSeconds -ge $limit) -or ((Get-Date) - $t0).TotalSeconds -ge ($limit + 30)) { break }
    Start-Sleep 2
  }
  Set-Content (Join-Path $out "run$i-startperf.txt") $lines
  # Choreographer: "Skipped N frames" = a main thread that did not answer
  $ch = @((AdbT 15 @("logcat", "-d", "-s", "Choreographer:I")) -split "`r?`n" | Where-Object { $_ -match "Skipped (\d+) frames" })
  $skMax = 0; foreach ($c in $ch) { $m = [regex]::Match($c, "Skipped (\d+) frames"); if ([int]$m.Groups[1].Value -gt $skMax) { $skMax = [int]$m.Groups[1].Value } }
  # question 3: Sports Hub
  $hubShown = "-"; $hubAll = "-"; $hubGames = "-"
  if (-not $NoSports) {
    $wait = $HomeSeconds - ((Get-Date) - $t0).TotalSeconds
    if ($wait -gt 0) { Start-Sleep -Milliseconds ([int]($wait * 1000)) }
    AdbT 10 @("logcat", "-c") | Out-Null
    $h0 = Get-Date
    AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_sport", "true") | Out-Null
    $hl = @(); $lastNew = Get-Date
    while (((Get-Date) - $h0).TotalSeconds -lt $HubSeconds) {
      Start-Sleep 2
      $now = @((AdbT 15 @("logcat", "-d", "-s", "SportPerf:D")) -split "`r?`n" | Where-Object { $_ -match "SportPerf [a-z]" } | ForEach-Object { $_.Substring([regex]::Match($_, "SportPerf [a-z]").Index) })
      if ($now.Count -ne $hl.Count) { $hl = $now; $lastNew = Get-Date }
      if (($hl | Where-Object { $_ -match "^SportPerf all-leagues " }) -and ((Get-Date) - $lastNew).TotalSeconds -ge $AfterSeconds) { break }
    }
    Set-Content (Join-Path $out "run$i-sportperf.txt") $hl
    function SportVal($ev, $f) { $l = $hl | Where-Object { $_ -match "^SportPerf $ev " } | Select-Object -First 1; if (-not $l) { return "-" }; $m = if ($f -eq "at") { [regex]::Match($l, " \+(\S+)ms") } else { [regex]::Match($l, " $f=(\S+)") }; if ($m.Success) { $m.Groups[1].Value } else { "-" } }
    $hubShown = SportVal "shown" "at"; $hubAll = SportVal "all-leagues" "at"; $hubGames = SportVal "shown" "games"
    if ($hubShown -eq "-") { S "  run ${i}: no SportPerf 'shown' line (hub not on the Overview tab, or the app is not in front)" }
  }
  $o = [pscustomobject]@{
    Run = $i; Total = $tt; Create = (Ev $lines "onCreate-end"); Frame = (Ev $lines "first-frame-drawn"); ListRead = (Ev $lines "stored-list-read"); Home = (Ev $lines "home-rows-shown")
    Keys = $fr.Keys; Janky = $fr.Janky; P90 = $fr.P90; P99 = $fr.P99; Over200 = $fr.Over200; Skipped = $skMax; SkipLines = $ch.Count
    HubShown = $hubShown; HubAll = $hubAll; HubGames = $hubGames
  }
  $R += $o
  S ""
  S ("run {0}: open: am start -W {1} ms, onCreate end {2} ms, first frame {3} ms, stored list read {4} ms, Home rows {5} ms (after process start)" -f $i, $o.Total, $o.Create, $o.Frame, $o.ListRead, $o.Home)
  S ("        keys at +{0} s: {1} keys, janky {2} %, frame p90 {3} / p99 {4} ms, frames of 200 ms or more: {5}, Choreographer 'Skipped' lines: {6} (largest {7} frames)" -f $KeyDelay, $o.Keys, $o.Janky, $o.P90, $o.P99, $o.Over200, $o.SkipLines, $o.Skipped)
  if (-not $NoSports) { S ("        Sports Hub: shown {0} ms ({1} games), all leagues {2} ms (after the hub was opened at +{3} s)" -f $o.HubShown, $o.HubGames, $o.HubAll, $HomeSeconds) }
  $slow = $lines | Where-Object { $_ -match "^step " }
  if ($slow) { S "        slow onCreate steps:"; $slow | ForEach-Object { S ("          " + $_) } }
  $sum = $lines | Where-Object { $_ -match "^onCreate steps" } | Select-Object -First 1
  if ($sum) { S ("        " + $sum) }
}
S ""
S "MEDIAN over $Runs runs:"
S ("  open:  am start -W {0} ms, first frame {1} ms, stored list read {2} ms, Home rows {3} ms" -f (Med ($R | % { $_.Total })), (Med ($R | % { $_.Frame })), (Med ($R | % { $_.ListRead })), (Med ($R | % { $_.Home })))
S ("  keys:  janky {0} %, frame p90 {1} / p99 {2} ms, frames of 200 ms or more {3}, largest Choreographer skip {4} frames" -f (Med ($R | % { $_.Janky })), (Med ($R | % { $_.P90 })), (Med ($R | % { $_.P99 })), (Med ($R | % { $_.Over200 })), (Med ($R | % { $_.Skipped })))
if (-not $NoSports) { S ("  hub:   shown {0} ms, all leagues {1} ms" -f (Med ($R | % { $_.HubShown })), (Med ($R | % { $_.HubAll }))) }
S "Debug APK numbers of T-339 for comparison (not optimized): cold start 6.5 s, Home rows 9.6 s. Any gain is not measured until this ran."
