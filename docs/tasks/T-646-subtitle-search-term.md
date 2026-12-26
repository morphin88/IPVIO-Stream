# T-646: the subtitle search term can be changed (issue #557)

## Goal

A subtitle service (or the playlist) can list an episode under another name or number. Then the app's own search finds nothing and there was
no way to search for something else.

## Changes

- `SubSearchLogic.kt`: `editText` (start text of the field) and `typed` (query from the typed text).
- `SubSearchUi.kt`: the line with title and episode above the hits is now a `Field` (the app's shared text field, phone keyboard allowed).

## Acceptance criteria

- The first search is unchanged. A typed term is searched after "Done". The subtitle is remembered for the title that plays.

## Not changed

- The subtitle search on the phone remote (`/subs`) has no term of its own: it would need a new route parameter (CLAUDE.md section 5).
- No new UI texts, no storage change, no new dependency.

## Risks

- Player panel on TV: focus between field, keyboard and hits is only reasoned from the code.

## Documentation

CHANGELOG, TESTING T522, B-972, WEBSITE.

## Test results

- `SubSearchLogicTest` 20/20 (kotlinc 2.5.0, JUnit 4.13.2). `ui-check`, `focus-check`, `untranslated-check`, `behaviour-check` run.
- Not run: Gradle, so `SubSearchUi.kt` is not compiled; emulator; device.

## Status

Done in code; open: CI build and device test (B-972).
