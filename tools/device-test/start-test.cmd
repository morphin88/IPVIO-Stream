@echo off
rem Start test only: the test app keeps the playlist it already holds; two restarts with the cold start time, arrow keys right
rem after each start and once everything is loaded, then the idle check. For a real device connected with adb (Fire TV stick):
rem the TV must be on and show the stick. Further arguments are passed on (e.g. -Restarts 3).
call "%~dp0weak1-autotest.cmd" -StartOnly -NoEmulatorStart -KeepAvdConfig %*
