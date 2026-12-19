# T-282 – ANR 07 (`CastUi` under `HomeParts.ChannelNowCard`): investigation only

## Goal

Find out whether `ChannelNowCard` or `CastUi` runs anything whose cost grows with the size of the playlist (ANR 07, stack obfuscated). If yes, move it to the background as in T-277; if not, leave it open with the reason. No change on suspicion.

## Changes

None. Investigation of the code on `claude/vesper-refactor`:

- `HomeParts.kt`, `ChannelNowCard(item, …)`: works on one channel only. `Epg.now(item)` runs in `produceState` and moves its work to `Dispatchers.Default` (`Epg.kt`, `now` → `nowFresh`); `Epg.current(epg)` reads at most 8 entries; `LiveStills.model(ctx, item)` is one map look-up (the stills folder is read once in the background by `LiveStills.init`); `Library.isFav(item.id)` is a set look-up; `billboardFocus`, `favKeys`, `tapOrHold`, `trackFocus` are modifiers without list work. Nothing depends on the number of channels.
- `CastUi.kt` holds `PersonCard`, `CastRow`, `SimilarRow`, `PersonScreen` and its tabs; none of them is used by `ChannelNowCard`. The frame name `CastUi` under `ChannelNowCard` is most likely an artefact of the R8-obfuscated stack (classes merged or renamed); without `mapping.txt` of that build (`d1cb9136…` or `c98460e8…`) the real frame is unknown.
- `ChannelNowRow` (the row that holds the cards) passes a list of at most 20–40 channels (`HomeScreen.kt`, `favLiveHome + histHome …` or `live.take(40)`).

Conclusion: no work that grows with the list was found in `ChannelNowCard` or `CastUi`. Plausible other causes (not confirmed): the main thread was busy with one of the passes fixed in T-277 to T-281 at the moment the card was drawn, or garbage collection under memory pressure with a 540 MB list (T-232 recorded 275 of 299 MB heap). Left open.

## Not changed

Everything.

## Acceptance criteria

1. Investigation written down with the reason (this file).
2. No code change.

## Risks

ANR 07 may come back. Next step: the trace of ANR 07 deobfuscated with the matching `mapping.txt`.

## Documentation

This file, WORK_STATE.

## Test results

Not applicable (no change).

## Status

Open: needs the deobfuscated trace.
