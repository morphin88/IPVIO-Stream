# T-730 - Xtream lists that arrive much too short

## Goal

A user of 1.6 (Google TV Streamer) added a second Xtream playlist with "Load everything". First attempt: 2,758 of 8,304 channels, 0 of 37,192 movies, 18 of 16,934 series. After deleting and adding it again: 8,304 channels, 6 movies, 6 series. The app reported nothing.

**Update: the log showed another cause.** All 62,430 entries arrived; the app hid 59,214 of them, through a stored content choice (confirmed by the user). See T-731. Point 4 below removes that choice at deletion; the check for short lists would not have helped here and stays as a safeguard: it closes gaps in the code that let a short list pass as complete.

## Found

1. `XtreamApi`: only an empty movie or series list counted as missing; 6 of 37,192 was accepted and stored.
2. get.php of unknown size: the category check accepted the list when the provider did not answer, and a list known to miss categories was kept without a message when the API failed.
3. After an incomplete API answer (`apiOrList`) the get.php list was taken without any check.
4. Deleting a playlist left `xt_api_<key>` and the content choice.

## Changes

- New `XtreamShortLogic.kt`: rule, probes, limits. `XtreamApi.kt`: the check for channels, movies and series; a category list that fails is asked for once more.
- `PlaylistStore.kt`: message, the checks above, `forgetLoad`.
- No storage format, key or text was changed; the message existed already.

## Risks

- Providers with many empty categories get up to three more small requests per kind and attempt.
- A provider that never answers requests for one category and lists many empty ones gets the message at each load.
- A short list that is still short replaces the stored one at a refresh, as before.

## Open

- The language choice applies to every playlist of a profile and is not mentioned while adding one; it can also hide titles of a second playlist. Not changed.
- Device steps of B-1142.

## Tests

`XtreamShortLogicTest`, `XtreamShortListTest`; see `WORK_STATE.md` for the run.

Status: implemented, not device tested.
