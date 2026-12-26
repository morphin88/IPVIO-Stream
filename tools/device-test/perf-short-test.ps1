<#
 Short comparison on the Fire TV stick for the performance audit (T-524, T-525 and T-513 to T-519): the new branch against dev.
 One step per call, so a person or Claude Code on the PC can go through them one after the other:

   -Step Check    tools, playlist address file, both CI runs, stick connected and awake. Changes nothing on the stick.
   -Step Home     adds the playlist with the debug APK of the new run, then measures Home with the new and the old drawing
                  (t320-gpu-sweep.ps1 -Preset Still, never pushes). About 15 minutes; do not use the remote.
   -Step Press    presses -Keys in the test app and saves a screenshot (look.png), to find the way to a page. Without -Keys only the
                  screenshot.
   -Step Page     one page: starts the frame counter, presses -Keys (without -Keys: waits -Seconds while a person uses the remote),
                  then saves the frame times and a screenshot. -Label new or dev, -Name detail, guide, search, zap, ...
                  The same -Keys for new and dev are required: the first call of a page stores them, the other build must match.
   -Step Dev      puts the dev build on the stick: playlist with its debug APK, then its bench APK. About 7 minutes.
   -Step Report   writes SUMMARY-short.txt: the last Home sweep and every page, new next to dev.

 Everything runs in the test app com.ipvio.stream.test; the normal app is not touched. Nothing is committed or pushed.
 Needs: adb, gh logged in, %USERPROFILE%\.ipvio-autotest-url (one line with the playlist address, never printed here).
 Results: folder perf-short-test in the repository folder (screenshots show the playlist: look at them before sharing).
 -Keys: key codes with a comma between, "x" = how often, "w" = wait in ms, e.g. "22,w3000,20x6,w500,19x6".
   19 up, 20 down, 21 left, 22 right, 23 OK, 4 back; -Text types letters and digits after -Keys (search).
 PowerShell 5.1 syntax, no modules. The page numbers depend on what the person does; the Home sweep is the real measurement.
#>
param(
  [Parameter(Mandatory = $true)][ValidateSet("Check", "Home", "Press", "Page", "Dev", "Report")][string]$Step,
  [string]$Run = "51416735524",      # CI run of claude/perf-audit-implementation
  [string]$DevRun = "51402354771",   # CI run of dev at 9efa7d29, the commit the branch starts from
  [ValidateSet("new", "dev")][string]$Label = "new",
  [ValidatePattern("^[a-z0-9-]*$")][string]$Name = "",
  [ValidateRange(3, 120)][int]$Seconds = 20,
  [ValidatePattern("^(((4|19|20|21|22|23)(x[1-9][0-9]?)?|w[0-9]{1,5})(,((4|19|20|21|22|23)(x[1-9][0-9]?)?|w[0-9]{1,5}))*)?$")][string]$Keys = "",
  [ValidatePattern("^[A-Za-z0-9]*$")][string]$Text = "",
  [ValidateRange(100, 3000)][int]$KeyGapMs = 400,
  [string]$StickIp = "",             # remembered for the next steps (on this PC only)
  [string]$Repo = "Emrodev/IPVIO-Stream"
)
$ErrorActionPreference = "Continue"
$Pkg = "com.ipvio.stream.test"
$Act = "com.ipvio.stream.MainActivity"
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoDir = (Resolve-Path (Join-Path $here "../..")).Path
Set-Location $repoDir
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { "$env:LOCALAPPDATA\Android\Sdk" }
$env:Path = "$sdk\platform-tools;$env:Path"
$urlFile = Join-Path $env:USERPROFILE ".ipvio-autotest-url"
$out = Join-Path $repoDir "perf-short-test"
New-Item -ItemType Directory -Force $out | Out-Null
Set-Content -Path (Join-Path $out ".gitignore") -Value "*"   # screenshots and the address of the stick never get into a commit
$ipFile = Join-Path $out "stick-ip.txt"
if ($StickIp) { Set-Content -Path $ipFile -Value $StickIp } elseif (Test-Path $ipFile) { $StickIp = ((Get-Content $ipFile -TotalCount 1) -join "").Trim() }

