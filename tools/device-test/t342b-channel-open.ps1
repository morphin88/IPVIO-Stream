<#
 T-342b (b1): "Where do the seconds of a channel open go?" on the Fire TV stick, with the bench APK (test app ID com.ipvio.stream.test).
 The app writes one line per channel open (logcat tag StartPerf, test builds only):
   channel-open from=<home|live> path=<new|handover|kept> total=<ms> built=+a resolved=+b load=+c media=+d frame=+e
 total = OK pressed to first picture. built = player built, resolved = address known (portal answer for Stalker), load = first answer
 (completed load or first parsed data), media = first video data, frame = first picture. A step the app did not see shows "-".
 This script does two parts: (1) Home: about -Opens opens with the Home preview playing: it walks the Home focus with keys (-HomeWalkKeys) until the app logs
 preview-frame (a preview shows a picture), then presses OK (path=handover when the switch is on); (2) direct: -Opens channels opened by the test extra
 autotest_open (no keys, no preview: path=new, then kept). It collects the lines and writes SUMMARY.txt with the median of every step per path.
 Needs: adb, the stick connected (adb connect <ip>:5555, or -StickIp), TV on and showing the stick, screensaver off, the bench APK
 of the CI run installed (artifact ipvio-stream-bench) with the playlist added. Does NOT install anything. Do not use the remote during a run.
 Home part: the app is stopped and started fresh before every open (-RestartSeconds), so the focus walk always starts from the same place.
 Defaults: 20 opens per part, 20 s wait for a line, 8 s after Back (a provider that frees the old connection late slowed later opens); use -Opens 30 for more.
 Home preview: it is OFF by default on weak devices (B-318). With it off Home has no big live picture; switch it on (Settings) for the
 Home part if you want to see opens from a previewing channel, and write down which you used (-Note "preview on").
 The Home walk is a search, not a fixed path: if no preview picture shows within -PreviewWaitSeconds the next key of -HomeWalkKeys is pressed. Opens without a preview
 are reported as skipped (look at phase-home.png). The direct opens need no keys and no preview.
 The script has not been run by the author (no PowerShell, no device); the first run may need small fixes.
 -Compare runs the whole set twice (switches off, then on: test extra ph_off 3 and 0, rules in PlayerHandoverSwitch) and shows both in SUMMARY.txt;
 -PhOff <n> runs once with one setting (1 = no handover, 2 = no kept player, 3 = both off). Each line has path=new|handover|kept.
 Result: t342b-channel-open-<date>-<HHmm>\SUMMARY.txt (send this file).
