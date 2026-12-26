# IPVIO Stream: full device test on your TV stick. This one file is all you need.
#   powershell -ExecutionPolicy Bypass -File .\full-device-test.ps1
# It asks for the stick's IP and (optional) your playlist address at the start, then fetches everything it needs into the
# folder ipvio-device-test\ next to this file: the test tool, adb, Python, ffmpeg and the test app from GitHub's CI.
#
# Your installed app (com.ipvio.stream) is only opened, looked at, moved in and played. Everything that changes data
# happens in the test app (com.ipvio.stream.test).
#
#   -StickIp 192.168.1.20   -Resume   -SafeOnly (only the safe set and speed, about 1 hour)
#   -Night   safe set, speed, then a long run of the test app with your playlist until -Hours are over (default 6)
#   -Speed   only the speed test (navigation, live TV, movie start, playlist import), needs your playlist
#   -Speed -Night   speed test first, then the long run until -Hours are over
#   -All   everything in one go: safe set on both apps, speed, scenarios (test provider), long run; -Hours default 10
#   -Run <CI run id>        -Apk file.apk -BenchApk file.apk (local builds instead of GitHub)
# Keep this file ASCII: Windows PowerShell 5.1 reads it without a byte order mark.
param(
  [string]$StickIp = "",
  [string]$Run = "",
  [string]$Apk = "",
  [string]$BenchApk = "",
  [switch]$Resume,
  [switch]$SafeOnly,
  [switch]$Night,
  [switch]$Speed,
  [switch]$All,
  [double]$Hours = 6,
  [switch]$CheckOnly      # fetch the tools and show what would be started; asks nothing, touches no TV
)
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"    # downloads are many times faster without the progress bar
try { [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12 } catch { }

$Repo = "Emrodev/IPVIO-Stream"
$Branch = "audit/night-2026-12-24"                          # the build that is tested
$DefaultRun = "51596845364"                                 # CI run of that branch with both test APKs
$ToolCommit = "ffcf6379373fd8298dcfe9453a882d30caa89b33"                                 # the test tool, pinned
$Home_ = Join-Path $PSScriptRoot "ipvio-device-test"
$Windows = $env:OS -eq "Windows_NT"
$Exe = if ($Windows) { ".exe" } else { "" }
$Tools = Join-Path $Home_ "tools"
function Say($m) { Write-Host ((Get-Date -Format "HH:mm:ss") + " " + $m) }
function Die($m) { Write-Host ""; Write-Host "STOPPED: $m" -ForegroundColor Red; if (-not $CheckOnly) { Read-Host "Press Enter to close" | Out-Null }; exit 1 }
function Fetch([string]$url, [string]$file, [string]$what) {
  Say "Downloading $what (once) ..."
  try { Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $file } catch { Die "download of $what failed: $($_.Exception.Message). Is this PC online?" }
}
function Get-Zip([string]$url, [string]$what, [string]$into) {
  New-Item -ItemType Directory -Force $into | Out-Null
  $zip = Join-Path $Tools "download.zip"
  Fetch $url $zip $what
  Expand-Archive -Path $zip -DestinationPath $into -Force
  Remove-Item $zip
}
New-Item -ItemType Directory -Force $Tools | Out-Null

Write-Host "IPVIO Stream device test" -ForegroundColor Cyan

# ---- the questions, all at the start
$IpFile = Join-Path $Home_ "stick-ip.txt"
if (-not $StickIp -and (Test-Path $IpFile)) { $StickIp = (Get-Content $IpFile -TotalCount 1).Trim() }
$Playlist = ""
if (-not $CheckOnly) {
  while ($StickIp -notmatch '^\d{1,3}(\.\d{1,3}){3}(:\d+)?$') {
    Write-Host ""
    Write-Host "On the stick: Settings > My Fire TV > Developer options > ADB debugging: ON"
    Write-Host "Its address:  Settings > My Fire TV > About > Network"
    $StickIp = (Read-Host "IP address of the stick (for example 192.168.178.40)").Trim()
  }
  Set-Content -Path $IpFile -Value $StickIp -Encoding ASCII
  Write-Host ""
  Write-Host "For a fair speed comparison the test app can get the same playlist as your app. The address is only sent to the"
  Write-Host "stick, never saved or shown in the report, and the test app's data are deleted at the end."
  if ($Night) { Write-Host "The night run plays from your provider for hours (one stream at a time). Do not use the account elsewhere." }
  $Playlist = (Read-Host "Your playlist address (M3U or Xtream link), or just Enter to skip").Trim()
  while (($Night -or $Speed -or $All) -and -not $Playlist) { $Playlist = (Read-Host "This test needs your playlist address").Trim() }
  Write-Host ""
  Write-Host "What happens: your installed IPVIO app is opened and used like with the remote; nothing in it is changed"
  Write-Host "(small traces stay, such as the last channel). The TEST app is installed; if one is there, ITS DATA IS DELETED."
  Write-Host "The volume is 0 and the screensaver off during the test, both are put back. Do not use the TV meanwhile."
  if ((Read-Host "Type y and press Enter to start").Trim().ToLower() -notin @("y", "yes", "j")) { Write-Host "Nothing was changed."; exit 0 }
}

# ---- adb, and the TV's permission while you are still here
$Adb = Join-Path $Tools "platform-tools/adb$Exe"
if (-not (Test-Path $Adb)) {
  $found = Get-Command adb -ErrorAction SilentlyContinue
  if ($found) { $Adb = $found.Source }
  else {
    Get-Zip "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" "adb" $Tools
    if (-not (Test-Path $Adb)) { Die "adb is missing after the download" }
  }
}
if (-not $CheckOnly) {
  $serial = if ($StickIp -match ':') { $StickIp } else { "$($StickIp):5555" }
  $ErrorActionPreference = "Continue"     # adb writes notes to the error stream
  & $Adb connect $serial 2>&1 | Out-Null
  for ($i = 0; $i -lt 100; $i++) {
    $state = (& $Adb -s $serial get-state 2>&1) -join " "
    if ($state.Trim() -eq "device") { break }
    if ($i % 10 -eq 0) { Write-Host "LOOK AT THE TV: tick 'Always allow from this computer' and choose ALLOW." -ForegroundColor Yellow }
    Start-Sleep 3
    & $Adb connect $serial 2>&1 | Out-Null
  }
  if ($state.Trim() -ne "device") { Die "no connection to the stick. Is it on, is ADB debugging on, is the address right?" }
  $ErrorActionPreference = "Stop"
  Say "Stick connected."
}

# ---- the test app from GitHub (or your own files)
if (($Apk -and -not $BenchApk) -or ($BenchApk -and -not $Apk)) { Die "give both -Apk and -BenchApk, or neither" }
if (-not $Apk -and -not $CheckOnly) {
  $gh = Get-Command gh -ErrorAction SilentlyContinue
  if ($gh) { $Gh = $gh.Source }
  else {
    $ghDir = Join-Path $Tools "gh"
    $exe = Get-ChildItem $ghDir -Recurse -Filter gh.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $exe) {
      Get-Zip "https://github.com/cli/cli/releases/download/v2.62.0/gh_2.62.0_windows_amd64.zip" "GitHub CLI" $ghDir
      $exe = Get-ChildItem $ghDir -Recurse -Filter gh.exe | Select-Object -First 1
    }
    if (-not $exe) { Die "GitHub CLI is missing after the download" }
    $Gh = $exe.FullName
  }
  $ErrorActionPreference = "Continue"
  & $Gh auth status -h github.com 2>&1 | Out-Null
  if ($LASTEXITCODE -ne 0) {
    Write-Host "GitHub needs you to sign in once (to download the test app):" -ForegroundColor Yellow
    & $Gh auth login -h github.com -p https -w
    if ($LASTEXITCODE -ne 0) { Die "not signed in to GitHub" }
  }
  function Get-Apk([string]$id, [string]$name) {
    $dir = Join-Path $Home_ "apk/$id/$name"
    if (-not (Get-ChildItem $dir -Recurse -Filter *.apk -ErrorAction SilentlyContinue)) { Remove-Item $dir -Recurse -Force -ErrorAction SilentlyContinue; & $Gh run download $id -R $Repo -n $name -D $dir 2>&1 | Out-Null }
    Get-ChildItem $dir -Recurse -Filter *.apk -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
  }
  $id = if ($Run) { $Run } else { $DefaultRun }
  Say "Test app: CI run $id"
  $Apk = Get-Apk $id "ipvio-stream-debug"
  $BenchApk = Get-Apk $id "ipvio-stream-bench"
  if ((-not $Apk -or -not $BenchApk) -and -not $Run) {   # the files of a run are kept only for some days
    $id = ((& $Gh run list -R $Repo -w build.yml -b $Branch -e workflow_dispatch -s success -L 1 --json databaseId -q ".[0].databaseId") -join "").Trim()
    if ($id) { Say "Test app: newest CI run $id"; $Apk = Get-Apk $id "ipvio-stream-debug"; $BenchApk = Get-Apk $id "ipvio-stream-bench" }
  }
  $ErrorActionPreference = "Stop"
  if (-not $Apk -or -not $BenchApk) { Die "the test APKs could not be downloaded. Start a build of $Branch on GitHub (Actions > build.yml > Run workflow), then try again." }
}

