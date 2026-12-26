# T-366 – Quick menu on title cards in the full catalogs (issue #333)

## Goal

The long-press menu of T-351 (favorite, my list, seen) worked on Home only. The reporter asks for it in the full catalogs ("All movies", series, channels).

## Affected files

- `BrowseScreen.kt`: `quick = true` on the landscape card, the poster card of the grid and the poster card of the cinema view.
- `CategoriesScreen.kt`: `quick = true` on the poster cards of the preview grid.
- `docs/BEHAVIOUR-REGISTER.md` (B-415), `CHANGELOG.md`.

## Acceptance criteria

Menu key or long OK on a title card in these lists opens the quick menu; a short OK opens the title; Home unchanged.

## Risks

Long OK in a list did open the title before. Live channel cards are not changed (they keep the favorite toggle of B-227).

## Test results

`behaviour-check.sh` see report. Not run: Gradle, JVM tests, device tests (**not device tested**).

## Status

Implemented, waiting for a device test.