#>
param(
  [string]$StickIp = "",
  [int]$Opens = 20,                       # opens per part (Home with preview, direct)
  [int]$StartSeconds = 40,                # wait after the app start until the list is loaded
  [int]$WaitSeconds = 20,                 # at most this long waiting for the line of one open
  [int]$HomeRestSeconds = 6,              # rest on a Home card before OK, so the Home preview (if on) is playing and can be taken over
  [int]$BackSeconds = 8,                  # quiet time after Back
  [int]$RestartSeconds = 20,             # Home part: the app is stopped and started fresh before every open; wait this long until Home shows its rows
  [string]$HomeKeys = "23",               # key that opens the focused Home card once its preview plays (23 = OK)
  [string]$HomeWalkKeys = "20,20,22,22,20,22", # tried one by one while no Home preview plays: 20 down, 22 right
  [int]$PreviewWaitSeconds = 8,           # wait this long for a Home preview picture (log line preview-frame) before the next walk key
  [int]$WalkTries = 6,                    # walk keys per open before the open is skipped as "no preview"
  [string]$Note = "",
  [int]$PhOff = -1,                       # -1 = leave the app's switches alone (all on); 0 = all on, 1 = no handover, 2 = no kept player, 3 = both off (test extra ph_off)
  [switch]$Compare,                       # run everything twice: all switches off (3), then all on (0), and show both in SUMMARY.txt
  [switch]$NoHome,
  [switch]$NoDirect,                      # skip the direct opens (autotest_open)
  [int]$MaxMinutes = 45                   # time budget for the whole run (split evenly over the modes; per mode 65 % Home, 35 % direct); 0 = no limit, -Opens only
)
$RunStart = Get-Date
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
function Keys([string]$list) { foreach ($k in ($list -split ",")) { $k = $k.Trim(); if ($k) { AdbT 10 @("shell", "input", "keyevent", $k) | Out-Null; Start-Sleep -Milliseconds 700 } } }
function Field([string]$line, [string]$key) { $m = [regex]::Match($line, "(?:^| )$key=\+?(\d+)"); if ($m.Success) { $m.Groups[1].Value } else { "" } }
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { Die "adb not found (Android SDK platform-tools)" }
if ($StickIp) { & adb connect "$($StickIp):5555" 2>&1 | Out-Null; Start-Sleep 3 }
if (((& adb get-state 2>$null) -join "").Trim() -ne "device") { Die "no device connected (adb connect <stick-ip>:5555, or use -StickIp <ip>)" }
if (((& adb shell pm list packages $Pkg) -join " ") -notmatch $Pkg) { Die "$Pkg is not installed (install the bench APK first)" }
$ver = ((& adb shell dumpsys package $Pkg) -join "`n"); $vn = [regex]::Match($ver, "versionName=(\S+)").Groups[1].Value
$out = Join-Path (Get-Location) ("t342b-channel-open-" + (Get-Date -Format "yyyyMMdd-HHmm"))
New-Item -ItemType Directory -Force $out | Out-Null
$summary = Join-Path $out "SUMMARY.txt"
function S($t) { Add-Content $summary $t; Write-Host $t }
# Fire OS sets persist.log.tag=I, which drops Log.d; the StartPerf lines are debug lines (until the next reboot)
AdbT 10 @("shell", "setprop", "log.tag.StartPerf", "D") | Out-Null
S ("T-342b channel open timing, " + (Get-Date -Format "yyyy-MM-dd HH:mm") + ", $Pkg $vn")
S ("device: " + ((& adb shell getprop ro.product.model) -join "").Trim() + ", Android " + ((& adb shell getprop ro.build.version.release) -join "").Trim())
S ("opens per source: $Opens, wait for a line: $WaitSeconds s" + $(if ($Note) { ", note: $Note" } else { "" }))