# ---- the test tool (this repository, pinned to one commit)
if (Test-Path (Join-Path $PSScriptRoot "full/full_test.py")) {   # started inside a copy of the repository
  $Src = $PSScriptRoot | Split-Path -Parent | Split-Path -Parent
} else {
  $Src = Join-Path $Home_ ("src-" + $ToolCommit.Substring(0, 8))
  if (-not (Test-Path (Join-Path $Src "ok.txt"))) {
    $zip = Join-Path $Tools "tool.zip"
    Fetch "https://github.com/$Repo/archive/$ToolCommit.zip" $zip "the test tool"
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [IO.Compression.ZipFile]::OpenRead($zip)
    foreach ($e in $archive.Entries) {   # only what the test needs, without the top folder
      $rel = $e.FullName.Substring($e.FullName.IndexOf('/') + 1)
      if ($e.Name -and $rel -match '^(tools/device-test/|docs/testing/mock/|app/src/main/java/com/ipvio/stream/Dict)') {
        $to = Join-Path $Src $rel
        New-Item -ItemType Directory -Force (Split-Path -Parent $to) | Out-Null
        [IO.Compression.ZipFileExtensions]::ExtractToFile($e, $to, $true)
      }
    }
    $archive.Dispose(); Remove-Item $zip
    Set-Content (Join-Path $Src "ok.txt") "ok" -Encoding ASCII
  }
}
$Tool = Join-Path $Src "tools/device-test/full/full_test.py"
if (-not (Test-Path $Tool)) { Die "the test tool is incomplete: delete $Src and start again" }

