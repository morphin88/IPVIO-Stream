<#
 T-320a: GPU sweep on the Fire TV stick. One run measures the same key pattern for every drawing-step switch (bit of the test-build
 mask bb_mask, see BillboardPerfLogic): mask 0, each new bit alone, and all candidate fixes together.

 For the CI run given (-Run):
   1. adds the playlist with the debug APK of that run (weak1-autotest.ps1 -Quick -NoEmulatorStart -KeepAvdConfig -Run <id> -Restarts 1),
      skipped with -SkipAdd when the test app of that run already holds the playlist;
   2. installs the bench APK of the same run (same signing key) and compiles it (cmd package compile -m speed-profile -f);
   3. for each mask: cold start with --ei bb_mask <n>, wait 30 s, then the key part "top" (Hero and first row: Down/Up, 30 s) and the key
      part "rows" (Right and Left inside the rows, 30 s); the autotest_home extra before each part; gfxinfo reset before each part;
      frame time p50/p95/p99, frames of 200 ms or more, main / render / GPU split (framestats), a screenshot per mask and part;
   4. writes SUMMARY-gpu.txt (one table row per mask and part) and copies the readable files, scrubbed, to
      docs/quality/fire-tv-gpu-sweep-<date>/ and pushes them (skip with -NoPush).

 The playlist address is only read from %USERPROFILE%\.ipvio-autotest-url by weak1-autotest.ps1 (copied to the test app) and, for the
 scrubbing, its host name here (never printed). Needs: adb, gh logged in, the stick connected (adb connect <ip>:5555, or -StickIp),
 TV on and showing the stick, screensaver off. About 45 minutes for the 16 default masks (T-320b: -Preset Backdrop, 12 masks, about 35 minutes; T-320c: -Preset Bake, 10 runs, about 30 minutes). Start it with tools\device-test\t320-gpu-sweep.cmd.
 PowerShell 5.1 syntax, no modules. Not run by its author (no Windows in the cloud session): the first run may need small fixes.
