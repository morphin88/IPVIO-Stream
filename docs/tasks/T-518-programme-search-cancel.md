# T-518 – Programme search: stop with the typing

## Goal
Typing in the search stays smooth.

## Cause (performance audit, checked on `dev`)
`SearchScreen.progMatch` went over all live channels without a cancellation point, and up to 40 short guides were asked 250 ms
after a key.

## Changes
The loop checks for cancellation every 256 channels. A longer wait before the short guides are asked was tried and taken out
again: the maintainer wants no hit to appear later than before.

## Not changed
Matching, result order, limits.

## Risks
None known.

## Documentation
`CHANGELOG.md` (no register entry).

## Test results
Gradle unit tests and debug build (see the commit); the change is in a composable's coroutine, no new JVM test. Not run: device.

## Device measurement
Source: `SUMMARY-short.txt` in `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114` (one run, Fire TV AFTKM, Android 11, against `dev`). Search: frame p50 27 ms in `dev`, 14 ms new; one run only. Screenshots of the search showed no
difference in design.

## Status
Done in code. Measured once on a Fire TV stick (above).
