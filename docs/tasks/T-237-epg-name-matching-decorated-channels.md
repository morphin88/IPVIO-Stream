# T-237 – Channel names with decoration do not find their guide channel (Sports Hub: games without a broadcaster)

## Goal
The maintainer reports (12 Dec 2026): in the Sports Hub many live games cannot be linked to their broadcaster channel. Playlist names carry decoration, for example "DAZN 1 ᴴᴰ", "DAZN 1 (DE)", "DAZN 1 | DE", "⚽ DE: DAZN 1". Make such names reach the same comparison key as the plain guide name "DAZN 1".

## Status
**Implemented (12 Dec 2026).** The maintainer answered "do whatever it takes" and has no failing channel names, so the rules follow the four examples in the report. Steps 1 and 2 below are done; the alias table is **not** started (see "Alias table"). Not device tested.

## Analysis (code reading only, not run, not device tested)
- Games find a channel through the guide programmes of the channels (`SportWatch.resolve`, `SportData.channelsFor` / `matchesAt`, register B-040). A channel without a guide programme can never match a game by programme text, so the root cause sits one step earlier: the channel gets no guide data.
- Channel to guide matching is `EpgMatchLogic.match` with `normName` (`EpgMatchLogic.kt`). Used by `Epg.kt` (lines 193, 432) and `EpgOverrideLogic.kt` (search, lines 102 to 109). It is only tried when the exact tvg-id is missing from the guide (`tvgId == null`, or a tvg-id not in the guide).
- What `normName` does today: drops one leading language tag (`LEAD` + `LangTagLogic.detect`), lower case, accent folding with NFD, "&" to "and", TECH words (`hd`, `fhd`, `4k`, ...), then removes every character that is not a letter, digit or "+".
- Expected keys today (from reading the regexes, **unverified**, kotlinc is not installed here):

| Playlist name | Key today | Guide "DAZN 1" | Match |
|---|---|---|---|
| `DAZN 1 ᴴᴰ` | `dazn1ᴴᴰ` (U+1D34 and U+1D30 are letters; NFD does not fold them, NFKD would) | `dazn1` | no |
| `DAZN 1 (DE)` | `dazn1de` | `dazn1` | no |
| `DAZN 1 \| DE` | `dazn1de` | `dazn1` | no |
| `⚽ DE: DAZN 1` | `^\W*` skips the emoji, `DE:` is a language tag → `dazn1` | `dazn1` | **probably yes already** |

- Sport channel detection (`SportLogic.isSportChannel`) already recognises DAZN; it is not the problem.

## Proposed change (needs approval, CLAUDE.md sections 5 and 6)
Only in `EpgMatchLogic.normName`, in this order, each step with a reason:
1. Fold compatibility characters with NFKD instead of NFD (superscript and modifier letters ᴴᴰ, ᵁᴴᴰ, fullwidth letters, ligatures become plain letters; the existing TECH regex then removes `hd`). Reason: one call replaces a growing symbol list.
2. Remove a trailing country or language tag in brackets or after a bar: `(DE)`, `[DE]`, `| DE`, `- DE`, only when `LangTagLogic.detect` accepts the tag (same guard as the leading tag, so "DAZN | Extra" or "Sport (1)" stay untouched).
3. No change to the leading-tag logic.

Guard rails already in `match`: a name that several guide channels share is only taken when the guide ID's country fits the channel language; otherwise no programme (better none than a wrong one). The change keeps this. New collisions are possible when two different channels differ only by such a tag (for example "DAZN 1 (DE)" and "DAZN 1 (AT)"): they fall to the country check, which then decides by guide ID country. To be checked with the maintainer's real examples.

