# T-657: relay script addresses (`proxy.php?src=….m3u8`) play as HLS

## Goal
Reported for 1.6: channels of `https://iptv-org.github.io/iptv/languages/ron.m3u` do not play.

## Cause found (by reading the code, not reproduced on a device)
Media3 reads the stream format from the path of the address. `proxy5.php?src=https://…/x.m3u8` has the path `proxy5.php`, so it
was opened as a plain media file. This is not new in 1.6 as far as the call is concerned (`MediaItem.fromUri` before as well).
The list has 24 `proxy5.php` entries: 21 end in `.m3u8` and are covered; 3 end in `.htm` and are not, nor is one address ending in `/manifest`.
The stream servers could not be reached from the build machine (network policy), so what they answer is **unverified**.
Which channels the reporter means is not known.

## Affected files
`HlsLogic.kt`, `PlayerStream.kt`, `HlsLogicTest.kt`. `HlsLogic.isHls` is also used by downloads and the live edge offset.

## Acceptance criteria
Relay script addresses with a `.m3u8` parameter are opened as HLS; other addresses unchanged.

## Risks
A `.php` address with an `.m3u8` parameter that returns something else than HLS would now fail.

## Documentation
CHANGELOG, B-986, TESTING T536. Website: no page affected.

## Test results
See WORK_STATE. Device steps: B-986.

## Status
Implemented, not device tested.
