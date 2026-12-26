# T-536 – The genre detection card no longer covers the buttons of Discover

## Goal

While genres are detected, the card at the top right lies over "Discover settings" and the profile button. Home, the lists and Live TV keep room for it (T-217); Discover has its own header and did not.

## Changes

- `DiscoverScreen.kt`: the header buttons keep the same room as the page header (`HeaderRoomLogic`) while the card shows.

## Not changed

The card itself, the other pages, the look of Discover without the card.

## Acceptance criteria

1. While the card shows, all buttons of the Discover header are visible.
2. Without the card the header looks as before.

## Risks

- On a narrow window the buttons come closer to the title; checked on TV size only.

## Documentation

CHANGELOG, B-818, T495.

## Test results

See the pull request.

## Status

Done, waits for the maintainer (visible change).
