<#
 Automatic weak-device test (chain T-300 to T-307) on the Windows PC. No manual steps: it starts the emulator, installs the
 test APK of the newest green CI run, runs the in-app autotest (phase 1, restart, phase 2) with the playlist address from a
 file, samples memory while it runs, collects logs and writes one folder with a verdict.

 Needs: Android SDK (adb, emulator), an AVD (default name weak1), GitHub CLI "gh" logged in (or pass -Apk).
 Playlist address: one line in %USERPROFILE%\.ipvio-autotest-url (never on a command line, never in a log or report).
 Start it with tools\device-test\weak1-autotest.cmd (arguments are passed on).
 Not run by its author (no Windows, no Android SDK in the cloud session): the first run may need small fixes.
 T-319: result files also come from the app's logcat lines (tag IPVIO-AUTO) when the file path gives nothing; the key test brings the app
 back to Home (test-build intent extra) and saves a screenshot after each key test.
#>
param(
  [string]$Avd = "weak1",
  [string]$Apk = "",
  [string]$Branch = "claude/pensive-feynman-4k6z11",
  [string]$Repo = "Emrodev/IPVIO-Stream",
  [string]$UrlFile = "$env:USERPROFILE\.ipvio-autotest-url",
  [int]$Phase1Minutes = 120,
  [switch]$NoEmulatorStart,
  [switch]$ColdBoot,
  # weak-device profile written into the AVD's config.ini before the start (the 16 Dec run had a 603 MB heap: not weak)
  [int]$RamMb = 1024,
  [int]$HeapMb = 256,
  [switch]$KeepAvdConfig,
  [int]$IdleSeconds = 60,
  # only the important part: add the playlist and wait for the guide (phase "a"), restart from the stored list (phase "b"),
  # idle check; no database steps, no reloads
  [switch]$Quick,
  # responsiveness: arrow keys pressed on Home right after the restart and again once everything is loaded; 0 = no key test
  [int]$KeySeconds = 60,
  # restarts measured one after the other (the second start reads the smaller stored window the first one wrote)
  [int]$Restarts = 2,
  # only the start test: keep the playlist the test app already holds (no data cleared, no add), measure the restarts
  [switch]$StartOnly,
  # T-318a: use the bench build (artifact ipvio-stream-bench: optimized like the release, not debuggable, debug key, test app ID).
  # Needs -StartOnly: the app is not debuggable, so run-as does not work and the playlist address cannot be copied in.
  [switch]$Bench,
  # T-318a: use this CI run (build.yml) instead of the newest green one. For the bench build take the run whose debug APK added the
  # playlist (same debug key, so the stored playlist stays); a later run may have another debug key (see the note at the install step).
  [string]$Run = "",
  # T-318d: mark the playlist refresh of each measured restart as due (test builds only), so frames during the silent refresh
  # (60 s after Home, 20 s without keys) can be measured; the stored list is refreshed from the server then
  [switch]$RefreshDue
)
if ($Bench -and -not $StartOnly) { Write-Host "-Bench needs -StartOnly (the bench app is not debuggable: no run-as, no address copy). Add the playlist with the debug build first."; exit 2 }
if ($StartOnly) { $Quick = $true }
$ErrorActionPreference = "Continue"
$Pkg = "com.ipvio.stream.test"
$Act = "com.ipvio.stream.MainActivity"
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$env:Path = "$sdk\platform-tools;$sdk\emulator;$env:Path"
$out = Join-Path (Get-Location) ("weak1-report-" + (Get-Date -Format "yyyyMMdd-HHmm"))
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY.txt"
function Log($m) { $l = (Get-Date -Format "HH:mm:ss") + "  " + $m; Write-Host $l; Add-Content -Path (Join-Path $out "run.log") -Value $l }
function Die($m) { Log "ERROR: $m"; Add-Content $summary "ERROR: $m"; exit 2 }
# not named Adb: PowerShell names are case-insensitive, so `& adb` inside a function Adb would call the function itself (endless recursion)
function AdbRun { & adb.exe @args 2>&1 }
# adb with a time limit: a call that does not return (Fire TV, 16 Dec: "am start -W" never came back) is ended and gives ""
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
# The screen must be on: with the TV off or the screensaver on, Home is never drawn (no start time, no frames)
function Wake {
  AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null
  $w = [regex]::Match((AdbT 15 @("shell", "dumpsys", "power")), "mWakefulness=(\w+)").Groups[1].Value
  if ($w -and $w -ne "Awake") { Log "  screen state: $w (TV off or screensaver? start time and key test need the picture)" }
}
# T-318a: the app writes its result files to /sdcard/Android/data/<package>/files/ (readable by adb shell, also for the bench build);
# an older debug APK only has them in files/ (run-as, debuggable only)
# T-319: the 16 Dec bench run on the Fire TV stick read none of these files. The app also writes every result file, live dump and progress
# line to logcat (tag IPVIO-AUTO, chunks of at most 3,000 characters, format and reassembly rule in AutoLogLogic.kt; this is the same rule).
# The file path stays the first choice; when it gives nothing, the files are rebuilt from the script's own logcat capture (logcat.txt).
$script:lcPos = [long]0
$script:lcGroups = New-Object System.Collections.Hashtable
$script:lcFiles = New-Object System.Collections.Hashtable
$script:lcSeen = New-Object System.Collections.Hashtable
$script:lsDone = $false
function LcUnescape([string]$s) {
  [regex]::Replace($s, '\\(u[0-9a-fA-F]{4}|.)', [System.Text.RegularExpressions.MatchEvaluator]{
    param($m)
    $v = $m.Groups[1].Value
    if ($v.Length -eq 5) { [string][char][Convert]::ToInt32($v.Substring(1), 16) }
    elseif ($v -ceq "n") { "`n" }
    elseif ($v -ceq "r") { "`r" }
    elseif ($v -ceq "t") { "`t" }
    elseif ($v -ceq "p") { "|" }
    elseif ($v -ceq "\") { "\" }
    else { $m.Value }
  })
}
# one message "AUTO1|<W or A>|<id>|<name>|<seq>/<total>|<payload>"; a group (name + id) is complete when seq 1..total are all there
function LcAdd([string]$msg) {
  $f = $msg.Split([char[]]@('|'), 6)
  if ($f.Length -lt 6 -or $f[0] -cne "AUTO1" -or ($f[1] -cne "W" -and $f[1] -cne "A")) { return }
  $st = $f[4].Split([char[]]@('/'))
  if ($st.Length -ne 2) { return }
  $seq = 0; $total = 0
  if (-not [int]::TryParse($st[0], [ref]$seq) -or -not [int]::TryParse($st[1], [ref]$total)) { return }
  if (-not $f[2] -or -not $f[3] -or $seq -lt 1 -or $total -lt 1 -or $seq -gt $total) { return }
  $key = $f[3] + "|" + $f[2]
  $g = $script:lcGroups[$key]
  if ($null -eq $g) { $g = @{ Mode = $f[1]; Name = $f[3]; Total = $total; Parts = @{}; Bad = $false; Done = $false }; $script:lcGroups[$key] = $g }
  if ($g.Bad -or $g.Done) { return }
  if ($g.Total -ne $total -or $g.Mode -cne $f[1]) { $g.Bad = $true; return }
  if ($g.Parts.ContainsKey($seq)) { return }
  $g.Parts[$seq] = $f[5]
  if ($g.Parts.Count -eq $g.Total) {
    $g.Done = $true
    $sb = New-Object System.Text.StringBuilder
    for ($i = 1; $i -le $g.Total; $i++) { [void]$sb.Append($g.Parts[$i]) }
    $t = LcUnescape $sb.ToString()
    # W replaces the file (the latest complete write wins), A appends (progress lines)
    if ($g.Mode -ceq "A" -and $script:lcFiles.ContainsKey($g.Name)) { $script:lcFiles[$g.Name] = $script:lcFiles[$g.Name] + $t } else { $script:lcFiles[$g.Name] = $t }
    $g.Parts = @{}
  }
}
# reads only the bytes that logcat.txt gained since the last call (whole lines only; the file is still being written)
function LcRead([string]$path) {
  $buf = $null; $n = 0
  try {
    $fs = New-Object System.IO.FileStream($path, [System.IO.FileMode]::Open, [System.IO.FileAccess]::Read, [System.IO.FileShare]::ReadWrite)
    try {
      $len = $fs.Length
      if ($len -le $script:lcPos) { return }
      [void]$fs.Seek($script:lcPos, [System.IO.SeekOrigin]::Begin)
      $buf = New-Object byte[] ([int]($len - $script:lcPos))
      $n = $fs.Read($buf, 0, $buf.Length)
    } finally { $fs.Dispose() }
  } catch { return }
  if ($n -le 0) { return }
  $last = [Array]::LastIndexOf($buf, [byte]10, $n - 1)
  if ($last -lt 0) { return }
  $script:lcPos = $script:lcPos + $last + 1
  $text = [System.Text.Encoding]::UTF8.GetString($buf, 0, $last + 1)
  foreach ($m in [regex]::Matches($text, 'AUTO1\|[^\r\n]*')) { LcAdd $m.Value }
}
function LcFile([string]$name) {
  $p = Join-Path $out "logcat.txt"
  if (Test-Path $p) { LcRead $p }
  if ($script:lcFiles.ContainsKey($name)) { return [string]$script:lcFiles[$name] }
  ""
}
# once per run and source: which path delivered a result file
function LcNote([string]$src) {
  if ($script:lcSeen.ContainsKey($src)) { return }
  $script:lcSeen[$src] = 1
  Log "result files are read from: $src"
}
# once per run: what the app's folder on shared storage looks like for adb shell (output only; helps to find why the files are not readable)
function SaveFilesLs {
  if ($script:lsDone) { return }
  $script:lsDone = $true
  (AdbRun shell ls -l "/sdcard/Android/data/$Pkg/files/") | ForEach-Object { "$_" } | Out-File (Join-Path $out "files-ls.txt") -Encoding utf8
}
# T-318a: the app writes its result files to /sdcard/Android/data/<package>/files/ (readable by adb shell, also for the bench build);
# an older debug APK only has them in files/ (run-as, debuggable only); T-319: then the logcat copy
function AppCat($f) {
  $t = (& adb exec-out "cat /sdcard/Android/data/$Pkg/files/$f" 2>$null) -join "`n"
  if ($t -and $t -notmatch "No such file|Permission denied") { LcNote "shared-storage file (/sdcard/Android/data/$Pkg/files/)"; return $t }
  if (-not $Bench) {
    $t = (& adb exec-out "run-as $Pkg cat files/$f" 2>$null) -join "`n"
    if ($t -and $t -notmatch "No such file|Permission denied|not debuggable|unknown package") { LcNote "run-as (files/ of the debug app)"; return $t }
  }
  $t = LcFile $f
  if ($t) { LcNote "logcat copy (tag IPVIO-AUTO in logcat.txt)"; return $t }
  ""
}
function Med($v) { if (-not $v -or $v.Count -eq 0) { return "?" }; $a = @($v | Sort-Object); [Math]::Round($a[[int][Math]::Floor(($a.Count - 1) * 0.5)], 1) }
function Pct95($v) { if (-not $v -or $v.Count -eq 0) { return "?" }; $a = @($v | Sort-Object); [Math]::Round($a[[int][Math]::Floor(($a.Count - 1) * 0.95)], 1) }
# T-318a: per frame from "dumpsys gfxinfo <pkg> framestats" (the last 120 frames of one dump; ns -> ms): main thread = HandleInputStart to
# SyncQueued, render thread = SyncStart to SwapBuffers, GPU = SwapBuffers to GpuCompleted (empty before Android 8), total = IntendedVsync to
# FrameCompleted. Frames flagged "window layout changed" are skipped. The key is IntendedVsync, so the same frame is counted once.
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
# frames of 200 ms and more, from the gfxinfo histogram of the whole measuring time ("HISTOGRAM: 5ms=3 6ms=1 ... 4950ms=0")
function Over200([string]$g) {
  $h = [regex]::Match($g, "HISTOGRAM:([^\r\n]*)").Groups[1].Value
  if (-not $h) { return "?" }
  $n = 0; foreach ($m in [regex]::Matches($h, "(\d+)ms=(\d+)")) { if ([int]$m.Groups[1].Value -ge 200) { $n += [int]$m.Groups[2].Value } }
  $n
}
# CPU per thread of the app, 5, 15 and 30 s after a start (top -H); one file per start and time
function TopAt([string]$tag, [int]$sec) {
  $ap = ((& adb shell pidof $Pkg 2>$null) -join "").Trim()
  if (-not $ap) { return }
  (AdbT 30 @("shell", "top", "-H", "-b", "-n", "1", "-p", $ap)) -split "`n" | Select-Object -First 30 | Out-File (Join-Path $out ("threads-$tag-at$sec" + "s.txt")) -Encoding utf8
}

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Die "adb not found (SDK platform-tools)" }
if (-not $StartOnly -and (-not (Test-Path $UrlFile) -or (Get-Item $UrlFile).Length -eq 0)) { Die "put the playlist address (one line) into $UrlFile" }

