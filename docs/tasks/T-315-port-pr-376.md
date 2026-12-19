# T-315 - Port of PR #376: large TV guides prepared on the guide worker

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK; `Epg.kt` has Android imports). Chain 2 row 7; plan in `docs/tasks/CHAIN-weak-devices-2.md`. Source: pull request #376 (T-263 there, branch `codex/guide-performance`), ported by hand because it conflicts with this branch. The pull request itself is untouched.

## Goal
On a list with 56,000 live channels the caller of `Xmltv.start` no longer builds the channel list and the wanted-id set; the guide worker does. Exact guide matches build no fallback index. Programme text that is not stored is not read.

## Files
- `Epg.kt`: channel list and `wanted` set built inside the worker coroutine; the programme loop reads text only when the programme is stored.
- `EpgMatchLogic.kt`: `match` keeps a set of lower-case guide ids; `byNormId` and `byName` are built lazily.
- `EpgMatchLogicTest.kt`: new test `matchingIdsDoesNotReadGuideDisplayNames` (12/12 of the class run).

## Decisions
1. **Kept from the PR:** worker preparation, lazy indexes, text skipping, the test. Result of `match` is the same for every input (exact id first, then normalised id, then name).
2. **Left out: moving `job?.cancel()` before the "no address" return.** The PR cancels a running load when no address exists; today the running load continues. Not needed for the goal, behaviour change. Not ported.
3. **Changed from the PR: a cheap `items.none { LIVE }` check stays on the caller.** In the PR, a list without live channels cancels the running job and then sets the status inside the worker. With the check on the caller, the old order (status, return, running job untouched) stays. `none` stops at the first live item, so it costs nothing on large lists.
4. **Left out: PR documentation edits** (its T-263 file, B-275, T93, WORK_STATE lines): they use IDs that clash with this branch. Own IDs: T-315, B-325, TESTING T152.
5. **Smart cast:** the PR stored the programme with `ch` after a separate boolean `keep`; Kotlin does not smart cast through it, so the store line repeats `ch != null && s != null && e != null`.
6. `manual` is an immutable map replaced as a whole (`@Volatile`), so reading it on the worker is safe.
7. Guide cache content: unchanged by design (same channels, same programmes kept, same limits). The PR's own check (identical cache data except the save time) is **not repeated here**; device step below.
8. Weak1 result "guide 0 channels": this change does not fix that (the guide waited for a late list, T-313). It only removes caller work and allocations; gain **not measured**.

## Acceptance
- JVM: `EpgMatchLogicTest` 12/12 (kotlinc 2.0.21 + JUnit 4.13.2, with scratch `Kind` stub and `LangTagLogic`, `ParseFastLogic`, `ParentalLogic`).
- Device: see register B-325.

## Risks
`Epg.kt` is not compiled here; CI compiles it. A programme with a channel that is not wanted now skips time parsing (no visible effect).