function Screenshot([string]$name) {
  $tmp = [System.IO.Path]::GetTempFileName()
  $p = Start-Process -FilePath "cmd.exe" -ArgumentList "/c adb exec-out screencap -p > `"$tmp`"" -NoNewWindow -PassThru
  if (-not $p.WaitForExit(20000)) { try { $p.Kill() } catch { } }
  Move-Item -Force $tmp (Join-Path $out $name) -ErrorAction SilentlyContinue
}
# one open: clear the log, press the open keys, wait for the line, go Back. Returns the line or "".
function OneOpen([string]$openKeys) {
  AdbT 10 @("logcat", "-c") | Out-Null
  Keys $openKeys
  $t0 = Get-Date; $line = ""
  while (((Get-Date) - $t0).TotalSeconds -lt $WaitSeconds) {
    Start-Sleep -Milliseconds 700
    $l = @((AdbT 15 @("logcat", "-d", "-s", "StartPerf:D")) -split "`r?`n" | Where-Object { $_ -match "channel-open from=" })
    if ($l.Count -gt 0) { $line = ($l[0] -replace '^.*StartPerf\s*:\s*', '').Trim(); break }
  }
  AdbT 10 @("shell", "input", "keyevent", "4") | Out-Null   # Back
  Start-Sleep $BackSeconds
  $line
}
# one direct open: the test extra opens the n-th live channel; the source in the line is the tab shown (home first, live after the first Back)
function OneDirect([int]$n) {
  AdbT 10 @("logcat", "-c") | Out-Null
  AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ei", "autotest_open", "$n") | Out-Null
  $t0 = Get-Date; $line = ""
  while (((Get-Date) - $t0).TotalSeconds -lt $WaitSeconds) {
    Start-Sleep -Milliseconds 700
    $l = @((AdbT 15 @("logcat", "-d", "-s", "StartPerf:D")) -split "`r?`n" | Where-Object { $_ -match "channel-open from=" })
    if ($l.Count -gt 0) { $line = ($l[0] -replace '^.*StartPerf\s*:\s*', '').Trim(); break }
  }
  AdbT 10 @("shell", "input", "keyevent", "4") | Out-Null   # Back
  Start-Sleep $BackSeconds
  $line
}
function Report([string]$name, $lines, [int]$tried) {
  S ""
  S ("{0}: {1} of {2} opens wrote a line" -f $name, $lines.Count, $tried)
  $lines | ForEach-Object { S ("  " + $_) }
  if ($lines.Count -gt 0) {
    $fin = @($lines | Where-Object { $_ -notmatch "total=-" })
    S ("  MEDIAN of {0} finished opens (ms): total {1}  built {2}  resolved {3}  load {4}  media {5}  frame {6}" -f $fin.Count,
      (Med ($fin | % { Field $_ "total" })), (Med ($fin | % { Field $_ "built" })), (Med ($fin | % { Field $_ "resolved" })),
      (Med ($fin | % { Field $_ "load" })), (Med ($fin | % { Field $_ "media" })), (Med ($fin | % { Field $_ "frame" })))
    foreach ($pa in "new", "handover", "kept") {
      $sub = @($fin | Where-Object { $_ -match " path=$pa " })
      if ($sub.Count -gt 0) {
        S ("  path {0,-8} {1} opens: median total {2} ms, built {3}, resolved {4}, load {5}, media {6}, frame {7}" -f $pa, $sub.Count,
          (Med ($sub | % { Field $_ "total" })), (Med ($sub | % { Field $_ "built" })), (Med ($sub | % { Field $_ "resolved" })),
          (Med ($sub | % { Field $_ "load" })), (Med ($sub | % { Field $_ "media" })), (Med ($sub | % { Field $_ "frame" })))
      }
    }
    S "  (each step is the time since the step before it: built = player build, resolved = address, load = first answer, media = first media, frame = decode and first picture)"
  }
}

# -Compare: "path" tells which way each open went; with the switches off every open is path new.
function RunMode([string]$label, [int]$off) {
  S ""
  S ("=== " + $label + " (ph_off " + $off + ")")
  # time budget of this mode: an open is only started when it can still finish in time (Home up to about 95 s, direct about 30 s)
  $modeStart = Get-Date
  $modeMin = if ($MaxMinutes -le 0) { 100000 } elseif ($Compare) { $MaxMinutes / 2.0 } else { [double]$MaxMinutes }
  $homeShare = if ($NoDirect) { 1.0 } elseif ($NoHome) { 0.0 } else { 0.65 }
  $homeEnd = $modeStart.AddMinutes($modeMin * $homeShare)
  $modeEnd = $modeStart.AddMinutes($modeMin)
  AdbT 10 @("shell", "input", "keyevent", "224") | Out-Null   # wake
  AdbT 15 @("shell", "am", "force-stop", $Pkg) | Out-Null
  Start-Sleep 4
  $tag = if ($off -ge 0) { "off$off-" } else { "" }
  $ex = @(); if ($off -ge 0) { $ex = @("--ei", "ph_off", "$off") }
  AdbT 60 (@("shell", "am", "start", "-W", "-n", "$Pkg/$Act") + $ex) | Out-Null
  Write-Host "waiting $StartSeconds s for the list ..."
  Start-Sleep $StartSeconds
  function GoHome { AdbT 15 @("shell", "am", "start", "-n", "$Pkg/$Act", "--activity-single-top", "--ez", "autotest_home", "true") | Out-Null; Start-Sleep 4 }

  if (-not $NoHome) {
    Write-Host "--- Home: $Opens opens with the preview playing (handover when the switch is on)"
    $hl = @(); $n = 0; $noPrev = 0; $wi = 0
    $walk = @($HomeWalkKeys -split "," | Where-Object { $_.Trim() })
    for ($i = 1; $i -le $Opens; $i++) {
      if ((Get-Date).AddSeconds(95) -gt $homeEnd) { Write-Host "  time budget of the Home part reached after $n opens"; break }
      $n++; $seen = $false; $wi = 0
      # fresh start per open: the focus starts at the same place every time (after Back the walk found no live card with a preview)
      AdbT 15 @("shell", "am", "force-stop", $Pkg) | Out-Null
      Start-Sleep 3
      AdbT 60 (@("shell", "am", "start", "-W", "-n", "$Pkg/$Act") + $ex) | Out-Null
      Start-Sleep $RestartSeconds
      GoHome
      if ($i -eq 1) { Screenshot ($tag + "phase-home.png") }
      for ($t = 0; $t -le $WalkTries -and -not $seen; $t++) {
        AdbT 10 @("logcat", "-c") | Out-Null
        $w0 = Get-Date
        while (((Get-Date) - $w0).TotalSeconds -lt $PreviewWaitSeconds) {
          Start-Sleep -Milliseconds 700
          if ((AdbT 15 @("logcat", "-d", "-s", "StartPerf:D")) -match "preview-frame") { $seen = $true; break }
        }
        if (-not $seen -and $t -lt $WalkTries -and $walk.Count -gt 0) { Keys $walk[$wi % $walk.Count]; $wi++ }
      }
      if (-not $seen) { $noPrev++; Write-Host "  open ${i}: no Home preview picture, skipped"; Screenshot ($tag + "skip-" + $i + ".png"); continue }
      Start-Sleep 1
      $l = OneOpen $HomeKeys
      if ($l) { $hl += $l } else { Write-Host "  open ${i}: preview played but no open line" }
    }
    Set-Content (Join-Path $out ($tag + "home-lines.txt")) $hl
    Report "Home (preview playing)" $hl $n
    if ($noPrev -gt 0) { S ("  {0} of {1} opens skipped: no Home preview picture (preview off in Settings, or the focus never reached a live card; see {2}phase-home.png)" -f $noPrev, $n, $tag) }
  }
  if (-not $NoDirect) {
    Write-Host "--- Direct opens: $Opens channels by the test extra autotest_open (no preview, no keys)"
    GoHome
    $dl = @(); $n = 0
    for ($i = 1; $i -le $Opens; $i++) {
      if ((Get-Date).AddSeconds(30) -gt $modeEnd) { Write-Host "  time budget of the direct part reached after $n opens"; break }
      $n++
      # channel numbers 20, 21, ... of the live list: not the one a Home preview may have shown
      $l = OneDirect (19 + $i)
      if ($l) { $dl += $l } else { Write-Host "  open ${i}: no line" }
    }
    Set-Content (Join-Path $out ($tag + "direct-lines.txt")) $dl
    Report "Direct (autotest_open)" $dl $n
  }
  S ""
  S ("mode took {0:N1} min (budget {1})" -f ((Get-Date) - $modeStart).TotalMinutes, $(if ($MaxMinutes -le 0) { "none" } else { "{0:N1} min" -f $modeMin }))
  S "path: new = a new player was built, handover = the Home preview became the player, kept = the player kept after Back. from= is the tab shown at the OK (home first, live after the first Back of the direct opens). Numbers are not interpreted here; the provider part is the gap between 'resolved' and 'load'/'media'."

}
if ($Compare) { RunMode "switches OFF (old path: new player every time)" 3; RunMode "switches ON (handover and kept player)" 0 }
else { RunMode $(if ($PhOff -ge 0) { "ph_off $PhOff" } else { "app default (switches on)" }) $PhOff }
S ""
S ("whole run: {0:N1} min (-MaxMinutes {1})" -f ((Get-Date) - $RunStart).TotalMinutes, $MaxMinutes)
