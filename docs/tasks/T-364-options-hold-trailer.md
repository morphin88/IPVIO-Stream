# T-364 – Title page: with the options always shown, the trailer starts held on a title with choices

## Goal

With "Always show playback options" on (T-362), the options are meant to be seen before every play. On an NVIDIA Shield the trailer started by itself on the title page, and the page hides the options while a trailer plays, so they only appeared after "Stop trailer". With the setting on and a title that has choices, the page now opens with the trailer held.

## Changes

- `DetailOptionsLogic.kt`: `holdTrailer(alwaysShow, hasChoices, byUser)`.
- `DetailScreen.kt`: `trailerByUser` (set by "Stop trailer" / "Resume trailer" in both button rows and by Back on a playing trailer), `hasChoices` (the same condition as the "Playback options" button), and a `LaunchedEffect` that holds the trailer (`trailerPaused = true`) when `holdTrailer` says so.
- `TrailerHoldTest.kt`: JVM tests.

## Not changed

- The trailer itself (`TrailerPreview`), B-400 (plays only while the cursor is still), the "Trailer" button, and the setting "trailer preview".
- `PlayerScreen.kt`, playlist sources, SharedPreferences keys (no new key).

## Depends on

T-362 (PR #443): the setting "Always show playback options". This branch starts from it.

## Acceptance criteria

1. Setting on, title with choices: the page opens with "Resume trailer" and the options visible; no trailer plays.
2. "Resume trailer" starts the trailer.
3. After the user started, stopped or Back-ed the trailer, choices found later do not hold it again.
4. Setting on, title with one source: the trailer plays by itself.
5. Setting off: unchanged.

## Risks

- Language versions found later on a Stalker portal (T-356) can turn `hasChoices` on after the trailer started: the trailer is then held mid-play. This is intended (the user asked to see the options), unless the user already touched the trailer.

## Documentation

- `docs/BEHAVIOUR-REGISTER.md`: B-413; marker of B-397 updated (Back also sets `trailerByUser`).
- `CHANGELOG.md`: Unreleased.

## Test results

- JVM: `TrailerHoldTest` (6 tests) green; full suite 2,847 tests, 0 failures, 2 skipped. Behaviour check: 1,263 markers, 0 missing (after updating B-397).
- Emulator (replica mock, no TMDB key, so no trailer): setting on; "Aaram" (2 sources) opens with "Hide options", "Source: Automatic", "2 sources"; "Hide options" works; a one-source title shows Play.
- Not run: the held trailer itself (needs a TMDB key: Shield or a device with a key).

## Status

Implemented, in review.