# 0. weak-device profile of the AVD (a copy of the old config.ini is kept next to it as config.ini.before-weak1)
$avdHome = if ($env:ANDROID_AVD_HOME) { $env:ANDROID_AVD_HOME } else { Join-Path $env:USERPROFILE ".android\avd" }
$cfg = Join-Path $avdHome "$Avd.avd\config.ini"
$cfgChanged = $false
if (-not $KeepAvdConfig -and -not $NoEmulatorStart) {
  if (-not (Test-Path $cfg)) { Die "AVD config not found: $cfg (create the AVD '$Avd' in Android Studio, Android 9 to 11, TV or phone image)" }
  $lines = Get-Content $cfg
  $want = @{ "hw.ramSize" = "$RamMb"; "vm.heapSize" = "$HeapMb" }
  foreach ($k in $want.Keys) {
    $cur = $lines | Where-Object { $_ -match "^\s*$([regex]::Escape($k))\s*=" } | Select-Object -First 1
    $val = if ($cur) { ($cur -split "=", 2)[1].Trim() } else { "" }
    if ($val -ne $want[$k]) {
      if (-not $cfgChanged -and -not (Test-Path "$cfg.before-weak1")) { Copy-Item $cfg "$cfg.before-weak1" }
      $cfgChanged = $true
      if ($cur) { $lines = $lines | ForEach-Object { if ($_ -match "^\s*$([regex]::Escape($k))\s*=") { "$k=$($want[$k])" } else { $_ } } }
      else { $lines += "$k=$($want[$k])" }
    }
  }
  if ($cfgChanged) {
    $lines | Set-Content $cfg -Encoding ascii
    Log "AVD profile set: RAM $RamMb MB, app heap $HeapMb MB (cold boot needed)"
    $ColdBoot = $true
    if ((((& adb get-state 2>$null) -join "")) -eq "device") {
      Log "stopping the running emulator so the new profile applies"
      & adb emu kill 2>$null | Out-Null
      $tk = Get-Date
      while ((((& adb get-state 2>$null) -join "")) -eq "device" -and ((Get-Date) - $tk).TotalSeconds -lt 60) { Start-Sleep 2 }
      Start-Sleep 5
    }
  } else { Log "AVD profile already weak: RAM $RamMb MB, app heap $HeapMb MB" }
}

