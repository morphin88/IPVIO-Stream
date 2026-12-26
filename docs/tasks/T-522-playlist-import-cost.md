# T-522 – Plan (P7, P15): playlist import

**Status: plan only, nothing implemented. Needs a measurement first, then the maintainer's approval** (IPTV core, database).

## Problem (audit; only partly checked)
- Xtream answers are turned from JSON into M3U text and parsed again.
- The rank pass of the database writes every row once more (`CatalogWriter.writeRanks`; by its own comment already ordered so
  that every page is written once).
- `PlaylistStore.fetchOrder` loads the three category lists that the Xtream loader also loads (checked).

## First step: measurement by the maintainer (T-342d)
Add the playlist with the **bench** build and send the `StartPerf` and Diagnostics lines. The known 266 s came from the debug
build and say nothing about the release.

## Then, in the order of the numbers
1. Reuse the category answers instead of `fetchOrder` loading them again (small; order of categories must stay the same).
2. Parse Xtream answers directly into items (larger; needs comparison tests over real-shaped data).
3. Ranks: only if the measurement shows it; a change of the database format would need its own approval.

## Question to the maintainer
Please run T-342d. Approve step 1 afterwards?
