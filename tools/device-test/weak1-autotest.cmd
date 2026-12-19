@echo off
rem Automatic weak-device test on the weak1 emulator, no manual steps (see weak1-autotest.ps1):
rem sets the AVD to a weak profile (1 GB RAM, 256 MB app heap; old config kept as config.ini.before-weak1), cold-boots it,
rem installs the newest green CI build of the branch, runs phase 1 (add, reload, cancel), restart and phase 2, checks 60 s
rem of idle frames on Home, and writes one zip report next to the folder it was started from.
rem Needs: Android SDK (adb, emulator), the AVD "weak1", GitHub CLI "gh" logged in, the playlist address in
rem %USERPROFILE%\.ipvio-autotest-url (one line).
rem Examples:
rem   weak1-autotest.cmd
rem   weak1-autotest.cmd -Quick      (only add the playlist, TV guide, restart, idle check)
rem   weak1-autotest.cmd -NoEmulatorStart -KeepAvdConfig   (a real device connected with adb, e.g. a Fire TV stick)
rem   weak1-autotest.cmd -KeySeconds 0                    (no arrow-key test)
rem   weak1-autotest.cmd -Restarts 1                      (one restart instead of two)
rem   weak1-autotest.cmd -HeapMb 192
rem   weak1-autotest.cmd -KeepAvdConfig
rem   weak1-autotest.cmd -Apk C:\path\app-debug.apk -NoEmulatorStart
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0weak1-autotest.ps1" %*
set RC=%ERRORLEVEL%
echo.
if "%RC%"=="0" (echo weak1 test: PASS) else (echo weak1 test: FAIL or ERROR, exit code %RC%)
pause
exit /b %RC%
