# T-164 – Customize home: live preview with the real home screen

> **Removed again in T-168 (9 Dec 2026).** The live preview did not work well.

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Requested by the maintainer after PR 270 (T-162 has only the miniature).

## Change
- `HomeLive.kt` (new): `HomeLive` state and `HomeLivePanel`, a dialog bar like `ViewLivePanel`: all home rows side by side, OK picks up, Left/Right moves, OK drops; the home screen behind scrolls to the focused row via `AppNav.homeScrollKey`; buttons "Ausblenden"/"Einblenden", bar position, "Fertig".
- `MainActivity.kt`: shows the panel while `HomeLive.active`; "Fertig" goes back to Settings > Startseite anpassen.
- `HomeLayout.kt`: button "Live-Vorschau starten" on the page. `ViewLive.kt`: `LChip` and `LDone` are now `internal` (shared look).
- Stored data is unchanged.

## Limits (unverified, no device here)
- Rows "Serien nach Genre" and "Filme nach Genre" have no list key of their own, so the home screen cannot scroll to them.
- Rows without content show nothing behind.
- Focus stays on a moved chip (keyed Row in a horizontal scroll).

## Tests
No pure logic added; manual steps in register entry B-162 (CLAUDE.md section 17).
