@echo off
rem T-322 step 0: Sports Hub timing on the Fire TV stick (see t322-sport-perf.ps1 and docs/tasks/T-322-sports-hub-faster-overview-PLAN.md).
rem Starts the CI build of the branch and waits for it, installs the debug APK on the stick (the test app keeps its playlist; when it is
rem missing, the playlist is added from %USERPROFILE%\.ipvio-autotest-url), opens the Sports Hub cold and twice warm and writes the
rem SportPerf times to t322-sport-perf-<date>-<HHmm>\SUMMARY-sport.txt. About 20 minutes.
rem Before: TV on and showing the stick, screensaver off, stick connected (adb connect <stick-ip>:5555), Sports Hub start tab "Overview".
rem Examples:
rem   t322-sport-perf.cmd
rem   t322-sport-perf.cmd -StickIp <stick-ip>
rem   t322-sport-perf.cmd -Run 123456789          (an existing CI run, no new build)
rem   t322-sport-perf.cmd -Push                   (copy the result to docs\quality and push it)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0t322-sport-perf.ps1" %*
set RC=%ERRORLEVEL%
echo.
echo t322 Sports Hub timing finished, exit code %RC%
pause
exit /b %RC%
