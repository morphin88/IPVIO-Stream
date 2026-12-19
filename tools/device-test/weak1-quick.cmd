@echo off
rem Short weak-device test: only add the playlist and wait for the TV guide, restart from the stored list, idle check.
rem Same as weak1-autotest.cmd -Quick; further arguments are passed on.
call "%~dp0weak1-autotest.cmd" -Quick %*
