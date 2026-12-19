# T-307c - Small images and no kept Home in "Automatic" on 1 GB devices

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 8; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
A device detected as memory tier 0 (about 1 GB) in "Automatic" decodes smaller card images and does not keep Home composed under a detail page, as "Weak device" already does.

## Files
- `DevicePerfLogic.kt`: `profile`, "Automatic" branch: `smallImages = low`, `keepHome = !low`; KDoc updated.
- `DevicePerfLogicTest.kt`: the low-memory Automatic test now expects small images and no kept Home (6 tests, 6/6 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Only tier 0 in "Automatic"** changes. Tier 1 and 2, "Strong device" and "Weak device" are unchanged (a test keeps "Strong device" on tier 0 at full images and kept Home). Reason: the user who picked "Strong device" decided against it; stronger devices have the memory.
2. **No other switch moved** (animations, background picture, focus shadow stay on). Reason: the plan names only images and kept Home; smallest change with a measurable memory effect.
3. No UI string changed (the setting text is a protected translation key). No storage change: the setting key stays, the profile is computed from it at runtime.

## Acceptance (device)
On a 1 GB device in "Automatic": posters and landscape cards load at w185 / w300, Home is built again after returning from a detail page, nothing else looks different. A normal device and "Strong device" look as before.

## Risks
Cards slightly less sharp on 1 GB devices on a large TV; Home rebuilds after a detail page (a moment of loading). Unverified on device. Compare with the T-307a line "Memory after Home" before and after.
