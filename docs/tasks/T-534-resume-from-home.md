# T-534 – "Watch now" continues a started movie, and short places show seconds

## Goal

A movie with a saved place started from the beginning when "Watch now" was pressed in the big picture, and the new position replaced the saved one after 30 seconds. A place under one minute read "Resume · 0 min" and "at 0 min".

## Changes

- `ResumeTextLogic.kt` (new): the two labels, and the entry "Watch now" continues.
- `DetailScreen.kt`, `HomeScreen.kt`: use the labels; the button reads "Resume" for a started movie, also over the calm trailer.
- `MainActivity.kt`: `onPlayNow` uses the existing `resume` path of "Continue watching".
- `DictT534.kt` (new), `Lang.kt`: the two texts with seconds in all app languages.

## Not changed

What is stored and when, "Continue watching", series ("Watch now" opens their page), Live TV, recordings.

## Acceptance criteria

1. "Watch now" on a started movie plays from the saved place.
2. A movie without a saved place, a series and a recording behave as before.
3. No label reads "0 min".

## Risks

- Whoever used "Watch now" to start a movie over now has to use the "from the beginning" option on its page.
- The new texts are not checked by native speakers.

## Documentation

CHANGELOG, B-816, T493.

## Test results

See the pull request.

## Status

Done, waits for the maintainer (visible change).