# 1. emulator
$state = (& adb get-state 2>$null) -join ""
if ($state -ne "device") {
  if ($NoEmulatorStart) { Die "no device connected" }
  Log "starting emulator $Avd"
  $args2 = @("-avd", $Avd, "-no-boot-anim")
  if ($ColdBoot) { $args2 += "-no-snapshot-load" }
  Start-Process -FilePath "$sdk\emulator\emulator.exe" -ArgumentList $args2 -WindowStyle Minimized | Out-Null
  & adb wait-for-device | Out-Null
  $t0 = Get-Date
  while (((& adb shell getprop sys.boot_completed 2>$null) -join "").Trim() -ne "1") {
    if (((Get-Date) - $t0).TotalMinutes -gt 10) { Die "emulator did not finish booting in 10 minutes" }
    Start-Sleep 5
  }
  Start-Sleep 10
}
Log "device ready"
# The 16 Dec quick run had dalvik.vm.heapsize 576m although config.ini said vm.heapSize=256 (newer system images ignore it).
# Set it for this boot only (adb root, works on images without Google Play), then restart the Android framework.
if (-not $KeepAvdConfig) {
  $hs = ((& adb shell getprop dalvik.vm.heapsize 2>$null) -join "").Trim()
  if ($hs -ne "${HeapMb}m") {
    Log "app heap is $hs, wanted ${HeapMb}m: setting it for this boot (adb root)"
    & adb root 2>$null | Out-Null
    Start-Sleep 3
    & adb wait-for-device | Out-Null
    & adb shell setprop dalvik.vm.heapsize "${HeapMb}m" 2>$null | Out-Null
    if ((((& adb shell getprop dalvik.vm.heapsize 2>$null) -join "").Trim()) -eq "${HeapMb}m") {
      & adb shell stop 2>$null | Out-Null
      Start-Sleep 2
      & adb shell start 2>$null | Out-Null
      $t0 = Get-Date
      Start-Sleep 10
      while (((& adb shell getprop sys.boot_completed 2>$null) -join "").Trim() -ne "1" -and ((Get-Date) - $t0).TotalMinutes -lt 5) { Start-Sleep 5 }
      Start-Sleep 10
      Log "app heap now $(((& adb shell getprop dalvik.vm.heapsize 2>$null) -join '').Trim())"
    } else { Log "could not set the app heap (no adb root on this image?): the app still counts as weak by its RAM" }
  }
}
$info = @()
$info += "avd: $Avd"
$info += "sdk level: " + ((& adb shell getprop ro.build.version.sdk) -join "").Trim()
$info += (& adb shell "cat /proc/meminfo" | Select-String "MemTotal|MemFree") -join " | "
$info += "heap size (dalvik.vm.heapsize, largeHeap): " + ((& adb shell getprop dalvik.vm.heapsize) -join "").Trim()
$info += "heap limit (dalvik.vm.heapgrowthlimit): " + ((& adb shell getprop dalvik.vm.heapgrowthlimit) -join "").Trim()
$info += "low ram flag (ro.config.low_ram): " + ((& adb shell getprop ro.config.low_ram) -join "").Trim()
$info | Out-File (Join-Path $out "device.txt") -Encoding utf8