#>
param(
  # the CI run (build.yml) whose debug and bench APKs are used
  [Parameter(Mandatory = $true)][string]$Run,
  # masks to measure, separated by commas (a text, so the command line cannot split it); empty = the default list
  # (T-320c: "<mask>:<mask2>" also sets the second mask bb_mask2, e.g. "64:15")
  [string]$Masks = "",
  # T-320b: a named mask list instead of the T-320a default: "Backdrop" = 0, 16384, each backdrop bit alone, own layer (16), all backdrop
  # candidates (12 masks, about 35 minutes). T-320c: "Bake" = 0, 16384, 2 (old live drawing), 64 (no hardware copy), each bake candidate of the
  # second mask bb_mask2 alone, all four, and 64 with all four (10 runs, about 30 minutes). T-342a: "Light" = 0, 16384 and the light
  # backdrop (0:16, 3 runs, about 10 minutes). T-524: "Still" = 0, 16384 and 0:32 (live pieces drawn every frame). "-Masks" wins when both are given. Empty = the T-320a list (16 masks).
  [string]$Preset = "",
  [int]$KeySeconds = 30,
  [int]$WaitSeconds = 30,
  # the playlist is already in the test app of this run
  [switch]$SkipAdd,
  # address of the stick on the local network; "adb connect <ip>:5555" is run first. Not written to any file.
  [string]$StickIp = "",
  [string]$Repo = "Emrodev/IPVIO-Stream",
  [string]$Branch = "claude/pensive-feynman-4k6z11",
  [switch]$NoPush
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
$out = Join-Path $repoDir "t320-gpu-sweep-$stamp"
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY-gpu.txt"
function Log($m) { $l = (Get-Date -Format "HH:mm:ss") + "  " + $m; Write-Host $l; Add-Content -Path (Join-Path $out "run.log") -Value $l }
function Die($m) { Log "ERROR: $m"; Add-Content $summary "ERROR: $m"; exit 2 }

# Bits of BillboardPerfLogic (T-320a, T-320b). Keep in step with the Kotlin file; the JVM test BillboardPerfLogicTest pins the numbers.
# a plain hashtable (an ordered dictionary would take an int as a position, not as a key); $bitOrder keeps the order
$bitNames = @{
  0       = "all on (default)"
  256     = "Hero picture off"
  512     = "Hero text off"
  1024    = "focus zoom off"
  2048    = "list layer off"
  4096    = "list clip off"
  8192    = "billboard info off"
  16384   = "billboard picture off"
  32768   = "Hero half resolution"
  65536   = "Hero cut (no fade)"
  131072  = "slideshow waits for keys"
  262144  = "wide card zoom off"
  524288  = "parallax off"
  1048576 = "Hero layer off"
  2097152 = "scroll cut"
  16      = "own layer for the picture"
  2       = "old live drawing (no bake)"
  64      = "no hardware copy"
  4194304   = "live preview off"
  8388608   = "trailer preview off"
  16777216  = "backdrop picture off"
  33554432  = "backdrop cut (no fade)"
  67108864  = "reading shade off"
  134217728 = "live preview late (3 s)"
  268435456 = "live preview stops on keys"
  536870912 = "live preview in SurfaceView"
}
$bitOrder = @(0, 256, 512, 1024, 2048, 4096, 8192, 16384, 32768, 65536, 131072, 262144, 524288, 1048576, 2097152)
$candidates = 4161536   # HERO_LOW_RES + HERO_CUT + HERO_CALM_KEYS + NO_WIDE_ZOOM + NO_PARALLAX + NO_HERO_LAYER + SCROLL_CUT
$bitNames[$candidates] = "all candidate fixes"
$bitOrder += $candidates
# T-320b: the backdrop bits and their combination (BACKDROP_CANDIDATES = LIVE_LATE + LIVE_KEYS + LIVE_SURFACE + NO_BB_FADE)
$backdropBits = @(4194304, 8388608, 16777216, 33554432, 67108864, 134217728, 268435456, 536870912)
$backdropCandidates = 973078528
$bitNames[$backdropCandidates] = "all backdrop candidates"
# the list of the preset "Backdrop": the same as BillboardPerfLogic.backdropSweepMasks()
$backdropList = @(0, 16384) + $backdropBits + @(16, $backdropCandidates)
# T-320c: the second mask (bb_mask2, BillboardBakeMask): BAKE_HALF 1, SETTLE_LONG 2, SHADE_LIVE 4, BAKE_IDLE 8. Old bits stay in the first mask.
# T-342a: LIGHT_BACKDROP 16 (the light background modelled on IMD TV, not a bake candidate)
$bit2Names = @{ 1 = "bake half size"; 2 = "settle 700 ms"; 4 = "reading shade drawn live"; 8 = "bake waits for key rest"; 16 = "light backdrop"; 32 = "still pieces drawn every frame" }
$bit2Order = @(1, 2, 4, 8, 16, 32)
# the list of the preset "Bake": pairs "<mask>:<mask2>", the same as BillboardBakeMask.sweepPairs()
$bakeList = @("0:0", "16384:0", "2:0", "64:0", "0:1", "0:2", "0:4", "0:8", "0:15", "64:15")
# T-342a: the list of the preset "Light", the same as BillboardBakeMask.lightSweepPairs()
$lightList = @("0:0", "16384:0", "0:16")
# T-524: the list of the preset "Still", the same as BillboardBakeMask.stillSweepPairs()
$stillList = @("0:0", "16384:0", "0:32")
# one entry per run: Mask, Mask2 and a Label for file names and tables ("64" or "64-b15"; an old mask keeps its old label)
function NewEntry([int]$m, [int]$m2) {
  $l = if ($m2 -eq 0) { "$m" } else { "$m-b$m2" }
  return [pscustomobject]@{ Mask = $m; Mask2 = $m2; Label = $l }
}
$maskList = New-Object System.Collections.ArrayList
if ($Masks.Trim()) {
  foreach ($t in ($Masks -split "[,; ]+")) {
    if ($t -match "^(\d+):(\d+)$") { [void]$maskList.Add((NewEntry ([int]$Matches[1]) ([int]$Matches[2]))) }
    elseif ($t -match "^\d+$") { [void]$maskList.Add((NewEntry ([int]$t) 0)) }
    elseif ($t) { Die "mask '$t' is not a number" }
  }
} elseif ($Preset.Trim()) {
  if ($Preset.Trim() -eq "Backdrop") { foreach ($k in $backdropList) { [void]$maskList.Add((NewEntry ([int]$k) 0)) } }
  elseif ($Preset.Trim() -eq "Bake") { foreach ($k in $bakeList) { $pr = $k.Split(":"); [void]$maskList.Add((NewEntry ([int]$pr[0]) ([int]$pr[1]))) } }
  elseif ($Preset.Trim() -eq "Light") { foreach ($k in $lightList) { $pr = $k.Split(":"); [void]$maskList.Add((NewEntry ([int]$pr[0]) ([int]$pr[1]))) } }
  elseif ($Preset.Trim() -eq "Still") { foreach ($k in $stillList) { $pr = $k.Split(":"); [void]$maskList.Add((NewEntry ([int]$pr[0]) ([int]$pr[1]))) } }
  else { Die "unknown -Preset '$Preset' (known: Backdrop, Bake, Light, Still)" }
} else { foreach ($k in $bitOrder) { [void]$maskList.Add((NewEntry ([int]$k) 0)) } }
if ($maskList.Count -eq 0) { Die "no mask to measure" }
function MaskName([int]$m, [int]$m2 = 0) {
  $names = @()
  if ($bitNames.ContainsKey($m)) { if ($m -ne 0) { $names += [string]$bitNames[$m] } }
  else {
    foreach ($k in ($bitOrder + $backdropBits + @(16))) { if ($k -ne 0 -and $k -ne $candidates -and (($m -band [int]$k) -ne 0)) { $names += $bitNames[$k] } }
    if ($names.Count -eq 0) { $names += "other bits" }
  }
  if ($m2 -eq 15) { $names += "all bake candidates" }
  else { foreach ($k in $bit2Order) { if (($m2 -band $k) -ne 0) { $names += $bit2Names[$k] } } }
  if ($names.Count -eq 0) { return [string]$bitNames[0] }
  return ($names -join " + ")
}

# ---- checks before the first step
if (-not (Test-Path "$env:USERPROFILE\.ipvio-autotest-url")) { Die "%USERPROFILE%\.ipvio-autotest-url is missing (one line with the playlist address)" }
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
function Wake {
  AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null
  $w = [regex]::Match((AdbT 15 @("shell", "dumpsys", "power")), "mWakefulness=(\w+)").Groups[1].Value
  if ($w -and $w -ne "Awake") { Log "  screen state: $w (TV off or screensaver? the frames need the picture)" }
}
function GoHome {
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_home", "true") | Out-Null
}
function Key([int]$code) { AdbT 10 @("shell", "input", "keyevent", "$code") | Out-Null }

# Same parsing as weak1-autotest.ps1 (copied: that script runs its main part when it is loaded).
function Med($v) { if (-not $v -or $v.Count -eq 0) { return "?" }; $a = @($v | Sort-Object); [Math]::Round($a[[int][Math]::Floor(($a.Count - 1) * 0.5)], 1) }
function Pct95($v) { if (-not $v -or $v.Count -eq 0) { return "?" }; $a = @($v | Sort-Object); [Math]::Round($a[[int][Math]::Floor(($a.Count - 1) * 0.95)], 1) }
function ParseFrames([string]$g, $seen, $into) {
  $inData = $false; $idx = $null
  foreach ($line in ($g -split "`r?`n")) {
    if ($line -match "^---PROFILEDATA---") { $inData = -not $inData; $idx = $null; continue }
    if (-not $inData) { continue }
    $f = $line.Trim().Split(",")
    if (-not $idx) {
      if ($f[0] -eq "Flags") { $idx = @{}; for ($i = 0; $i -lt $f.Length; $i++) { $idx[$f[$i]] = $i } }
      continue
    }
    if ($f.Length -lt 14 -or -not $idx.ContainsKey("IntendedVsync")) { continue }
    try {
      if (([long]$f[$idx["Flags"]] -band 1) -ne 0) { continue }
      $key = [string]$f[$idx["IntendedVsync"]]
      if ($seen.ContainsKey($key)) { continue }
      $seen[$key] = 1
      $iv = [double]$f[$idx["IntendedVsync"]]
      $hs = [double]$f[$idx["HandleInputStart"]]; if ($hs -le 0) { $hs = $iv }
      $sq = [double]$f[$idx["SyncQueued"]]; $ss = [double]$f[$idx["SyncStart"]]
      $sw = [double]$f[$idx["SwapBuffers"]]; $fc = [double]$f[$idx["FrameCompleted"]]
      $gpu = $null
      if ($idx.ContainsKey("GpuCompleted") -and $idx["GpuCompleted"] -lt $f.Length) { $gc = [double]$f[$idx["GpuCompleted"]]; if ($gc -gt $sw) { $gpu = ($gc - $sw) / 1e6 } }
      [void]$into.Add([pscustomobject]@{ Main = ($sq - $hs) / 1e6; Render = ($sw - $ss) / 1e6; Gpu = $gpu; Total = ($fc - $iv) / 1e6 })
    } catch { }
  }
}
function Over200([string]$g) {
  $h = [regex]::Match($g, "HISTOGRAM:([^\r\n]*)").Groups[1].Value
  if (-not $h) { return "?" }
  $n = 0; foreach ($m in [regex]::Matches($h, "(\d+)ms=(\d+)")) { if ([int]$m.Groups[1].Value -ge 200) { $n += [int]$m.Groups[2].Value } }
  $n
}

Add-Content $summary "T-320a GPU sweep, CI run $Run, $(Get-Date -Format 'yyyy-MM-dd HH:mm')"
Add-Content $summary ("device: " + ((& adb shell getprop ro.product.model 2>$null) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release 2>$null) -join "").Trim())
Add-Content $summary "key part top: Down and Up between the Hero and the first row; key part rows: Right and Left inside the rows; $KeySeconds s each, one key every 400 ms, wait $WaitSeconds s after the start"
Log "masks: $(($maskList | ForEach-Object { $_.Label }) -join ', '), CI run $Run. Keep the TV on and showing the stick; do not use the remote."