function Log($m) { $l = (Get-Date -Format "HH:mm:ss") + "  " + $m; Write-Host $l; Add-Content -Path (Join-Path $out "run.log") -Value $l }
function Die($m) { Log "ERROR: $m"; exit 2 }

function CheckStick {
  if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Die "adb not found (Android SDK platform-tools)" }
  if ($StickIp) { & adb connect "$($StickIp):5555" 2>&1 | Out-Null; Start-Sleep 2 }
  $lines = @(& adb devices 2>$null)
  if (@($lines | Where-Object { $_ -match "\tunauthorized" }).Count -gt 0) { Die "the stick does not trust this PC yet: accept the question about USB debugging on the TV, then start this step again" }
  $n = @($lines | Where-Object { $_ -match "\tdevice$" }).Count
  if ($n -eq 0) { Die "no stick connected: is it powered, is ADB debugging on, is the address right? Start with -StickIp <ip>" }
  if ($n -gt 1) { Die "more than one device connected: leave only the stick (close emulators, adb disconnect the others)" }
  & adb shell input keyevent 224 2>&1 | Out-Null   # wakes the stick; with HDMI-CEC the TV goes on too
  Start-Sleep 3
  $w = [regex]::Match(((& adb shell dumpsys power 2>$null) -join "`n"), "mWakefulness=(\w+)").Groups[1].Value
  if ($w -and $w -ne "Awake") { Die "the stick is not awake ($w): switch the TV on, show the stick, end the screensaver" }
}
function CheckRun([string]$id, [string]$what) {
  $c = ((& gh api "repos/$Repo/actions/runs/$id" --jq ".status" 2>$null) -join "").Trim()
  $names = @(& gh api "repos/$Repo/actions/runs/$id/artifacts" --jq ".artifacts[].name" 2>$null)
  foreach ($a in @("ipvio-stream-debug", "ipvio-stream-bench")) { if ($names -notcontains $a) { Die "$what build (run $id): $a is missing (state: $c)" } }
  Log "$what build ready (run $id)"
}
function InFront { ((& adb shell dumpsys window 2>$null) -join "`n") -match ("mCurrentFocus=.*" + [regex]::Escape($Pkg) + "/") }
function PressKeys {
  foreach ($k in @($Keys.Split(",") | Where-Object { $_ })) {
    if ($k.StartsWith("w")) { Start-Sleep -Milliseconds ([int]$k.Substring(1)); continue }
    $p = $k.Split("x")
    $times = if ($p.Count -gt 1) { [int]$p[1] } else { 1 }
    for ($i = 0; $i -lt $times; $i++) { & adb shell input keyevent $p[0] 2>&1 | Out-Null; Start-Sleep -Milliseconds $KeyGapMs }
  }
  if ($Text) { & adb shell input text $Text 2>&1 | Out-Null }
}
function Shot([string]$file) {
  & adb shell screencap -p /sdcard/ipvio-short.png 2>&1 | Out-Null
  & adb pull /sdcard/ipvio-short.png (Join-Path $out $file) 2>&1 | Out-Null
  & adb shell rm /sdcard/ipvio-short.png 2>&1 | Out-Null
}
function Installed { ((& adb shell pm path $Pkg 2>$null) -join "") -match "package:" }
function Num([string]$g, [string]$re) { $m = [regex]::Match($g, $re); if ($m.Success) { $m.Groups[1].Value } else { "?" } }

if (-not (Test-Path $urlFile)) { Die "%USERPROFILE%\.ipvio-autotest-url is missing (one line with the playlist address)" }
$buildFile = Join-Path $out "build-on-stick.txt"
function OnStick { if (Test-Path $buildFile) { ((Get-Content $buildFile -TotalCount 1) -join "").Trim() } else { "" } }