# 2. APK
if (-not $Apk) {
  if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Die "pass -Apk <file>, or install and log in to the GitHub CLI (gh)" }
  if ($Run) { $run = $Run }
  else { $run = (& gh api "repos/$Repo/actions/workflows/build.yml/runs?branch=$Branch&status=success&per_page=1" --jq ".workflow_runs[0].id") -join "" }
  if (-not $run) { Die "no green build.yml run found for $Branch" }
  $sha = (& gh api "repos/$Repo/actions/runs/$run" --jq ".head_sha") -join ""
  Log "CI run $run (commit $sha)"
  Add-Content $summary "build: CI run $run, commit $sha"
  $dl = Join-Path $out "apk"
  $art = if ($Bench) { "ipvio-stream-bench" } else { "ipvio-stream-debug" }
  Add-Content $summary "build type: $(if ($Bench) { 'bench (optimized, not debuggable)' } else { 'debug (debuggable, no R8: slower than the app for users)' })"
  & gh run download $run -R $Repo -n $art -D $dl 2>&1 | Out-Null
  $Apk = (Get-ChildItem $dl -Recurse -Filter *.apk | Select-Object -First 1).FullName
}
if (-not $Apk -or -not (Test-Path $Apk)) { Die "no APK found" }
Log "APK: $Apk"

# 3. install, clear, copy the address (through cmd so the bytes stay as they are; only the size is checked afterwards)
# T-318a note: the debug key of a CI run can differ from the key of an earlier run (fresh runner, no stored debug keystore). A test app
# installed from another run then cannot be updated: it is uninstalled and its stored playlist is gone. The debug and the bench APK of
# the SAME run share one key, so: add the playlist with the debug APK of run N, then measure with -Bench -Run N.
$lostPlaylist = $false
$ins = AdbRun install -r $Apk
if (($ins -join " ") -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match") {
  Log "signature differs: uninstalling the test app once (its stored playlist is gone)"
  $lostPlaylist = $true
  AdbRun uninstall $Pkg | Out-Null
  $ins = AdbRun install $Apk
}
if (($ins -join " ") -notmatch "Success") { Die ("install failed: " + ($ins -join " ")) }
if ($StartOnly) {
  if ($Bench) {
    # not debuggable: run-as does not work, so the stored playlist cannot be listed; only a replaced app is detected here (the app's log is checked at the end)
    if ($lostPlaylist) { Die "bench: the installed test app had another signing key and was uninstalled, its playlist is gone. Install the debug APK of the same CI run (weak1-autotest.cmd -Run <id> without -Bench -StartOnly), add the playlist once, then repeat with -Bench -Run <id>" }
  } else {
    $has = ((& adb shell "run-as $Pkg ls files" 2>$null) -join " ")
    if ($lostPlaylist -or $has -notmatch "\.gz|\.bin|\.db|pl_") { Die "start test: the test app holds no playlist yet (or its signing key changed); run once without -StartOnly" }
  }
  Log "start test only: the stored playlist of the test app is kept"
} else {
AdbRun shell pm clear $Pkg | Out-Null
& cmd /c "type `"$UrlFile`" | adb shell `"run-as $Pkg sh -c 'mkdir -p files && cat > files/autotest.url'`"" | Out-Null
$want = (Get-Item $UrlFile).Length
$got = ((& adb shell "run-as $Pkg sh -c 'wc -c < files/autotest.url'" 2>$null) -join "").Trim()
if ([string]$want -ne $got) { Die "address file not copied (sizes $want / $got); nothing was run" }
}

# 4. background samplers: memory every 30 s, logcat to a file
$memFile = Join-Path $out "memory-samples.csv"
"time,pss_kb,java_heap_kb,native_heap_kb,sys_memfree_kb" | Out-File $memFile -Encoding ascii
AdbRun logcat -c | Out-Null
$logcat = Start-Process -FilePath "adb" -ArgumentList "logcat","-v","time" -RedirectStandardOutput (Join-Path $out "logcat.txt") -NoNewWindow -PassThru
function SampleMem {
  $m = (& adb shell dumpsys meminfo $Pkg 2>$null) -join "`n"
  $pss = [regex]::Match($m, "TOTAL PSS:\s+(\d+)").Groups[1].Value
  if (-not $pss) { $pss = [regex]::Match($m, "(?m)^\s*TOTAL\s+(\d+)").Groups[1].Value }
  $jh = [regex]::Match($m, "Java Heap:\s+(\d+)").Groups[1].Value
  $nh = [regex]::Match($m, "Native Heap:\s+(\d+)").Groups[1].Value
  $free = [regex]::Match(((& adb shell "cat /proc/meminfo" 2>$null) -join "`n"), "MemFree:\s+(\d+)").Groups[1].Value
  (Get-Date -Format "HH:mm:ss") + ",$pss,$jh,$nh,$free" | Add-Content $memFile
}
$pidChanges = 0; $lastPid = ""; $autoRestarts = 0
# Counts the times the system ended the app (pid gone or changed) while a phase was running.
function PidCheck {
  $p = ((& adb shell pidof $Pkg 2>$null) -join "").Trim()
  if (-not $p -and $script:lastPid) { $script:pidChanges++; Log "app process is gone (ended by the system?)"; $script:lastPid = "" }
  elseif ($p -and $script:lastPid -and $p -ne $script:lastPid) { $script:pidChanges++; Log "process restarted (pid $($script:lastPid) -> $p)" }
  if ($p) { $script:lastPid = $p }
}