# ---- 1. playlist with the debug APK of the run
if (-not $SkipAdd) {
  Log "step 1: adding the playlist with the debug APK of run $Run (weak1-autotest.ps1, about 5 minutes)"
  $t0 = Get-Date
  & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $here "weak1-autotest.ps1") -Quick -NoEmulatorStart -KeepAvdConfig -Run $Run -Restarts 1
  $rc = $LASTEXITCODE
  $d = Get-ChildItem $repoDir -Directory -Filter "weak1-report-*" | Where-Object { $_.CreationTime -ge $t0.AddSeconds(-5) } | Sort-Object CreationTime | Select-Object -Last 1
  if ($d) { Rename-Item $d.FullName ("t320-add-" + $stamp) -ErrorAction SilentlyContinue }
  Log "  playlist step ended with exit code $rc (folder t320-add-$stamp)"
  if ($rc -eq 2) { Die "the playlist step stopped with an error (see t320-add-$stamp\SUMMARY.txt); nothing was measured" }
  Add-Content $summary "playlist added with the debug APK of run $Run (exit code $rc)"
} else { Log "step 1 skipped (-SkipAdd)"; Add-Content $summary "playlist step skipped (-SkipAdd)" }

# ---- 2. bench APK of the same run, install, compile
Log "step 2: bench APK of run $Run"
$sha = (& gh api "repos/$Repo/actions/runs/$Run" --jq ".head_sha") -join ""
Add-Content $summary "build: CI run $Run, commit $sha, bench (optimized, not debuggable)"
$dl = Join-Path $out "apk"
& gh run download $Run -R $Repo -n "ipvio-stream-bench" -D $dl 2>&1 | Out-Null
$apk = $null
$f = Get-ChildItem $dl -Recurse -Filter *.apk -ErrorAction SilentlyContinue | Select-Object -First 1
if ($f) { $apk = $f.FullName }
if (-not $apk) { Die "the bench APK of run $Run was not found (artifact ipvio-stream-bench)" }
$ins = (& adb install -r $apk 2>&1) -join " "
if ($ins -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match") { Die "the installed test app has another signing key, so its playlist cannot be kept. Run again without -SkipAdd (the debug APK of this run replaces the test app and adds the playlist)" }
if ($ins -notmatch "Success") { Die "install failed: $ins" }
Log "  installed; first start, then compile (cmd package compile -m speed-profile -f)"
Wake
AdbT 90 @("shell", "am", "start", "-W", "-n", "$Pkg/$Act") | Out-Null
Start-Sleep 12
AdbT 30 @("shell", "am", "force-stop", $Pkg) | Out-Null
$cr = AdbT 300 @("shell", "cmd", "package", "compile", "-m", "speed-profile", "-f", $Pkg)
Log ("  compile: " + (($cr -split "`n" | Select-Object -First 2) -join " ").Trim())

# ---- 3. one key part
$rows = New-Object System.Collections.ArrayList
$pathRows = New-Object System.Collections.ArrayList
function KeyPart([string]$mask, [string]$part) {
  Wake
  GoHome
  Start-Sleep -Milliseconds 2000
  if ($part -eq "rows") { Key 20; Start-Sleep -Milliseconds 700; Key 20; Start-Sleep -Milliseconds 900 }
  AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
  AdbT 20 @("logcat", "-c") | Out-Null   # T-524: only the BBPATH lines of this part
  $pattern = if ($part -eq "top") { @(20, 19) } else { @(22, 22, 22, 22, 22, 22, 21, 21, 21, 21, 21, 21) }   # 19 up, 20 down, 21 left, 22 right
  $t0 = Get-Date; $n = 0; $lastHome = Get-Date; $lastDump = Get-Date
  $seen = @{}; $fr = New-Object System.Collections.ArrayList
  while (((Get-Date) - $t0).TotalSeconds -lt $KeySeconds) {
    Key ([int]$pattern[$n % $pattern.Count])
    $n++
    Start-Sleep -Milliseconds 400
    # top: back to the Hero every 15 s so a drifting focus does not leave the top; rows: not needed
    if ($part -eq "top" -and ((Get-Date) - $lastHome).TotalSeconds -ge 15) { $lastHome = Get-Date; GoHome }
    if (((Get-Date) - $lastDump).TotalSeconds -ge 8) { $lastDump = Get-Date; ParseFrames (AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "framestats")) $seen $fr }
  }
  ParseFrames (AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "framestats")) $seen $fr
  $g = AdbT 30 @("shell", "dumpsys", "gfxinfo", $Pkg)
  $g | Out-File (Join-Path $out "gfxinfo-m$mask-$part.txt") -Encoding utf8
  # T-524: frames and slow frames per billboard way (lines "BBPATH none=f/s baked=f/s still=f/s box=f/s full=f/s"), added up
  $sums = [ordered]@{}
  foreach ($l in ((AdbT 30 @("logcat", "-d", "-s", "IPVIO-AUTO:I")) -split "`r?`n")) {
    if ($l -notmatch "BBPATH ") { continue }
    foreach ($m in [regex]::Matches($l, "(\w+)=(\d+)/(\d+)")) {
      $k = $m.Groups[1].Value
      if (-not $sums.Contains($k)) { $sums[$k] = @(0, 0) }
      $sums[$k] = @(($sums[$k][0] + [int]$m.Groups[2].Value), ($sums[$k][1] + [int]$m.Groups[3].Value))
    }
  }
  if ($sums.Count -gt 0) { [void]$pathRows.Add("mask $mask $($part): " + (($sums.Keys | ForEach-Object { "$_=$($sums[$_][0])/$($sums[$_][1])" }) -join " ")) }
  function Num($re) { $m = [regex]::Match($g, $re); if ($m.Success) { $m.Groups[1].Value } else { "?" } }
  AdbT 30 @("shell", "screencap", "-p", "/sdcard/ipvio-sweep.png") | Out-Null
  AdbT 60 @("pull", "/sdcard/ipvio-sweep.png", (Join-Path $out "shot-m$mask-$part.png")) | Out-Null
  AdbT 10 @("shell", "rm", "/sdcard/ipvio-sweep.png") | Out-Null
  if ($g -match "Failure while dumping") { Log "  gfxinfo: the app did not answer the dump (main thread busy)" }
  $gp = @($fr | Where-Object { $null -ne $_.Gpu } | ForEach-Object { $_.Gpu })
  $r = [pscustomobject]@{
    Mask = $mask; Part = $part; Keys = $n
    Frames = Num "Total frames rendered:\s+(\d+)"
    P50 = Num "50th percentile:\s+(\d+)ms"; P95 = Num "95th percentile:\s+(\d+)ms"; P99 = Num "99th percentile:\s+(\d+)ms"
    Over200 = Over200 $g
    MainP95 = Pct95 @($fr | ForEach-Object { $_.Main })
    RenderP95 = Pct95 @($fr | ForEach-Object { $_.Render })
    GpuMed = Med $gp; GpuP95 = Pct95 $gp
    Seen = $fr.Count
  }
  Log ("  {0}: {1} keys, {2} frames, p50 {3} / p95 {4} / p99 {5} ms, >=200 ms: {6}, main p95 {7}, render p95 {8}, GPU median {9} / p95 {10}" -f $part, $r.Keys, $r.Frames, $r.P50, $r.P95, $r.P99, $r.Over200, $r.MainP95, $r.RenderP95, $r.GpuMed, $r.GpuP95)
  [void]$rows.Add($r)
}

