@echo off
rem Short comparison on the Fire TV stick for the performance audit (T-524, T-525 and T-513 to T-519), see perf-short-test.ps1.
rem   perf-short-test.cmd -Step Check -StickIp <stick-ip>
rem   perf-short-test.cmd -Step Home
rem   perf-short-test.cmd -Step Page -Label new -Name guide -Keys "22,w3000,20x6"
rem   perf-short-test.cmd -Step Dev
rem   perf-short-test.cmd -Step Page -Label dev -Name guide -Keys "22,w3000,20x6"
rem   perf-short-test.cmd -Step Report
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0perf-short-test.ps1" %*