# Responsiveness: press only Down, Right and Up on Home (never OK, Back or Left: on the Fire TV stick a Left opened the menu
# on the left) for $KeySeconds s and read the frame times of exactly that time from gfxinfo. Results go to $keyResults.
$keyResults = New-Object System.Collections.ArrayList
# T-319: back to Home tab 0 with the focus on the content (test-build intent extra, handled in the running app by onNewIntent). The 16 Dec
# bench screenshot showed Settings after the key test. Sent before each key test and every 15 s during it.
function GoHome {
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_home", "true") | Out-Null
}
# T-319: the app logs the tab it shows (0 = Home) when asked at the end of a key test; read from logcat right away, $null when no line came
function KeyTab([string]$name) {
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--es", "autotest_tab", $name) | Out-Null
  Start-Sleep -Milliseconds 1500
  $o = AdbT 30 @("logcat", "-d", "-v", "time", "-s", "IPVIO-AUTO:I")
  $m = [regex]::Matches($o, "KEYTEST-END " + [regex]::Escape($name) + " tab=(-?\d+)")
  if ($m.Count -gt 0) { return [int]$m[$m.Count - 1].Groups[1].Value }
  $null
}
function KeyBurst($name) {
  if ($KeySeconds -le 0) { return }
  $pattern = @(20, 22, 22, 22, 22, 22, 20, 22, 22, 22, 22, 22, 19, 19)   # 20 down, 22 right, 19 up
  Wake
  GoHome
  Start-Sleep -Milliseconds 2000
  AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
  Log "key test '$name': arrow keys for $KeySeconds s (Home first, again every 15 s)"
  $t0 = Get-Date; $n = 0; $lastHome = Get-Date; $jumps = 1
  $seen = @{}; $fr = New-Object System.Collections.ArrayList; $lastDump = Get-Date; $topDone = @{}
  while (((Get-Date) - $t0).TotalSeconds -lt $KeySeconds) {
    AdbT 10 @("shell", "input", "keyevent", "$($pattern[$n % $pattern.Count])") | Out-Null
    $n++
    Start-Sleep -Milliseconds 400
    $el = ((Get-Date) - $t0).TotalSeconds
    if (((Get-Date) - $lastHome).TotalSeconds -ge 15) { $lastHome = Get-Date; $jumps++; GoHome }
    if ($name -like "early-*") { foreach ($ts in 5, 15, 30) { if ($el -ge $ts -and -not $topDone.ContainsKey($ts)) { $topDone[$ts] = 1; TopAt $name $ts } } }
    # the frame table holds only the last 120 frames: read it every 8 s and collect
    if (((Get-Date) - $lastDump).TotalSeconds -ge 8) { $lastDump = Get-Date; ParseFrames (AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "framestats")) $seen $fr }
  }
  ParseFrames (AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "framestats")) $seen $fr
  $g = AdbT 30 @("shell", "dumpsys", "gfxinfo", $Pkg)
  $g | Out-File (Join-Path $out "gfxinfo-keys-$name.txt") -Encoding utf8
  function Num($re) { $m = [regex]::Match($g, $re); if ($m.Success) { $m.Groups[1].Value } else { "?" } }
  # T-319: screenshot of the screen after the key test, then the tab the app reports
  AdbT 30 @("shell", "screencap", "-p", "/sdcard/ipvio-key.png") | Out-Null
  AdbT 60 @("pull", "/sdcard/ipvio-key.png", (Join-Path $out "key-$name.png")) | Out-Null
  AdbT 10 @("shell", "rm", "/sdcard/ipvio-key.png") | Out-Null
  $tab = KeyTab $name
  $r = [pscustomobject]@{
    Name = $name; Keys = $n; Tab = $tab; Jumps = $jumps
    Frames = Num "Total frames rendered:\s+(\d+)"
    Janky = Num "Janky frames:\s+\d+\s+\(([\d.]+)%\)"
    P50 = Num "50th percentile:\s+(\d+)ms"; P90 = Num "90th percentile:\s+(\d+)ms"
    P95 = Num "95th percentile:\s+(\d+)ms"; P99 = Num "99th percentile:\s+(\d+)ms"
    Over200 = Over200 $g
    Seen = $fr.Count
    MainMed = Med @($fr | ForEach-Object { $_.Main }); MainP95 = Pct95 @($fr | ForEach-Object { $_.Main })
    RenderMed = Med @($fr | ForEach-Object { $_.Render }); RenderP95 = Pct95 @($fr | ForEach-Object { $_.Render })
    GpuMed = Med @($fr | Where-Object { $null -ne $_.Gpu } | ForEach-Object { $_.Gpu }); GpuP95 = Pct95 @($fr | Where-Object { $null -ne $_.Gpu } | ForEach-Object { $_.Gpu })
  }
  if ($g -match "Failure while dumping") { Log "  gfxinfo: the app did not answer the dump (main thread busy)" }
  Log ("  {0} keys, {1} frames, janky {2} %, frame time p50 {3} / p90 {4} / p95 {5} / p99 {6} ms" -f $r.Keys, $r.Frames, $r.Janky, $r.P50, $r.P90, $r.P95, $r.P99)
  Log ("  split over {0} frames (ms, median / p95): main thread {1} / {2}, render thread {3} / {4}, GPU {5} / {6}; frames of 200 ms or more: {7}" -f $r.Seen, $r.MainMed, $r.MainP95, $r.RenderMed, $r.RenderP95, $r.GpuMed, $r.GpuP95, $r.Over200)
  if ($null -eq $tab) { Log "  shown tab after the key test: not reported by the app (older APK? see key-$name.png)" }
  elseif ($tab -eq 0) { Log "  ended on Home (tab 0), $jumps Home jump(s); screenshot key-$name.png" }
  else { Log "  NOT ON HOME: the app shows tab $tab after the key test (screenshot key-$name.png); the frames are not Home frames" }
  [void]$keyResults.Add($r)
}

# A phase that hangs: save what shows why, before the app is ended (the app's log is only in memory)
function HangDump($phase) {
  $d = Join-Path $out "hang-phase$phase"
  New-Item -ItemType Directory -Force $d | Out-Null
  Log "phase $phase hangs: saving screen, threads, CPU, memory and the app's live log to $d"
  SaveFilesLs
  AppCat "autotest-live.txt" | Out-File (Join-Path $d "autotest-live.txt") -Encoding utf8
  AppCat "autotest-progress.txt" | Out-File (Join-Path $d "progress.txt") -Encoding utf8
  AdbRun shell screencap -p /sdcard/ipvio-hang.png | Out-Null
  AdbRun pull /sdcard/ipvio-hang.png (Join-Path $d "screen.png") | Out-Null
  & adb shell top -b -n 1 2>$null | Out-File (Join-Path $d "top.txt") -Encoding utf8
  & adb shell dumpsys meminfo $Pkg 2>$null | Out-File (Join-Path $d "meminfo.txt") -Encoding utf8
  & adb shell dumpsys gfxinfo $Pkg 2>$null | Out-File (Join-Path $d "gfxinfo.txt") -Encoding utf8
  $p = ((& adb shell pidof $Pkg 2>$null) -join "").Trim()
  if ($p) {
    # thread dump: the test app is debuggable, so run-as may send SIGQUIT to its own process; the dump goes to /data/anr
    & adb shell "run-as $Pkg kill -3 $p" 2>$null | Out-Null
    Start-Sleep 5
    & adb root 2>$null | Out-Null
    Start-Sleep 3
    AdbRun pull /data/anr (Join-Path $d "anr") | Out-File (Join-Path $d "anr-pull.txt") -Encoding utf8
    & adb logcat -d -v time 2>$null | Select-String "$p|art|IPVIO" | Select-Object -Last 400 | Out-File (Join-Path $d "logcat-tail.txt") -Encoding utf8
  }
}

