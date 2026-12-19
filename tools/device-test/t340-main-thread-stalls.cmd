@echo off
rem T-340: main-thread stalls over 100 ms and janky frames in the first 30 s after a cold start (bench APK on the Fire TV stick); see t340-main-thread-stalls.ps1 and docs/quality/start-perf-howto.md.
rem   t340-main-thread-stalls.cmd
rem   t340-main-thread-stalls.cmd -StickIp <stick-ip> -Runs 3 -Keys
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0t340-main-thread-stalls.ps1" %*
set RC=%ERRORLEVEL%
echo.
echo t340 stall check finished, exit code %RC%
pause
exit /b %RC%
