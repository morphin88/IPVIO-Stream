# T-306 – Xtream categories in the background (ADR and plan only)

**Status:** done as documentation (16 Dec 2026). **No code changed.** Part of the chain `docs/tasks/CHAIN-weak-devices.md`; plan in `docs/tasks/T-298-weak-device-playlist-import.md`.

## Goal
Decide, with reasons, whether Xtream loading should fill the list in steps (live first, movies and series later, or per category as VesperTV does), and record the rules for it.

## Files
- `docs/adr/0010-xtream-categories-in-background.md` (new), `docs/adr/README.md` (row added).

## Decisions
1. **Per-category background fill (VesperTV model) is not recommended.** Reason: hundreds of requests against provider limits, new stored per-category state, half lists with merge, favorites and history risks; the gain figure is from another app and not measured here.
2. **A two-step load (live first, then movies and series) is the only candidate and waits for a measurement** from the weak device after T-300 to T-303. Reason: it needs no new storage format but changes the write path and what the user sees.
3. **No implementation in this task.** Reason: the chain row says ADR and plan only, and CLAUDE.md section 6 requires approval for IPTV core changes.

## Acceptance
ADR 0010 exists, states options, decision, rules and the measurement trigger; no code, storage or string change.

## Risks
None for users (documentation only). Unverified: the user-visible load time on the weak device after T-300 to T-303.

## Test results
No tests needed (documentation). english-check and protected-check run against HEAD (see WORK_STATE).