# ---- 4. the sweep
$applied = @{}
$labelNames = @{}
$mi = 0
foreach ($entry in $maskList) {
  $mask = $entry.Mask; $mask2 = $entry.Mask2; $label = $entry.Label
  $mi++
  $labelNames[$label] = MaskName $mask $mask2
  if (-not (Reconnect)) { Log "stick not connected, waiting 60 s"; Start-Sleep 60; if (-not (Reconnect)) { Log "stick still not connected: mask $mask skipped"; continue } }
  Log ("mask {0} of {1}: {2} ({3})" -f $mi, $maskList.Count, $label, (MaskName $mask $mask2))
  AdbT 30 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 3
  AdbT 20 @("logcat", "-c") | Out-Null
  Wake
  # the second mask is sent only when it is not 0: every older run keeps its old command line (the app takes bb_mask alone as bb_mask2 = 0)
  $maskArgs = @("--ei", "bb_mask", "$mask")
  if ($mask2 -ne 0) { $maskArgs += @("--ei", "bb_mask2", "$mask2") }
  $st = AdbT 90 (@("shell", "am", "start", "-W", "-n", "$Pkg/$Act") + $maskArgs)
  $cm = [regex]::Match($st, "TotalTime:\s*(\d+)").Groups[1].Value
  if (-not $cm) { $cm = "?"; AdbT 30 (@("shell", "am", "start", "-n", "$Pkg/$Act") + $maskArgs) | Out-Null }
  Log "  cold start to the first frame: $cm ms; waiting $WaitSeconds s"
  Start-Sleep $WaitSeconds
  # the app logs "BBMASK <n>" when the mask changes (not for 0, which is the start value)
  $lc = AdbT 30 @("logcat", "-d", "-v", "time", "-s", "IPVIO-AUTO:I")
  # T-320c: the second mask has its own line "BBMASK2 <n>"
  $ok = if ($mask -eq 0) { $true } else { $lc -match ("BBMASK " + $mask + "\b") }
  if ($ok -and $mask2 -ne 0) { $ok = [bool]($lc -match ("BBMASK2 " + $mask2 + "\b")) }
  $applied[$label] = $ok
  if (-not $ok) { Log "  WARNING: the app did not report mask $label (older APK, or the intent extra did not arrive)" }
  KeyPart $label "top"
  KeyPart $label "rows"
}

