# T-166 – Phone Remote tab layout

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Approved by the maintainer after a mockup.

## Change
`RemoteLogic.kt` (page only): the now-playing card moves below the colour keys and replaces the "Playback" heading, so the skip buttons sit under the title; round colour keys (52 px) with the press label and "Halten: <function>" (dash if none), "+" when no press function. Quick buttons unchanged and no icons. No route, api name or storage change.

## Tests
Page script only; manual steps in B-176. No new JVM test (markup).
