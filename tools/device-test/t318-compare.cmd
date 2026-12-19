@echo off
rem T-318 comparison on the Fire TV stick in one go (see t318-compare.ps1 and docs/tasks/HANDOFF-T318-measure-on-pc.md):
rem baseline build against the new build, the playlist added with each debug APK, the bench start test with 3 restarts, one
rem run with the daily refresh due; the result files are copied to docs\quality and pushed. About 1 to 1.5 hours.
rem Before: TV on and showing the stick, screensaver off, stick connected (adb connect <stick-ip>:5555).
rem Examples:
rem   t318-compare.cmd
rem   t318-compare.cmd -StickIp <stick-ip>
rem   t318-compare.cmd -Steps 3,4,5       (go on after a stop)
rem   t318-compare.cmd -NoPush
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0t318-compare.ps1" %*
set RC=%ERRORLEVEL%
echo.
echo t318 comparison finished, exit code %RC%
pause
exit /b %RC%