# ---- 5. summary
$fmt = "{0,-10} {1,-26} {2,-5} {3,5} {4,6} {5,5} {6,5} {7,5} {8,6} {9,7} {10,8} {11,7} {12,7}"
Add-Content $summary ""
Add-Content $summary ($fmt -f "mask", "name", "part", "keys", "frames", "p50", "p95", "p99", ">=200ms", "mainP95", "renderP95", "gpuMed", "gpuP95")
foreach ($r in $rows) {
  Add-Content $summary ($fmt -f $r.Mask, [string]$labelNames[[string]$r.Mask], $r.Part, $r.Keys, $r.Frames, $r.P50, $r.P95, $r.P99, $r.Over200, $r.MainP95, $r.RenderP95, $r.GpuMed, $r.GpuP95)
}
if ($pathRows.Count -gt 0) {
  Add-Content $summary ""
  Add-Content $summary "billboard way per frame, frames/slow frames over 33 ms (T-524):"
  foreach ($p in $pathRows) { Add-Content $summary $p }
}
Add-Content $summary ""
Add-Content $summary "times in ms; p50/p95/p99 from gfxinfo of the whole part, main/render/GPU from framestats (the last 120 frames read every 8 s); GPU is empty before Android 8"
$bad = @($applied.Keys | Where-Object { -not $applied[$_] })
if ($bad.Count -gt 0) { Add-Content $summary ("WARN  masks the app did not report: " + ($bad -join ", ") + " (the numbers of these rows may be those of mask 0)") }
Add-Content $summary "screenshots: shot-m<mask>-<part>.png (a switch that removes a drawing step may look wrong on purpose)"
Log "summary: $summary"