function WaitPhase($phase, $limitMin) {
  $t0 = Get-Date; $last = ""
  while ($true) {
    $st = AppCat "autotest-$phase.done"
    $prog = (((AppCat "autotest-progress.txt") -split "`n") | Where-Object { $_ -match "^\d\d:" } | Select-Object -Last 1)
    if ($prog -and $prog -ne $last) { Log "  $prog"; $last = $prog }
    if ($st -match "^(PASS|FAIL)") { return $st.Trim() }
    if (((Get-Date) - $t0).TotalMinutes -gt $limitMin) { Log "timeout after $limitMin min"; HangDump $phase; return "TIMEOUT" }
    SampleMem; PidCheck
    # the app was ended by the system (it ran before): start the same phase again, at most 3 times per run
    if (-not $script:lastPid -and $script:pidChanges -gt $script:autoRestarts -and $script:autoRestarts -lt 3) {
      $script:autoRestarts++; Log "app not running: starting phase $phase again ($($script:autoRestarts) of 3)"
      AdbRun shell am start -n "$Pkg/$Act" --es autotest $phase | Out-Null
    }
    Start-Sleep 30
  }
}

$pA = if ($Quick) { "a" } else { "1" }
$pB = if ($Quick) { "b" } else { "2" }
if ($StartOnly) { }
elseif ($Quick) { Log "quick test, phase a (add playlist, TV guide) - up to $Phase1Minutes min" }
else { Log "phase 1 (add playlist, reload, cancelled reload) - up to $Phase1Minutes min" }
if ($StartOnly) { $r1 = "skipped" } else {
AdbRun shell am start -n "$Pkg/$Act" --es autotest $pA | Out-Null
Start-Sleep 5
$r1 = WaitPhase $pA $Phase1Minutes
}
Log "phase ${pA}: $r1"

$coldList = New-Object System.Collections.ArrayList
$r2 = "PASS"
$uncompiledMs = ""
if ($Bench) {
  # T-318a: state right after the install (no precompiled code), measured once and reported apart; then the state of an installed
  # app after the first idle maintenance (speed-profile compile) for every later start
  Log "bench: first start without compiled code (no keys), thread CPU at 5, 15 and 30 s"
  AdbT 30 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 3
  Wake
  $us = AdbT 90 @("shell", "am", "start", "-W", "-n", "$Pkg/$Act")
  $uncompiledMs = [regex]::Match($us, "TotalTime:\s*(\d+)").Groups[1].Value
  if (-not $uncompiledMs) { $uncompiledMs = "?" }
  Log "  cold start, not compiled: $uncompiledMs ms (am start -W)"
  $tq = Get-Date
  foreach ($ts in 5, 15, 30) { $w = $ts - ((Get-Date) - $tq).TotalSeconds; if ($w -gt 0) { Start-Sleep -Milliseconds ([int]($w * 1000)) }; TopAt "uncompiled" $ts }
  Log "bench: compiling the app (cmd package compile -m speed-profile -f)"
  $cr = AdbT 300 @("shell", "cmd", "package", "compile", "-m", "speed-profile", "-f", $Pkg)
  Log ("  compile: " + (($cr -split "`n" | Select-Object -First 2) -join " ").Trim())
}
for ($ri = 1; $ri -le [Math]::Max(1, $Restarts); $ri++) {
  Log "restart $ri of $Restarts, phase $pB"
  AdbT 30 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 3
  $lastPid = ""
  Wake
  # -W waits until the first frame and prints the cold start time (TotalTime); limited to 90 s
  $due = if ($RefreshDue) { @("--ez", "refresh_due", "true") } else { @() }   # T-318d
  $st = AdbT 90 (@("shell", "am", "start", "-W", "-n", "$Pkg/$Act", "--es", "autotest", $pB) + $due)
  $cm = [regex]::Match($st, "TotalTime:\s*(\d+)").Groups[1].Value
  if (-not $cm) { $cm = "?"; AdbRun shell am start -n "$Pkg/$Act" --es autotest $pB | Out-Null }
  [void]$coldList.Add($cm)
  Log "cold start to the first frame: $cm ms (am start -W)"
  Start-Sleep 2
  KeyBurst "early-$ri"   # right after the start: Home still loads the list, the guide and the counts
  $rb = WaitPhase $pB 20
  Log "phase ${pB} (restart $ri): $rb"
  SaveFilesLs   # T-319: once per run, after the app has had the chance to write its files
  (AppCat "autotest-$pB.txt") | Out-File (Join-Path $out "autotest-$pB-restart$ri.txt") -Encoding utf8
  if ($rb -ne "PASS") { $r2 = $rb }
  if ($rb -match "TIMEOUT") { break }
}
$coldMs = $coldList -join " / "

# 4a. what the app does after the restart phase: screen, CPU per thread (a playing video shows codec threads), the stored guide
$sd = Join-Path $out "after-phase-$pB"
New-Item -ItemType Directory -Force $sd | Out-Null
AdbT 30 @("shell", "screencap", "-p", "/sdcard/ipvio-after.png") | Out-Null
AdbT 60 @("pull", "/sdcard/ipvio-after.png", (Join-Path $sd "screen.png")) | Out-Null
$ap = ((& adb shell pidof $Pkg 2>$null) -join "").Trim()
if ($ap) { (AdbT 30 @("shell", "top", "-H", "-b", "-n", "1", "-p", $ap)) -split "`n" | Select-Object -First 45 | Out-File (Join-Path $sd "threads.txt") -Encoding utf8 }
(AdbT 30 @("shell", "top", "-b", "-n", "1")) -split "`n" | Select-Object -First 25 | Out-File (Join-Path $sd "top.txt") -Encoding utf8
& adb exec-out "run-as $Pkg ls -l cache" 2>$null | Out-File (Join-Path $sd "cache-files.txt") -Encoding utf8

