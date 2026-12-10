# T-183 – Marking an episode as watched by hand offers the next episode (issue #250, follow-up to T-153)

Status: implemented, not compiled, not device tested.

## Goal

When the user marks the episode they were in the middle of as watched (episode menu, "Watched" button for a season or the whole series), "Continue watching" moves on to the next episode that is not watched yet, as it does when the player finishes an episode. Before, the series was removed.

## Cause (read in the code)

`DetailScreen.kt`: `dropResume` and the per-episode toggle called `WatchStore.remove` when the marked keys contained the resume episode. T-153 fixed the player path only.

## Changes

| File | Change |
|---|---|
| `ManualWatchedLogic.kt` | New, no Android imports: `nextUnseen` picks the first following episode not marked watched |
| `Store.kt` | `WatchStore.advance`: replaces the entry by the next one, or removes it when there is none |
| `DetailScreen.kt` | `advanceResume` used by the season/series button and the episode toggle; a movie still removes the entry |
| `ManualWatchedLogicTest.kt` | New JVM test (7 tests) |

Unchanged: `PlayerScreen.kt`, stored keys and formats (`ipvio_watch`, `ipvio_eprog`).

## Risks

- Marking the whole series watched still removes the entry (nothing unwatched follows).
- Un-marking (reset) does not touch the entry, as before.
- The next entry uses the user's preferred variant, like the player.

## Tests

`ManualWatchedLogicTest`: written, **not run** (no Gradle here). Behaviour check: see the report.

## Device test steps

See B-184 in `docs/BEHAVIOUR-REGISTER.md`.