switch ($Step) {
  "Check" {
    if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Die "GitHub CLI gh not found" }
    & gh auth status 2>&1 | Out-Null
    if ($LASTEXITCODE -ne 0) { Die "gh is not logged in (gh auth login)" }
    CheckRun $Run "new"
    CheckRun $DevRun "dev"
    CheckStick
    Log ("stick: " + ((& adb shell getprop ro.product.model 2>$null) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release 2>$null) -join "").Trim())
    Log "free space on the stick: $((@(& adb shell df -h /data 2>$null) | Select-Object -Last 1) -join '')"
    Log "OK: ready for -Step Home"
  }
  "Home" {
    CheckStick
    Remove-Item $buildFile -ErrorAction SilentlyContinue
    Log "Home: new build, about 15 minutes. Do not use the remote."
    $a = @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", (Join-Path $here "t320-gpu-sweep.ps1"), "-Run", $Run, "-Preset", "Still", "-NoPush")
    if ($StickIp) { $a += @("-StickIp", $StickIp) }
    & powershell @a
    if ($LASTEXITCODE -ne 0) { Die "the Home sweep stopped (exit code $LASTEXITCODE); see the newest t320-gpu-sweep-* folder" }
    Set-Content $buildFile "new"
    # the last mask of the sweep drew the old way: start the app again without a mask, so the pages show the new way
    & adb shell am force-stop $Pkg 2>&1 | Out-Null
    Start-Sleep 2
    & adb shell am start -n "$Pkg/$Act" 2>&1 | Out-Null
    Log "OK: Home measured, the new build is on the stick and running"
  }
  "Dev" {
    CheckStick
    Remove-Item $buildFile -ErrorAction SilentlyContinue
    Log "dev: adding the playlist with its debug APK, about 5 minutes. Do not use the remote."
    & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $here "weak1-autotest.ps1") -Quick -NoEmulatorStart -KeepAvdConfig -Run $DevRun -Restarts 1
    if ($LASTEXITCODE -eq 2) { Die "the playlist step stopped; see the newest weak1-report-* folder" }
    $dl = Join-Path $out "dev-apk"
    Remove-Item $dl -Recurse -Force -ErrorAction SilentlyContinue
    & gh run download $DevRun -R $Repo -n "ipvio-stream-bench" -D $dl 2>&1 | Out-Null
    $f = Get-ChildItem $dl -Recurse -Filter *.apk -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $f) { Die "the bench APK of run $DevRun could not be downloaded" }
    $ins = (& adb install -r $f.FullName 2>&1) -join " "
    if ($ins -notmatch "Success") { Die "install failed: $ins" }
    & adb shell am start -n "$Pkg/$Act" 2>&1 | Out-Null
    Start-Sleep 12
    & adb shell am force-stop $Pkg 2>&1 | Out-Null
    & adb shell cmd package compile -m speed-profile -f $Pkg 2>&1 | Out-Null   # the same as the sweep does for the new build
    & adb shell am start -n "$Pkg/$Act" 2>&1 | Out-Null
    Set-Content $buildFile "dev"
    Log "OK: the dev build is on the stick and running"
  }
  "Press" {
    CheckStick
    if (-not (InFront)) { Die "the test app is not in front: adb shell am start -n $Pkg/$Act (nothing was pressed)" }
    PressKeys
    Start-Sleep 1
    Shot "look.png"
    Log "pressed: $Keys $Text; screenshot look.png"
  }
  "Page" {
    if (-not $Name) { Die "-Name is missing (detail, guide, search, zap, ...)" }
    CheckStick
    if (-not (Installed)) { Die "the test app is not installed: run -Step Home first" }
    $on = OnStick
    if ($on -ne $Label) { Die "the build on the stick is '$on', not '$Label' (Home installs new, Dev installs dev)" }
    if (-not (InFront)) { Die "the test app is not in front: open it first (nothing was pressed)" }
    if ($Keys -or $Text) {
      # both builds get the same keys: the other build's call of this page is the reference
      $used = "keys=$Keys text=$Text gap=$KeyGapMs"
      $otherLabel = if ($Label -eq "new") { "dev" } else { "new" }
      $otherFile = Join-Path $out "$otherLabel-$Name.keys"
      if (Test-Path $otherFile) {
        $before = ((Get-Content $otherFile -TotalCount 1) -join "").Trim()
        if ($before -ne $used) { Die "other keys than for '$otherLabel' ($before): the two builds need the same ones" }
      }
      Set-Content (Join-Path $out "$Label-$Name.keys") $used
    }
    & adb shell dumpsys gfxinfo $Pkg reset 2>&1 | Out-Null
    if ($Keys -or $Text) { Log "$Label / ${Name}: pressing $Keys $Text"; PressKeys; Start-Sleep 2 }
    else { Log "$Label / ${Name}: counting for $Seconds s, do the action NOW"; Start-Sleep $Seconds }
    $g = (& adb shell dumpsys gfxinfo $Pkg 2>$null) -join "`n"
    $g | Out-File (Join-Path $out "$Label-$Name.txt") -Encoding utf8
    if (-not (InFront)) { Die "the test app went to the background while the keys were pressed: this page does not count" }
    Shot "$Label-$Name.png"
    Log ("OK: frames {0}, p50 {1} ms, p95 {2} ms, p99 {3} ms; screenshot $Label-$Name.png" -f (Num $g "Total frames rendered:\s+(\d+)"), (Num $g "50th percentile:\s+(\d+)ms"), (Num $g "95th percentile:\s+(\d+)ms"), (Num $g "99th percentile:\s+(\d+)ms"))
  }
  "Report" {
    $r = New-Object System.Collections.ArrayList
    [void]$r.Add("Short test, new run $Run against dev run $DevRun, $(Get-Date -Format 'yyyy-MM-dd HH:mm')")
    [void]$r.Add("")
    $s = Get-ChildItem $repoDir -Directory -Filter "t320-gpu-sweep-*" | Sort-Object Name | Select-Object -Last 1
    $sf = if ($s) { Join-Path $s.FullName "SUMMARY-gpu.txt" } else { "" }
    if ($sf -and (Test-Path $sf)) {
      [void]$r.Add("HOME (0 = new drawing, 0-b32 = old drawing, 16384 = no picture at all):")
      foreach ($l in (Get-Content $sf)) { [void]$r.Add($l) }
    } else { [void]$r.Add("HOME: no sweep found") }
    [void]$r.Add("")
    [void]$r.Add("PAGES (frame times in ms; comparable only when both builds got the same keys):")
    $fmt = "{0,-14} {1,-5} {2,7} {3,6} {4,6} {5,6} {6,9}"
    [void]$r.Add(($fmt -f "page", "build", "frames", "p50", "p95", "p99", ">=200 ms"))
    foreach ($f in (Get-ChildItem $out -File | Where-Object { $_.Name -match "^(new|dev)-(.+)\.txt$" } | Sort-Object { $_.BaseName.Substring(4) }, { $_.BaseName })) {
      $g = Get-Content $f.FullName -Raw
      $h = [regex]::Match($g, "(?m)^HISTOGRAM:([^\r\n]*)").Groups[1].Value
      $long = 0
      foreach ($m in [regex]::Matches($h, "(\d+)ms=(\d+)")) { if ([int]$m.Groups[1].Value -ge 200) { $long += [int]$m.Groups[2].Value } }
      [void]$r.Add(($fmt -f $f.BaseName.Substring(4), $f.BaseName.Substring(0, 3), (Num $g "Total frames rendered:\s+(\d+)"), (Num $g "50th percentile:\s+(\d+)ms"), (Num $g "95th percentile:\s+(\d+)ms"), (Num $g "99th percentile:\s+(\d+)ms"), $long))
    }
    $file = Join-Path $out "SUMMARY-short.txt"
    $r | Out-File $file -Encoding utf8
    $r | ForEach-Object { Write-Host $_ }
    Log "summary: $file"
  }
}
exit 0
