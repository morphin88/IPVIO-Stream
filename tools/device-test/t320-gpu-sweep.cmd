@echo off
rem T-320a GPU sweep on the Fire TV stick (see t320-gpu-sweep.ps1 and docs/tasks/T-320-home-gpu-cost.md): adds the playlist with the
rem debug APK of the CI run, installs and compiles the bench APK of the same run, then measures every mask of the test-build switches
rem (bb_mask) with the same key pattern (parts "top" and "rows"), copies the scrubbed result files to docs\quality and pushes them.
rem About 45 minutes. Before: TV on and showing the stick, screensaver off, stick connected (adb connect <stick-ip>:5555).
rem Examples:
rem   t320-gpu-sweep.cmd -Run 123456789
rem   t320-gpu-sweep.cmd -Run 123456789 -StickIp <stick-ip>
rem   t320-gpu-sweep.cmd -Run 123456789 -SkipAdd -Masks "0,32768,4161536"
rem   t320-gpu-sweep.cmd -Run 123456789 -SkipAdd -Preset Backdrop   (T-320b: the 12 backdrop masks)
rem   t320-gpu-sweep.cmd -Run 123456789 -NoPush
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0t320-gpu-sweep.ps1" %*
set RC=%ERRORLEVEL%
echo.
echo t320 GPU sweep finished, exit code %RC%
pause
exit /b %RC%