KeyBurst "settled"   # everything loaded (after the last restart)

# 4b. idle check (T-310): the app stays on Home with nothing pressed; count the frames it draws
$idleFrames = -1
if ($r2 -notmatch "TIMEOUT") {
  Log "idle check: $IdleSeconds s on Home without input"
  Wake
  AdbT 20 @("shell", "dumpsys", "gfxinfo", $Pkg, "reset") | Out-Null
  Start-Sleep $IdleSeconds
  $g = AdbT 30 @("shell", "dumpsys", "gfxinfo", $Pkg)
  $g | Out-File (Join-Path $out "gfxinfo-idle.txt") -Encoding utf8
  $fr = [regex]::Match($g, "Total frames rendered:\s+(\d+)").Groups[1].Value
  if ($fr) { $idleFrames = [int]$fr }
  elseif ($g -match "Failure while dumping") { Log "gfxinfo: the app did not answer the dump (main thread busy?); see the 'Frames:' lines in autotest-$pB.txt" }
  Log "idle frames in $IdleSeconds s: $idleFrames"
}

# 5. collect
Start-Sleep 3   # T-319: the logcat capture lags a little behind the last lines of the app
SaveFilesLs
$t1 = AppCat "autotest-$pA.txt"; $t2 = AppCat "autotest-$pB.txt"
$t1 | Out-File (Join-Path $out "autotest-$pA.txt") -Encoding utf8
$t2 | Out-File (Join-Path $out "autotest-$pB.txt") -Encoding utf8
AppCat "autotest-progress.txt" | Out-File (Join-Path $out "progress.txt") -Encoding utf8
AppCat "autotest-live.txt" | Out-File (Join-Path $out "autotest-live-last.txt") -Encoding utf8
& adb shell dumpsys activity exit-info $Pkg 2>$null | Out-File (Join-Path $out "exit-info.txt") -Encoding utf8
& adb shell dumpsys meminfo $Pkg 2>$null | Out-File (Join-Path $out "meminfo-end.txt") -Encoding utf8
Stop-Process -Id $logcat.Id -ErrorAction SilentlyContinue
$lc = Get-Content (Join-Path $out "logcat.txt") -ErrorAction SilentlyContinue
$lc | Select-String "AndroidRuntime|FATAL|OutOfMemory|lowmemorykiller|Killing .*$Pkg|am_kill|ANR in" | Out-File (Join-Path $out "logcat-problems.txt") -Encoding utf8

# 6. verdict on the weak-device rules (Diagnostics text of both phases)
$all = $t1 + "`n" + $t2
$results = New-Object System.Collections.ArrayList
function Check($name, $ok, $detail) { [void]$results.Add([pscustomobject]@{ Name = $name; Ok = $ok; Detail = $detail }) }
if (-not $StartOnly) { Check "in-app autotest phase $pA" ($r1 -eq "PASS") $r1 }
Check "in-app autotest phase $pB" ($r2 -eq "PASS") $r2
$api = ([regex]::Matches($all, "loaded through the provider's API|download\(api\)")).Count
$isXt = $all -match "Xtream"
if ($isXt) { Check "T-300 Xtream login loaded through the API" ($api -ge 1) "$api line(s)" } else { Check "T-300 (not an Xtream login: not applicable)" $true "skipped" }
$parsed = ([regex]::Matches($t1, "list read and parsed")).Count
Check "T-301 at most one 'list read and parsed' per load (first load)" ($parsed -le 1) "$parsed line(s) in phase 1 (reloads in phase 1 add lines: judge by hand if > 1)"
Check "T-301 no 'memory tight with every language' repeat" (-not ($all -match "memory tight with every language")) ""
Check "no 'load failed'" (-not ($all -match "load failed")) ""
if (-not $Quick) { Check "T-303 an unchanged reload is skipped" ($all -match "list unchanged since the last load") "(needs a reload of an unchanged list; phase 1 reloads)" }
Check "T-299/T-307a 'Device memory' line" ($all -match "Device memory") ""
Check "T-307a 'Memory after Home' line" ($all -match "Memory after Home") "(appears a few seconds after Home; may be missing in a headless autotest)"
$heapLine = [regex]::Match($all, "Heap: (\d+) MB max").Groups[1].Value
Check "app took the weak-device path" ($all -match "weak device") "(by RAM, heap or the low-RAM flag)"
Check "weak profile in effect (app heap at most $HeapMb MB + 10 %)" ($heapLine -and [int]$heapLine -le [int]($HeapMb * 1.1)) "app heap $heapLine MB"
# "Profile parse: stack samples off (automatic test), counters only" is the T-312 note itself, not profiler output
$profLines = (($t1 -split "`n") | Where-Object { $_ -match "Profile (parse|database)" -and $_ -notmatch "stack samples off" }).Count
Check "T-312 no profiler output in the autotest log" ($profLines -eq 0) "$profLines line(s)"
$frameLines = ([regex]::Matches($t1, "(?m)Frames: n=")).Count
Check "T-311 'Frames:' lines do not fill the log (phase 1)" ($frameLines -lt 60) "$frameLines line(s)"
if ($idleFrames -ge 0) { Check "T-310 no endless redraw on Home ($IdleSeconds s idle)" ($idleFrames -le $IdleSeconds) "$idleFrames frames (at most 1 per second allowed)" }
else {
  # gfxinfo failed: the app's own 'Frames:' lines (one per minute with janky frames, T-311) show the redraw rate instead
  $fl = [regex]::Matches($t2, "Frames: n=(\d+)")
  if ($fl.Count -ge 3) { $n = [int]$fl[$fl.Count - 1].Groups[1].Value; Check "T-310 no endless redraw after the restart (app 'Frames:' lines)" ($n -le 60) "last minute: $n janky frames, $($fl.Count) such minutes (gfxinfo not read)" }
  else { Check "T-310 idle check ran" $false "gfxinfo not read and fewer than 3 'Frames:' lines" }
}
$oom = if (Test-Path (Join-Path $out "logcat-problems.txt")) { (Get-Content (Join-Path $out "logcat-problems.txt") | Select-String "OutOfMemory|FATAL").Count } else { 0 }
Check "no crash or OutOfMemory in logcat" ($oom -eq 0) "$oom line(s), see logcat-problems.txt"
Check "process not ended by the system during the run" ($pidChanges -eq 0) "$pidChanges restart(s)"
foreach ($k in $keyResults) { if ($null -ne $k.Tab) { Check "key test '$($k.Name)' ended on Home (tab 0)" ($k.Tab -eq 0) "tab $($k.Tab) (key-$($k.Name).png)" } }
$srcs = ($script:lcSeen.Keys | Sort-Object) -join "; "
Add-Content $summary "result files read from: $(if ($srcs) { $srcs } else { 'nothing (no file path and no logcat lines worked)' }); folder listing: files-ls.txt"
if (-not $StartOnly -and -not $t1.Trim()) { Add-Content $summary "WARN  autotest-$pA.txt is empty (no file and no logcat copy)" }
if (-not $t2.Trim()) { Add-Content $summary "WARN  autotest-$pB.txt is empty (no file and no logcat copy): check logcat.txt for lines with AUTO1|" }
$samples = Import-Csv $memFile
$maxPss = ($samples | ForEach-Object { [int]("0" + $_.pss_kb) } | Measure-Object -Maximum).Maximum
Add-Content $summary "peak PSS of the app: $([int]($maxPss/1024)) MB (memory-samples.csv)"

