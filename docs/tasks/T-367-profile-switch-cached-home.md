# T-367 – Profile switch: show the profile's cached home while the list is parsed again

## Goal

A profile switch restarts the app. When the two profiles use different language choices, the one stored list copy does not fit the new profile, so the stored whole list is parsed again. Before this task the full-screen "Loading playlist" screen showed for about 5 s and the home rows came about 6.9 s after the OK press. The new profile's own home snapshot (T-277) is shown instead while the list is parsed.

## Changes

- `PlaylistStore.kt`: `preread` reads the home snapshot also when the stored list header has another language choice (still only when a stored list exists). New state `reparse`, true only while the stored list written for another language choice is parsed again (not for a database build or a very large old list). That parse runs at background priority (`BgWork.io`) while a snapshot is on screen. When a download follows, the snapshot is dropped so it does not flash up before the loading screen.
- `HomeSnapshotLogic.kt`: `use()` gets `reparsing`; the snapshot may show during a heavy load only when it is that re-parse.
- `HomeScreen.kt`: passes `PlaylistStore.reparse`; a press on a snapshot card, "Show all" or a category shows "The playlist is still loading." (existing translated text).
- `HomeSnapshotLogicTest.kt`: truth table for the new case.

## Not changed

No stored file name, format, cache key or preference key. Profiles, restart and the player are unchanged. Steps 2 (one stored copy per profile) and 3 ("Switching to <name>" screen) of the analysis were not done.

## Acceptance criteria

1. Switching between two profiles with different language choices shows the new profile's own rows within about 2 s, without the "Loading playlist" screen.
2. A press on a snapshot card during the parse shows the message, and the title opens once when the list is there.
3. A profile without a snapshot, a download, a database build, a language question and a load error keep their screens.
4. A normal cold start of the same profile is unchanged.

## Risks

- The full list arrives about 2 s later (background priority): 8.9–9.2 s instead of 6.9 s on the test TV.
- Weak sticks: the parse may take longer; not measured.

## Documentation

`docs/BEHAVIOUR-REGISTER.md` (B-288 new, B-283 text), `docs/TESTING.md` (T106), `CHANGELOG.md`.

## Test results

- Gradle `testDebugUnitTest assembleDebug`: 1838 tests, 0 failures, 0 errors, after the review fixes. behaviour-check 795 markers, 0 missing; ui-check, protected-check and english-check clean (the only hits are the German translation keys inside `Lang.tr`).
- Two review agents: the risk/correctness review found two bugs (snapshot flash before a download; database build treated as re-parse); both fixed.
- Device (Smart TV Pro, 14,124 titles, 13 Dec 2026): Main → Profile 2 rows at 2.0 s, Profile 2 → Main at 1.9 s after the OK press (before 6.9 s); list in at 8.9–9.2 s; OK on a card during the parse showed the message and opened the title once; Back returned to home; cold start of the same profile read the stored list without a parse.
- Not tested: "Show all" during the parse, profile without a snapshot, Fire TV.

## Status

implemented, in review
