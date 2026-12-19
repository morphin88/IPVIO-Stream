<#
 T-340: what blocks the main thread right after the start? Bench APK (test app ID com.ipvio.stream.test) on the Fire TV stick.
 Per cold start it reads the StartPerf lines written by StallPerf (test builds only):
   "stall at=<ms after process start> dur=<ms> <handler and callback>"   every main-looper message of 100 ms or more
   "frames first 30 s: total=N slow=N (P%) frozen=N max=N ms p90=N p99=N"   frame intervals of the first 30 s (written once, at 30 s)
 and from gfxinfo the janky % of the same time. Optional -Keys: arrow keys from +2 s to +22 s (use right after the start).
 Does NOT install anything. Do not use the remote during a run without -Keys. Result: t340-stalls-<date>-<HHmm>\SUMMARY.txt (send this file).
 Separate from t339-start-perf.ps1 on purpose. The script has not been run by the author (no PowerShell, no device).
#>
param(
  [string]$StickIp = "",
  [int]$Runs = 3,
  [int]$WindowSeconds = 34,    # how long to wait after the start (the app writes the frame line at 30 s)
  [switch]$Keys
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
$out = Join-Path (Get-Location) ("t340-stalls-" + (Get-Date -Format "yyyyMMdd-HHmm"))
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY.txt"
function S($t) { Add-Content $summary $t; Write-Host $t }
AdbT 10 @("shell", "setprop", "log.tag.StartPerf", "D") | Out-Null   # Fire OS drops debug lines otherwise (until the next reboot)
S ("T-340 stall check, " + (Get-Date -Format "yyyy-MM-dd HH:mm") + ", $Pkg $vn")
S ("device: " + ((& adb shell getprop ro.product.model) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release) -join "").Trim())
S ("runs: $Runs, window $WindowSeconds s" + $(if ($Keys) { ", arrow keys +2 s to +22 s" } else { ", no keys" }))

$R = @()
for ($i = 1; $i -le $Runs; $i++) {
  Write-Host "--- run $i of $Runs (cold start)"
  AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null
  AdbT 15 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 4
  AdbT 10 @("logcat", "-c") | Out-Null
  $t0 = Get-Date
  AdbT 60 @("shell", "am", "start", "-W", "-n", "$Pkg/$Act") | Out-Null
  AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
  if ($Keys) {
    $wait = 2 - ((Get-Date) - $t0).TotalSeconds
    if ($wait -gt 0) { Start-Sleep -Milliseconds ([int]($wait * 1000)) }
    $pattern = @(20, 22, 22, 22, 22, 22, 20, 22, 22, 22, 22, 22, 19, 19); $k0 = Get-Date; $n = 0
    while (((Get-Date) - $k0).TotalSeconds -lt 20) { AdbT 10 @("shell", "input", "keyevent", "$($pattern[$n % $pattern.Count])") | Out-Null; $n++; Start-Sleep -Milliseconds 400 }
  }
  $wait = $WindowSeconds - ((Get-Date) - $t0).TotalSeconds
  if ($wait -gt 0) { Start-Sleep -Milliseconds ([int]($wait * 1000)) }
  $g = AdbT 30 @("shell", "dumpsys", "gfxinfo", $Pkg)
  Set-Content (Join-Path $out "run$i-gfxinfo.txt") $g
  $janky = if ($g -match "Janky frames:\s+\d+\s+\(([\d.]+)%\)") { $Matches[1] } else { "?" }
  $lines = @((AdbT 15 @("logcat", "-d", "-s", "StartPerf:D")) -split "`r?`n" | Where-Object { $_ -match "StartPerf\s*:" } | ForEach-Object { ($_ -replace '^.*StartPerf\s*:\s*', '').Trim() })
  Set-Content (Join-Path $out "run$i-startperf.txt") $lines
  $stalls = @($lines | Where-Object { $_ -match "^stall at=\d+ dur=\d+" } | ForEach-Object {
    $m = [regex]::Match($_, "^stall at=(\d+) dur=(\d+) (.*)$"); [pscustomobject]@{ At = [int]$m.Groups[1].Value; Dur = [int]$m.Groups[2].Value; What = $m.Groups[3].Value } })
  $fl = $lines | Where-Object { $_ -match "^frames first " } | Select-Object -First 1
  $slowPct = if ($fl -and $fl -match "\(([\d.]+)%\)") { $Matches[1] } else { "?" }
  $frozen = if ($fl -and $fl -match "frozen=(\d+)") { $Matches[1] } else { "?" }
  $maxMs = if ($fl -and $fl -match "max=(\d+) ms") { $Matches[1] } else { "?" }
  $total = ($stalls | Measure-Object -Property Dur -Sum).Sum; if (-not $total) { $total = 0 }
  $longest = if ($stalls.Count) { ($stalls | Measure-Object -Property Dur -Maximum).Maximum } else { 0 }
  $R += [pscustomobject]@{ Stalls = $stalls.Count; StallMs = $total; Longest = $longest; SlowPct = $slowPct; Frozen = $frozen; MaxFrame = $maxMs; Janky = $janky }
  S ""
  S ("run {0}: {1} stalls of 100 ms or more (sum {2} ms, longest {3} ms); frames: slow {4} %, frozen {5}, longest interval {6} ms; gfxinfo janky {7} %" -f $i, $stalls.Count, $total, $longest, $slowPct, $frozen, $maxMs, $janky)
  if (-not $fl) { S "        no 'frames first' line: the app is not a test build, log.tag.StartPerf is not D, or 30 s have not passed" }
  S "        longest stalls (ms after process start, duration, what ran):"
  $stalls | Sort-Object Dur -Descending | Select-Object -First 8 | ForEach-Object { S ("          at {0} ms  {1} ms  {2}" -f $_.At, $_.Dur, $_.What) }
  $gc = @((AdbT 15 @("logcat", "-d", "-s", "art:I", "dalvikvm:I")) -split "`r?`n" | Where-Object { $_ -match "paused" })
  S ("        GC pause lines in logcat: {0}" -f $gc.Count)
}
S ""
S "MEDIAN over $Runs runs:"
S ("  stalls {0} (sum {1} ms, longest {2} ms); slow frames {3} %, frozen {4}, longest frame interval {5} ms, gfxinfo janky {6} %" -f (Med ($R | % { $_.Stalls })), (Med ($R | % { $_.StallMs })), (Med ($R | % { $_.Longest })), (Med ($R | % { $_.SlowPct })), (Med ($R | % { $_.Frozen })), (Med ($R | % { $_.MaxFrame })), (Med ($R | % { $_.Janky })))
