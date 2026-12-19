@echo off
rem T-342b (b1): timing of a channel open (Home with a playing preview, and direct opens by a test extra) with the bench APK on the Fire TV stick; see t342b-channel-open.ps1 and docs/tasks/T-342b-timing-and-player-build.md.
rem Install the bench APK of the CI run first (artifact ipvio-stream-bench). Examples:
rem   t342b-channel-open.cmd
rem   t342b-channel-open.cmd -StickIp <stick-ip> -Opens 10
rem   t342b-channel-open.cmd -NoHome            (skip the Home part: -NoHome; skip the direct opens: -NoDirect)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0t342b-channel-open.ps1" %*
set RC=%ERRORLEVEL%
echo.
echo t342b channel open timing finished, exit code %RC%
pause
exit /b %RC%