# ---- Python
function Test-Python([string]$path) {
  # "python" on Windows can be a shortcut to the Microsoft Store that runs nothing
  try { $v = & $path -c "import sys, ctypes, zipfile; print(sys.version_info >= (3, 8))" 2>$null; return ($v -join "") -eq "True" } catch { return $false }
}
$Python = Join-Path $Tools "python/tools/python.exe"
if (-not (Test-Path $Python)) {
  $Python = ""
  foreach ($n in "python", "python3") {
    $found = Get-Command $n -ErrorAction SilentlyContinue
    if (-not $Python -and $found -and (Test-Python $found.Source)) { $Python = $found.Source }
  }
  if (-not $Python) {
    Get-Zip "https://api.nuget.org/v3-flatcontainer/python/3.12.7/python.3.12.7.nupkg" "Python" (Join-Path $Tools "python")
    $Python = Join-Path $Tools "python/tools/python.exe"
    if (-not (Test-Python $Python)) { Die "Python does not start after the download" }
  }
}

# ---- the videos of the test provider, made once with ffmpeg; not needed with your own playlist and without set B
$NeedMedia = $All -or -not ($Night -or $Speed -or ($SafeOnly -and $Playlist))
$Media = Join-Path $Home_ "media"
if ($NeedMedia -and -not (Test-Path (Join-Path $Media "ready.txt")) -and -not $CheckOnly) {
  $oldPath = $env:Path
  if (-not (Get-Command ffmpeg -ErrorAction SilentlyContinue)) {
    $ff = Get-ChildItem (Join-Path $Tools "ffmpeg") -Recurse -Filter "ffmpeg$Exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $ff) {
      Get-Zip "https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-win64-gpl.zip" "ffmpeg (about 200 MB)" (Join-Path $Tools "ffmpeg")
      $ff = Get-ChildItem (Join-Path $Tools "ffmpeg") -Recurse -Filter "ffmpeg$Exe" | Select-Object -First 1
    }
    if (-not $ff) { Die "ffmpeg is missing after the download" }
    $env:Path = $ff.DirectoryName + [IO.Path]::PathSeparator + $env:Path
  }
  Say "Making the test videos (once, several minutes) ..."
  New-Item -ItemType Directory -Force $Media | Out-Null
  & $Python -X utf8 (Join-Path $Src "docs/testing/mock/mock_iptv.py") --state (Join-Path $Home_ "mock-state") --media $Media --make-media
  if ($LASTEXITCODE -ne 0) { Die "the test videos could not be made" }
  Set-Content (Join-Path $Media "ready.txt") "ok" -Encoding ASCII
  $env:Path = $oldPath
}

