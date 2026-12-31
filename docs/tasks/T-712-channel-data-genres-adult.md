# T-712 – Use the open iptv-org channel data for genre categories and adult detection

## Goal

Live TV sorts channels into genre categories and recognises adult channels only by words in the category and channel name. Channels whose names say nothing are missed. The open collection iptv-org/database (Unlicense) lists categories and an adult mark per channel. The app uses them **in addition to** its own rules, for live channels only.

Figures from the published files (December 2026): 32,315 channels, 5,147 of them without a category; 375 marked as adult, of which the app's title rule alone finds 15 (the category name in a playlist often helps, so the real gap is smaller and unknown).

Depends on T-703 (channel logos, pull request 628): it already loads `channels.json` and finds a channel by guide ID or name. Start only when it is in `dev`.

### Plan

1. **Channel data.** Keep the genres and the adult mark when `channels.json` is read. No further file is loaded.
2. **Genres.** A channel joins a genre when today's rule *or* the collection says so. A channel never leaves a genre.
3. **Adult.** A live channel is adult when today's rule *or* the collection says so. The collection can never clear a channel. Same name, different answers (four names today, for example "Happy Channel"): not marked, unless guide ID or country decides.
4. **Setting.** One switch, off by default, separate from the logo setting. Off = nothing is loaded for it and everything behaves as today.

Steps 2 and 3 can be two pull requests; step 2 first, it carries less risk.

| Genre in the app | Categories of the collection |
|---|---|
| Sports | `sports` |
| Movies | `movies`, `series` |
| Documentaries | `documentary`, `science` |
| Kids | `kids` (not `animation` or `family`: they include channels for adults) |
| News | `news` (not `business` or `weather`) |
| Music | `music` |

### Decisions of the maintainer (2026-12-29)

1. The switch is off by default.
2. One switch for genres and adult detection.
3. An adult channel found this way is treated exactly like one found by name.

## Changes

- New `ChannelDataLogic.kt` (no Android imports): genre table, adult mark, stored form, matching by guide ID, then name and country; `KnownChannels` holds the index and the names already looked up.
- New `ChannelData.kt`: the switch (new key `data` in `ipvio_logos`), the stored copy, and what is made again when new data arrives. The file is not in the cache folder: when Android clears that, marked channels would show until the next download.
- `ChannelLogos.kt`: one read of `channels.json` writes the logo list and the channel data, whichever is needed. The format of the logo list stays, so existing copies stay valid (changed from the plan).
- `LiveGenre.kt`, `ParentalLogic.kt`: the "or" rules. The check with an `Item` is used wherever live channels can come up; movies and series keep the text check.
- `PlaylistStore.kt`: waits up to five seconds for the stored copy before it filters adult channels at the start, off the main thread, so none shows for a moment.
- `StartedTitlesLogic.kt`: keeps the guide ID, or a private channel found by it would be recorded in the history.
- `Parental.kt`, `PrivateCats.kt`, `HomeScreen.kt`, `LiveTab.kt`, `KidsScreen.kt`, `KidsSettings.kt`, `SettingsHub.kt`: lists are made again with new data.
- `LiveSettingsUi.kt`, `SettingsHub.kt`, `DictT712.kt`, `Lang.kt`: the switch on two pages. With a PIN and hidden adult content it cannot be switched off outside the unlocked parental control page (added while implementing: otherwise the PIN could be bypassed there).
- `SettingsReset.kt`, `BackupCheckLogic.kt`, `General.kt`: reset, backup, start.

## Not changed

- Existing preference names and keys, backup keys and stored playlist formats.
- The PIN, its storage and the meaning of the parental settings.
- Existing German UI strings (translation keys), manifest components, phone-remote routes.
- Movies and series: the collection knows only channels.
- Player, playlist sources and TV guide matching.
- No streams from iptv-org are added to the app.

## Acceptance criteria

1. Switch off: no request to the collection (unless channel logos are on), and the same genres and adult results as before.
2. Switch on: a channel that the collection lists as sports, with a neutral name, is in the Sports category.
3. No channel leaves a genre or loses its adult detection because of the data.
4. Switch on: a channel marked as adult is treated like one found by name in every place listed under "Changes", as decided in question 3.
5. A name shared by an adult and a normal channel is not marked without a matching guide ID or country.
6. A movie or series with the same name as an adult channel is not affected.
7. No network, an error or a broken file: today's rules apply, no crash and no empty categories.
8. Data that arrives after the playlist updates the genres and the hidden channels without a restart.
9. A list of 56,000 channels: no lookup runs while the screen is drawn; opening Live TV is not noticeably slower.

## Risks

- **A wrong mark hides a normal channel.** Off by default; ambiguous names are not marked.
- **False sense of safety.** The collection is not complete. The description must not promise that every adult channel is found.
- **Timing.** Until the first download is done, an adult channel can be visible. Later starts wait for the stored copy. A missed caller would leave a gap for good; a test checks the files with live channels.
- **Speed and memory.** One lookup per channel on large playlists, and more entries in memory than for logos alone. `channels.json` is about 8 MB, read as a stream. Not measured on a device.
- **Privacy.** A request to `iptv-org.github.io` shows that server the IP address. No playlist data is sent.
- **Match rate unknown.** Never tried with a real provider playlist.

## Documentation

- `CHANGELOG.md`: entry under "Unreleased".
- `docs/BEHAVIOUR-REGISTER.md`: new entry; check the entries on genre categories, parental control, private categories and channel logos.
- `docs/SETTINGS.md`, `docs/FEATURES.md`, `docs/PRIVACY.md`, `docs/TESTING.md`.
- `docs/WEBSITE.md`: a row for the new switch.

## Test results

- `ChannelDataLogicTest` and the tests of the changed logic: `ChannelDataLogicTest`, `StartedTitlesLogicTest`, `ParentalLogicTest`, `LogoLogicTest`: 24 of 24 locally (with a stand-in for `Models.kt`). `PipLogicTest`, `DictT712Test`, `SettingsResetCoverageTest`: only in CI.
- Real `channels.json` on a computer, channel names of the collection itself: of 378 marked channels the text rule finds 16, with the data 371; no unmarked channel is marked. The index takes about 7 MB. Match rate with a real playlist: not measured.
- `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`: passed.
- CI: not run at the time of writing; see the pull request or the commit.
- Download from iptv-org: not run (the host is blocked in the build environment). The fields were compared with the published `channels.json`.
- Device test on Fire TV and Android TV, with a large playlist: not run.

## Status

Implemented, approved by the maintainer. Device test open.
