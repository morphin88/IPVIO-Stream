# T-731 - A content choice must not hide titles unnoticed

## Goal

Follow-up of T-730. The log of the user (1.6): 62,430 entries downloaded (8,304 + 37,192 + 16,934, exactly the provider's numbers), 2,758 live, 6 movies and 6 series shown, 374 divider lines, 72 by the language filter. 59,214 entries are not explained by the visible part of the line, and `contentChoice=true` says that the playlist has a stored choice. There is no "Content choice: ..." line, so the app did not ask while adding.

**Confirmed by the user:** "Choose content" > "Load everything" brought all titles back, so the stored choice hid them. **Not proven:** where it came from. The user never left anything out on purpose; likely the old preselection (other languages switched off, "Load" focused) at an earlier add of the same address, which 1.6 kept at deletion. "Reload from scratch" does not touch it. Not explained: the first attempt had 246,587 entries.

## Changes (approved by the maintainer)

1. A playlist added anew drops an old choice of its address (`ContentChoiceLogic.isOld`, `PlaylistStore.oldChoice`, `asksContent` for the phone page).
2. Settings > Playlists shows what the choice hides (`PlaylistStore.leftOut`, `DictT731.kt`, 16 languages, not checked by native speakers).
3. The log names the content choice, first in the line (`ParseReport.leftOut`).
4. The country question starts with everything selected; `CountryTagLogic.startExcluded` is removed. This replaces decision 2 of T-109 (device language and English preselected).

New stored value: `cut_<key>` in the existing `ipvio` preferences, removed with the playlist. Nothing renamed.

## Risks

- Large playlists load longer and need more memory when the user leaves nothing out. The language question for lists over the memory budget is unchanged.
- Existing choices stay, also those made by the old preselection; the new line shows them.

## Tests

`ContentLeftOutTest`; device steps in B-1143. Run: see `WORK_STATE.md`.

Status: implemented, not device tested.