$a = @("-u", "-X", "utf8", $Tool, "--device", $StickIp, "--adb", $Adb, "--apk", $Apk, "--bench-apk", $BenchApk,
  "--dicts", (Join-Path $Src "app/src/main/java/com/ipvio/stream"), "--media", $Media, "--out", (Join-Path $Home_ "results"), "--yes")
if ($Resume) { $a += "--resume" }
if ($All) {
  if (-not $PSBoundParameters.ContainsKey("Hours")) { $Hours = 10 }
  $a += @("--parts", "a,s,b,c", "--max-hours", $Hours.ToString([Globalization.CultureInfo]::InvariantCulture))
}
elseif ($Speed -and $Night) { $a += @("--parts", "s,c", "--max-hours", $Hours.ToString([Globalization.CultureInfo]::InvariantCulture)) }
elseif ($Speed) { $a += @("--parts", "s") }
elseif ($SafeOnly) { $a += @("--parts", "a") }
elseif ($Night) { $a += @("--parts", "a,c", "--max-hours", $Hours.ToString([Globalization.CultureInfo]::InvariantCulture)) }
if ($CheckOnly) {
  Write-Host "adb:    $Adb"
  Write-Host "python: $Python"
  Write-Host "tool:   $Tool"
  Write-Host "start:  $Python $($a -join ' ')"
  exit 0
}

$env:IPVIO_PLAYLIST = $Playlist     # not on the command line, so it shows up in no process list
$ErrorActionPreference = "Continue"
try { & $Python @a; $code = $LASTEXITCODE } finally { $env:IPVIO_PLAYLIST = "" }

$report = Get-ChildItem (Join-Path $Home_ "results") -Recurse -Filter report.html -ErrorAction SilentlyContinue |
  Sort-Object LastWriteTime | Select-Object -Last 1
if ($report -and $code -eq 0) {
  Write-Host ""
  Write-Host "Report: $($report.FullName)" -ForegroundColor Green
  if ($Windows) { Start-Process $report.FullName }
}
elseif ($code -ne 0) { Write-Host "The test did not start or was cancelled (code $code)." -ForegroundColor Yellow }
Read-Host "Press Enter to close" | Out-Null
exit $code
