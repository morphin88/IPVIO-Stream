# Audit stage 13: sidebar, header, focus, shared UI

- Read at commit `a096e0e` (`origin/audit/night-2026-12-24`).
- Read completely: all 58 files of stage 13 (`stage-files.py 13`). Files not read: none.
- Callers outside the stage were read in the parts that matter for a finding, not completely.
- Everything here comes from reading the code. Nothing was built, run or measured. **unverified** marks what is not proven.
- Paths are in `app/src/main/java/com/ipvio/stream/`. "Limit?": "yes" = a proposal or a plan, not a fix.

Findings: critical 0, high 1, medium 5, low 14.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S13-01 | `Keys.kt:44`; `DetailScreen.kt:1289` | Bug, data | high (key repeat of Menu on real remotes: **unverified**) | The Menu key acts on every key repeat. Holding it in "Continue watching" removes one title after the other; on other cards it switches the favorite or the seen mark on and off many times | Act only with `repeatCount == 0`, still consume the repeats | Low; test for the decision in a `*Logic.kt` | no |
| S13-02 | `Header.kt:289`, `310-317`; `AppUpdate.kt:202-205`; `SettingsHub.kt` (update button, near 2165) | Bug | medium | The update started at the bell runs in the scope of the header. Opening an area without this header (Browse, Search) cancels it without a word. A second press starts a second download, which deletes the file of the first one; both can fail with "not a valid app file". The button in Settings has a busy guard, but is cancelled on leaving too | One app-wide scope and one running download in `AppUpdate` | Medium: the installer can then open after the page was left | yes: the installer opens on another page |
| S13-03 | `Live.kt:56-58`; `Header.kt:292-306`; `SettingsExtra.kt:157`; `MainActivity.kt:1063-1070`, `1300` | Parental control | medium | Reminders are shared by all profiles. The bell, the list in Settings, the card and the system notification show channel and show title without asking `PrivateCats` or `Parental`. A reminder for a channel that is private or adult is readable in every profile. New episodes of a favorite series in a private category are shown as well | Filter with `PrivateCats.isPrivateId` and the adult check, or show a neutral text | Low | yes: visible change |
| S13-04 | `Dropdown.kt:175`; `KeyPad.kt:122`; `LiveTab.kt:1026-1027` | Focus | medium (**unverified** on a device) | Menu, PIN pad and reminder card ask for the focus once and swallow the failure. If the row of the lazy list is not laid out yet, or `selected` is beyond the last row, the menu has no cursor. `SectionPlaylistUi.kt:74-75` already uses `focusSoon` for this reason | `focusSoon`, and limit `selected` to the list | Low | no |
| S13-05 | `PlayerControls.kt:370`, `430`, `433`; `I18nCore.kt:139-191` | Speed, main thread | medium (not measured) | Position and remaining time go through the dictionary. In every language except German each new time tries all 243 patterns, about 2 texts per second while the controls are visible, more while seeking. Each one stays in `memo`; beyond 6,000 entries it is cleared, with all UI texts | `raw = true` at these three places | Low: no dictionary key is without a letter, so the text is the same | no |
| S13-06 | `Dropdown.kt:215`; callers `Header.kt:304-308`, `382`, `LiveTab.kt:567`, `586`, `BoomerSettings.kt:196`; `Components.kt:293` | Wording | medium | Names from the playlist (playlists, categories, shows at the bell, own lists) are translated like UI texts when they match a key or a pattern. The comment at `Text` (`Lang.kt:200-205`) says content must be `raw` | Let the caller say which rows are content | Low | yes: visible change |
| S13-07 | `Sidebar.kt:267-277` | Speed | low (not measured) | About 17 labels are measured while composing, again for each of the 6 screens that have their own sidebar | Keep the last result per density, scale, font and language | Low | no |
| S13-08 | `Sidebar.kt:270`; `Lang.kt:231` | Layout | low, **unverified** | The labels are measured without the chosen font. With a wider font the open sidebar can be too narrow | Measure with `General.fontFamily()` | Low | yes: width can change |
| S13-09 | `Ui.kt:629-633`; `BrowseScreen.kt:636`; `DetailScreen.kt:1073` | Speed | low | `shimmerColor()` reads the animated value while composing, so these placeholders are composed again in every frame while loading | Use the overload of `SkeletonBox` that takes the state (`Ui.kt:643`) | Low | no |
| S13-10 | `KeyLook.kt:60-64`; `ThemeMath.kt:107-116` | Speed | low | `focusFill` works out the deep accent (up to about 100 contrast steps) for each focused element, also with the white focus look that does not use it | Work it out only for the accent look, or keep it per accent | Low | no |
| S13-11 | `AreaSource.kt:21`; `Backup.kt` (`NAMES`) | Data | low | The playlist choice per section (`ipvio_section`) is not in the backup and is lost after a restore. No document says that this is intended | Decide, then add it | Low | yes: backup format, plan |
| S13-12 | `ParentalLogic.kt:42-56` | Parental control | low | The PIN failure counter is only in memory. Ending the app gives five new tries. It also uses the wall clock | Store the counter; use the time since boot while the app runs | Low | yes: new stored key, plan |
| S13-13 | `Live.kt:120-124` | Bug | low | Finished reminders are removed only in `schedule`. `markDone` does not call it, so the entry and the dot at the bell stay until the next start. Related to S8-27 | Prune in `markDone` | Low | yes: visible change |
| S13-14 | `HomeScreen.kt:802-803` | Bug | low | A bell entry of a channel or series that is not in the list in memory (other playlist) does nothing when chosen | Show a message | Low | yes: visible change |
| S13-15 | `Header.kt:215`, `231`; `Sidebar.kt:312` | Focus | low | `HeaderFocus.returnTo` stays set when the area is left by the Home key, a colour key or the phone. A later visit puts the cursor on the tab instead of the content | Clear it at each change of the area | Low | no |
| S13-16 | `General.kt:228`; `I18nCore.kt:125` | Speed, main thread | low (not measured) | A language change reads the dictionary (about 3,375 keys) on the main thread at the next text | Prepare it in the background first, then switch | Low | no |
| S13-17 | `AreaSource.kt:27-34`; `HomeScreen.kt:296` | Race | low, **unverified** | `loaded` is set before the values are read, and the plain map is read from the main thread and from the background: the second reader can see no choice | Fill a new map, publish it, then set `loaded` | Low | no |
| S13-18 | `AppToast.kt:52`, `68` | Look | low | The text is empty as soon as the message ends, so an empty pill fades out | Keep the last text while fading | Low | yes: visible change |
| S13-19 | `Keys.kt:45` | Keys | low | Long OK works only with the centre key, not with Enter. Remotes and keyboards that send Enter cannot open the menus this way | Accept Enter and the number pad key too | Medium: key handling everywhere | yes: changed operation |
| S13-20 | `Visuals.kt:48`; `Components.kt:188` | Speed | low | A constant pattern and a `String.format` are built again for each placeholder and badge | Keep the pattern as a constant | Low | no |