Add-Content $summary ""
Add-Content $summary "Start and responsiveness (measured by the script):"
Add-Content $summary "  cold start to the first frame (am start -W): $coldMs ms"
if ($Bench) { Add-Content $summary "  cold start, app not compiled yet (first start after the install): $uncompiledMs ms; the line above is after 'cmd package compile -m speed-profile -f'" }
foreach ($k in $keyResults) {
  Add-Content $summary ("  arrow keys '{0}' ({1} keys in {2} s): {3} frames, janky {4} %, frame time p50 {5} / p90 {6} / p95 {7} / p99 {8} ms, frames of 200 ms or more: {9}" -f $k.Name, $k.Keys, $KeySeconds, $k.Frames, $k.Janky, $k.P50, $k.P90, $k.P95, $k.P99, $k.Over200)
  $homeNote = if ($null -eq $k.Tab) { "shown tab not reported by the app" } elseif ($k.Tab -eq 0) { "ended on Home (tab 0)" } else { "NOT ON HOME: the app showed tab $($k.Tab) after the key test, these frames are not Home frames" }
  Add-Content $summary ("      {0}; {1} jump(s) back to Home; screenshot key-{2}.png" -f $homeNote, $k.Jumps, $k.Name)
  Add-Content $summary ("      split (median / p95 ms, {0} frames sampled): main thread {1} / {2}, render thread {3} / {4}, GPU {5} / {6}" -f $k.Seen, $k.MainMed, $k.MainP95, $k.RenderMed, $k.RenderP95, $k.GpuMed, $k.GpuP95)
}
Add-Content $summary "  (the frame counts, percentiles and 'frames of 200 ms or more' come from the whole key test; the Home jumps can add a frame or two. The split skips frames flagged as window layout changes)"
Add-Content $summary "  (split: main thread = input to sync queued, render thread = sync to swap buffers, GPU = swap to GPU done, empty before Android 8; thread CPU at 5, 15, 30 s: threads-*.txt)"
Add-Content $summary "  (60 Hz: a frame over 16 ms is late; p95 over 50 ms feels laggy. 'early' = right after the start, 'settled' = all loaded)"
Add-Content $summary ""
Add-Content $summary "Key numbers (copied from the app's log):"
$keys = "Start: onCreate|home snapshot read|Start: database checked|Start: stored list|parsed in the background|load finished|list read and parsed|database written|Load stats parse memory|Load stats parse:|Speed S1: app start to first titles|Speed U1|stored list .* read in|database checked in|Memory after Home|Device memory|Previous end|did not finish|Xtream: list streamed|list has .* entries|guide"
($all -split "`n") | Where-Object { $_ -match $keys -and $_ -notmatch "^\s*(ok|FAIL)\s" } | Select-Object -First 40 | ForEach-Object { Add-Content $summary ("  " + $_.Trim()) }
($all -split "`n") | Where-Object { $_ -match "^\s*(ok|FAIL)\s" } | ForEach-Object { Add-Content $summary ("  in-app: " + $_.Trim()) }
Add-Content $summary ""
foreach ($c in $results) { Add-Content $summary (("{0,-4} {1}  {2}" -f $(if ($c.Ok) { "PASS" } else { "FAIL" }), $c.Name, $c.Detail)) }
Add-Content $summary ""
if ($Bench -and -not ($all -match "stored list .* read in|Speed U1")) { Add-Content $summary "WARN  bench: no 'stored list ... read in' / 'Speed U1' line: the test app probably holds no playlist (see the note at the install step)" }
Add-Content $summary "Hand-judged: 'Memory after Home' numbers, 'Previous end' lines, T-305 loop after a low-memory end, picture sharpness (T-307c/d), live preview (T-307g)."
Add-Content $summary "Files: autotest-$pA.txt, autotest-$pB.txt (Diagnostics log of each phase), memory-samples.csv, logcat.txt, logcat-problems.txt, exit-info.txt, device.txt, run.log"
Get-Content $summary | ForEach-Object { Write-Host $_ }
Write-Host ""
# 7. one zip to send (without the APK)
$zip = "$out.zip"
$parts = Get-ChildItem $out | Where-Object { $_.Name -ne "apk" } | ForEach-Object { $_.FullName }
Compress-Archive -Path $parts -DestinationPath $zip -Force -ErrorAction SilentlyContinue
if ($cfgChanged) { Write-Host "AVD profile changed for the test; the old config is $cfg.before-weak1" }
$fails = ($results | Where-Object { -not $_.Ok }).Count
Write-Host ""
Write-Host ("RESULT: " + $(if ($fails -eq 0) { "PASS" } else { "FAIL ($fails check(s))" }))
Write-Host "Report: $zip  -> send this one file (it holds SUMMARY.txt, autotest-$pA.txt, autotest-$pB.txt, run.log and the logs)."
if ($fails -gt 0) { exit 1 } else { exit 0 }
