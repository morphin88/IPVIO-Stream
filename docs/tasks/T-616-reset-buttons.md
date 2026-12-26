# T-616 – Both reset buttons cover what their text promises (audit S14-04)

**Status:** implemented, unit tests and debug build green; **not device tested**.

## Goal

"Reset this page" resets every setting of its page; "Reset all settings" resets every setting. User data stays.

## Affected files

`SettingsReset.kt`, `SettingsResetLogic.kt`, `Store.kt` (`AppSettings.resetAll`), `DiscoverStore.kt`, `SportAlerts.kt`,
`LiveSettingsUi.kt`, new test `SettingsResetCoverageTest.kt`. No stored key renamed, no new text.

## What the buttons reset now, in addition

- General page: "Continue watching" and recommendations on the TV home screen, straight to categories, keep awake,
  both trailer switches, device performance (at once, without a restart).
- Audio page: sound levelling.
- Live TV page: "Use my own guide first", "Prefer guide logos", "Copy recordings to Google Drive".
- Reset all: everything above; order and hidden rows of Customize home; Sports Hub alerts, "OK jumps to the game",
  "Hide results" and the mini window; Discover switches; downloads "Wi-Fi only" and "Delete automatically"; automatic
  update check; sort order in categories; Boomer mode size, logos, PIN on exit and areas.

## Decisions (safer choice, no question asked)

- Kept: playlists and their refresh plan and content types, favourites, history, positions, profiles and "ask at start",
  PIN, adult filter, private categories, API keys, Drive and VPN settings (sign-ins and connection data; switching a VPN
  off by a reset would expose traffic), own XMLTV and update addresses, download folder, start channel (a choice with
  its own button, per the audit), followed sports and leagues, team and game mutes, pinned games, reminders, chosen
  Boomer tiles, Discover profile and history, the learned 4K limit (has its own button).
- "Combine seasons" is now kept by "Reset all". Before, the reset re-decided it and could turn it off for a new install,
  which changes series ids under favourites and history.
- The DNS server is **kept** by both resets (maintainer decision, relayed by the coordinator session): a typed address
  must not be lost, and a playlist may only load through it.

## Acceptance criteria and test results

- `./gradlew testDebugUnitTest assembleDebug`: successful, 4572 tests, 0 failed, 3 skipped.
- behaviour-check (0 missing), ui-check (nothing over baseline), focus-check (0), untranslated-check (0): passed.
  protected-check and english-check ran; neither showed a finding caused by this change.
- `SettingsResetCoverageTest` fails for a new stored key in `General` or `AppSettings`, or a new setter on a settings
  page, that no reset knows. It does not see a setter called only from a file outside its list of settings pages.

## Risks

Both buttons change more than before. Settings not listed above behave as before.

## Documentation needed

The texts below (shared files are not edited by this session).

## CHANGELOG

- Fixed: "Reset this page" now resets every setting of the General, Audio and Live TV pages; several switches stayed as
  they were before.
- Fixed: "Reset all settings" now also restores the order and hidden rows of Customize home and the settings of Sports,
  Discover, downloads, updates and Boomer mode, and takes over the device performance choice without a restart.
  Playlists, favourites, history, PIN, DNS server and sign-ins are kept. "Combine seasons" is no longer changed by it.

## Behaviour register

- **B-915 "Reset this page" resets the whole page.** Every setting of the open page goes back to its default; other pages
  and user data stay; the start channel, VPN and DNS server stay. Markers: `ALL_PAGES`, `resetGuideSwitches`,
  `DevicePerf.set(ctx, DevicePerfLogic.AUTO)` in `SettingsReset.kt` / `SettingsResetLogic.kt`. Test: manual steps 1–3. **Not device tested.**
- **B-916 "Reset all settings" covers every settings page.** Customize home included; followed sports, favourites,
  history, PINs, private categories, the DNS server and sign-ins stay. Markers: `resetOtherPages`, `resetSettings` in
  `SettingsReset.kt`, `SportAlerts.kt`, `DiscoverStore.kt`. Test: manual step 4. **Not device tested.**
- **B-917 "Reset all settings" keeps "Combine seasons".** Series ids do not change. Marker:
  `putBoolean("merge_seasons", merge)` in `Store.kt`. Test: manual step 5. **Not device tested.**

## Website

No page text changes. If a page describes the two reset buttons, check it at the next release (row for
`docs/WEBSITE.md`: "Reset buttons now cover all settings of the page / all settings pages").

## Manual test steps

1. General: switch off both trailer switches and "Keep screen awake while browsing", set device performance to "Weak
   device" and choose a DNS server. Press "Reset this page" twice. All rows show their defaults at once, without leaving
   the page; the cursor stays on the button; a start channel and the DNS server
   set before are still there.
2. Audio: set sound levelling to "Night mode", reset the page: it shows "Standard".
3. Live TV: switch on "Use my own guide first" and "Prefer guide logos" (and the Drive copy, if connected), reset: all off.
4. Hide and move rows in Customize home, change a Discover switch, a sports alert switch and "Wi-Fi only", then "Reset
   all settings": all are back to default. Favourites, history, followed leagues, PIN, DNS server and playlists are unchanged.
5. With "Combine seasons" on and a series favourite, run "Reset all settings": the switch stays on and the favourite is there.