## The high finding

**S13-01.** Input: hold the Menu key on a title in "Continue watching" (`HomeScreen.kt:1609`, `favKeys(remove)`).
Path: `longOkKeys` calls `onMenu()` at each `KeyDown` and does not look at `repeatCount` (`Keys.kt:44`); the branch for OK directly
below does. `remove` calls `WatchStore.remove`, which stores the shorter list. The row has no keys
(`rememberFocusRemove(slotKeeps = true)`), so the next title moves into the focused place and the next repeat removes it.
Android's default repeat is about 20 per second after half a second, so a long press can empty the row. There is no undo.
Nothing else catches it: `MainActivity.dispatchKeyEvent` does not handle Menu, and `remove` does not ask.
Also affected: last searches (`SearchScreen.kt:500`) and recent channels (`PlayerLive.kt:452`), which are removed the same way;
`Components.kt:309`, `HomeParts.kt:404`, `917`, `PlayerLive.kt:334`, `LiveTab.kt:848`, `ContentChoiceScreen.kt:221`, `365` and
`DetailScreen.kt:1287`, `1289`, where the state flips and the end state is chance.
Open: whether a remote sends repeats for Menu. Some send a single press; then nothing happens there.

## Checked, no finding

- No setting in these files is written without effect: the sidebar and section choices are Compose state.
- Changing or removing the PIN asks for the old one. The PIN pad blocks the phone keyboard.
- Reload and playlist switch run in the scope of the store and survive leaving the page.
- The reminder card starts only channels of the filtered list.