# ---- 6. copy the readable files without personal data, commit, push
$dest = Join-Path $repoDir ("docs\quality\fire-tv-gpu-sweep-" + (Get-Date -Format "yyyy-MM-dd-HHmm"))
New-Item -ItemType Directory -Force $dest | Out-Null
$repoRx = [regex]::Escape($repoDir)
$hostRx = $null
try {
  $u = ((Get-Content "$env:USERPROFILE\.ipvio-autotest-url" -TotalCount 1) -join "").Trim()
  $h = ([uri]$u).Host
  if ($h) { $hostRx = [regex]::Escape($h) }
} catch { }
foreach ($pat in @("SUMMARY-gpu.txt", "run.log", "gfxinfo-m*.txt", "shot-m*.png")) {
  foreach ($f in (Get-ChildItem $out -File -Filter $pat -ErrorAction SilentlyContinue)) {
    if ($f.Extension -eq ".png") { Copy-Item $f.FullName (Join-Path $dest $f.Name); continue }
    $t = Get-Content $f.FullName -Raw -ErrorAction SilentlyContinue
    if ($null -eq $t) { $t = "" }
    $t = [regex]::Replace($t, $repoRx, "<repo>", "IgnoreCase")
    if ($hostRx) { $t = [regex]::Replace($t, $hostRx, "<provider>", "IgnoreCase") }
    if ($env:USERPROFILE) { $t = [regex]::Replace($t, [regex]::Escape($env:USERPROFILE), "<home>", "IgnoreCase") }
    $t = [regex]::Replace($t, '[A-Za-z]:\\Users\\[^\\\s"]+', "<home>")
    $t = [regex]::Replace($t, '\b(?:192\.168(?:\.\d{1,3}){2}|(?:10|127)(?:\.\d{1,3}){3}|172\.(?:1[6-9]|2\d|3[01])(?:\.\d{1,3}){2})(?::\d+)?\b', "<lan-ip>")
    $t = [regex]::Replace($t, '(?i)\b(?:https?|rtmp|rtsp|udp)://[^\s"''<>]+', "<address>")
    [System.IO.File]::WriteAllText((Join-Path $dest $f.Name), $t, (New-Object System.Text.UTF8Encoding($false)))
  }
}
Log "result files copied to $($dest.Substring($repoDir.Length + 1))"
Write-Host ""
Write-Host (Get-Content $summary -Raw)

if ($NoPush) { Log "not pushed (-NoPush). The folder $dest holds the files to send."; exit 0 }
$cur = ((& git rev-parse --abbrev-ref HEAD 2>$null) -join "").Trim()
if ($cur -ne $Branch) { Log "not pushed: the repository is on branch '$cur', not $Branch. Send the folder $dest instead."; exit 0 }
& git add -- $dest
& git commit -q -m "Add T-320 Fire TV GPU sweep (CI run $Run)" -- $dest
& git pull -q --no-rebase origin $Branch
& git push -q origin $Branch
if ($LASTEXITCODE -eq 0) { Log "pushed to $Branch" } else { Log "push failed: send the folder $dest instead" }