## Affected files
- `app/src/main/java/com/ipvio/stream/EpgMatchLogic.kt` (`normName` only).
- `app/src/test/java/com/ipvio/stream/EpgMatchLogicTest.kt` (new cases, English names).
- `docs/TESTING.md`, `docs/IPTV.md` (matching rules), `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (new entry), this file, `docs/tasks/WORK_STATE.md`.
- Not touched: `Epg.kt`, `SportWatch.kt`, `SportData.kt`, `SportLogic.kt`, SharedPreferences, stored files, backup keys, UI strings.

## Risks
- Protected IPTV and EPG core; affects every channel without a usable tvg-id, for every user: a channel can get a programme it did not have (intended) or, by a new name collision, a different guide channel (to be tested with real lists).
- Cached matches: check whether `EpgCacheLogic` keeps a match result keyed on names. If so, the cache signature must change so old results are re-matched (unverified, to be read before implementing).
- Name search in `EpgOverrideLogic` uses `normName` too; its results change slightly (more hits). Acceptable, but listed.
- NFKD changes the key of names with compatibility characters only; plain names keep their key.

## Test cases (JVM, `EpgMatchLogicTest`, to write after approval)
1. `DAZN 1 ᴴᴰ` equals `DAZN 1`.
2. `DAZN 1 (DE)`, `DAZN 1 [DE]`, `DAZN 1 | DE`, `DAZN 1 - DE` equal `DAZN 1`.
3. `⚽ DE: DAZN 1` equals `DAZN 1` (characterisation, probably already true).
4. Name with a non-language tail stays distinct: `DAZN | Extra`, `Sport (1)`, `Eurosport 2` is not `Eurosport`.
5. `Sky Sport 1 UHD` and `Sky Sport 1 ᵁᴴᴰ` equal each other, not `Sky Sport 2`.
6. `match()`: two guide channels `dazn1.de` and `dazn1.at` with the same name; `DAZN 1 (DE)` with language `de` picks `dazn1.de`; with no language, no match.
7. Existing four tests unchanged.

## Decision (12 Dec 2026)
The maintainer decided to leave iptv-org out: no alias table from its data, no download, no bundling. Reasons: licence unverified, no failing examples to justify it, and it would not help games whose programme text names no teams. Reopen only with a concrete failing channel (exact playlist name and guide name); the first step then would be a small hand-written sports alias list, not iptv-org data.

## Alias table idea (plan only, not started, decided against)
A table from iptv-org/api `channels.json` (fields `id`, `name`, `alt_names`, `country`) could map alternative names to one key, for channels whose guide name differs from the playlist name beyond decoration ("DAZN 1" vs "DAZN Eins"). Open points:
- Licence of that data: **unverified**. `iptv-org.github.io` is not reachable from this environment, so nothing was downloaded.
- Bundling adds size and an update path: needs approval (section 6). Streams data is excluded by an earlier decision and is not part of this.
- Alternative without new data: a small hand-written alias list for sports broadcasters only (DAZN, Sky Sport, Eurosport, Canal+ ...). Smaller, no licence question; recommended as the first step if step 1 and 2 above are not enough.
Recommendation: do the normName change first, measure with the maintainer's examples, decide on aliases afterwards.

## Questions to the maintainer
1. 3 to 5 exact failing channel names from the playlist (the group title, tvg-id if shown in the channel info, and the name the guide uses for that channel).
2. Approval to change `normName` as above.
3. Approval of the alias-table approach, and whether a hand-written sports alias list is enough.

## Implemented
- `EpgMatchLogic.normName`: `foldDecorative` folds only the Unicode blocks of modifier letters (U+1D2C to U+1D6A, U+1D78 to U+1DBF), superscripts and subscripts (U+2070 to U+209F) and fullwidth forms with NFKD. A full NFKD was rejected: it turns "™" into "tm" and changes other symbols. `stripTrailingTag` removes one trailing "(xx)", "[xx]", "| xx" or "- xx" when `LangTagLogic.detect` knows the tag and a name is left; "IT", "US", "AT" after a dash stay in the name (as in `LangTagLogic`).
- `EpgMatchLogic.RULES` (new, 2) is mixed into `EpgCacheLogic.channelSig`. Reason: the stored guide is keyed on the channel set only, so without it a stored guide would keep the old matches until it expires. The effect is one reload of the guide after the update, no data loss.
- Characterisation before the change (kotlinc run): "DAZN 1 ᴴᴰ" gave `dazn1ᴴᴰ`, "(DE)", "| DE", "[DE]", "- DE" gave `dazn1de`; "⚽ DE: DAZN 1" already gave `dazn1`.
- Tests: six new cases in `EpgMatchLogicTest`. Docs: register B-255, TESTING T78, CHANGELOG.

## Checks run
- Compiled with kotlinc 2.0.21 (compiler downloaded to the scratchpad, not added to the repository) against the real sources `EpgMatchLogic`, `LangTagLogic`, `ParseFastLogic`, `EpgCacheLogic`, `EpgOverrideLogic`, `CatchupLogic` plus a scratch stub for `Kind` and `ParentalLogic`. JUnit 4.13.2: `EpgMatchLogicTest` 11/11, `EpgCacheLogicTest` 14/14, `EpgOverrideLogicTest` 14/14 passed.
- `behaviour-check.sh`: 514 markers, 0 missing (517 markers after the new register entry).
- Not run: Gradle, device. CI on the branch is the first Gradle run.

## Checks planned in the first draft (kept for the record)
- First draft: none. The key table above was later confirmed by the kotlinc run (see "Implemented").
- `behaviour-check.sh` not run (no code change). Register entries touched once implemented: B-040 (games find their channel), the EPG matching entry from T-067 (to be looked up), plus a new entry.
