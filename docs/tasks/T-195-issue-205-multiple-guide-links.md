# T-195 – "Ability to add multiple channel guide links" (issue #205): already implemented, not released

## The issue
One line: "Ability to add multiple channel guide links". No version, no comments, no further detail.

## Code (checked on `dev`)
Done by T-153 (own TV guide), same feature as #103/#246 (T-187, T-188):
- Settings > Live TV takes **several own XMLTV addresses**, separated by a space (hint "Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen." in `SettingsHub.kt`; split and order in `EpgOverrideLogic.splitUrls` / `orderUrls`; a comma stays part of an address).
- The own guides fill the gaps of the playlist's guide, or come first with the switch "Use my own TV guide first".
- Hold OK on a channel > "Choose TV guide …" ties a channel to any guide channel of all loaded files (the picker shows the source host since T-188).
- First commit of this code: `b8eebfb`. **It is in no release tag yet** (checked with `git tag --contains`): it is in the Unreleased part of the CHANGELOG. So the reporter cannot have it yet.
- Not device tested (see T-153).

## Gap worth knowing
Several addresses are typed into one field, separated by a space. There is no list with one row per address and an add button. Whether that is clear enough for the reporter is **unknown**; it is a UI decision (new texts, translations), not done.

## Draft reply (not posted)
"This is in the next version: Settings > Live TV > own TV guide takes several XMLTV addresses, separated by a space. The playlist's guide stays first unless you switch on 'Use my own TV guide first', and you can tie single channels to any guide channel (hold OK on a channel > Choose TV guide). Please try it when it is out and tell us if the field for several addresses is clear enough."

## Result
No code changed. #205 stays open until the release and the reporter's answer.

## Documentation
`CHANGELOG.md` (one internal line), this file.
