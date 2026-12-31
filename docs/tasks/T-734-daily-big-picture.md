# T-734: The big picture shows other titles every day

Status: implemented, **not device tested**. Reported by the maintainer and several users: the slideshow on Home had shown
"Resident Evil" for 7 to 8 weeks.

## Cause

The big picture took the first 8 trending titles and showed the first 6 with a picture, starting with the first. The trending list
is stored as a set of names without TMDB's rank, and its titles come in the order of the playlist. So the trending film that stands
first in the playlist was always the first picture, for as long as TMDB listed its name. The match is by name only: an older film
with the same name as a trending one counts too. Titles whose info was already stored were also preferred, which kept the same
ones in place.

## Change

- `HeroPickLogic`: the order of the candidates depends on the title id and the local day. Used for Home, Movies, Series and hubs.
- The day's trending titles without stored info are looked up (at most 8) in a pause without key presses.
- The home snapshot also holds the trending titles of the next 3 days, so the picture does not change after a start.
- The titles shown are kept only during the same day.

## Affected files

`HeroPickLogic.kt` (new), `HomeSnapshotLogic.kt`, `HomeScreen.kt`, `HeroPickLogicTest.kt` (new), `HomeSnapshotLogicTest.kt`.

## Risks and limits

- After more than 3 days without a start, the picture can change once when the full list is there.
- With only a few trending titles in the playlist the titles repeat; their order still changes.
- Not changed: "Top 10 today" is also in playlist order, not in TMDB's order. A match by name only can still pick an older film.
- The snapshot file format is unchanged. Website: no page affected.

## Test steps

1. Start the app, note the first picture and the titles of the slideshow. Restart: the same titles.
2. Set the device date one day ahead (or wait a day) and start the app: other titles, another first picture.
3. Start again on that day and watch for 5 s: the picture does not change before the slideshow moves on.
4. Movies, Series and a hub: each shows its own titles, also different from the day before.
5. Without a TMDB key (Xtream): the big picture still appears.
6. Leave the app open on Home over midnight: other titles after some minutes, the cursor stays where it was.
