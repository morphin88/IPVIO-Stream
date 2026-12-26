# T-544 Own DNS server: the A answer survives a failed AAAA question

Finding S4-12 (`docs/audit/stage-4-sources.md`).

## Goal
A DNS server set in the settings that answers for IPv4 (A) but does not reply for IPv6 (AAAA) is used, and not every new name waits for the
time-out.

## Cause (from the code, reproduced with a local server)
`AppDns.query` asked for A and then for AAAA. A time-out of the second question left the function as an exception, so the A answer already
received was thrown away. The next server was asked in the same way, at the end the system DNS. Nothing was remembered: up to 3 s per server for
every new name, and the chosen server had no effect.

## Change
- New `DnsQueryLogic` (no Android imports): the two questions of a lookup, taken out of `AppDns`.
- A answered, AAAA without a reply: the A answer is used. The AAAA question to this server is then left out for 5 minutes, and an answer without
  the IPv6 half is kept for 5 minutes at most, so IPv6 comes back soon.
- A name without an IPv4 address is asked for IPv6 during these 5 minutes too.
- Another DNS setting clears the memory. It is held in memory only.

Unchanged: both answers arrive (IPv4 first, then IPv6, the shorter time counts); a reply without IPv6 addresses is no failure; a server that does not
reply to A costs one time-out and the next server is asked; the system DNS at the end; requests, time-outs, texts, stored keys, logs (none here).

## Affected files
`DnsQueryLogic.kt` (new), `AppDns.kt`, `DnsQueryLogicTest.kt` (new). `DnsLogic.kt` needed no change.

## Acceptance criteria
Steps of B-824 pass.

## Risks
- One lost AAAA packet is enough for the pause: for up to 5 minutes the app uses only IPv4 for new names that have an IPv4 address. On a network
  that has IPv6 only and no translation for IPv4 addresses, these names would not be reachable for that time; before, the next server or the
  system DNS was asked.
- "Test DNS" shows "OK" for a server that answers only A; before it showed "No answer". The text itself is unchanged.

## Not done
- A server that does not reply at all is still asked for every new name (3 s per server, then the system DNS), as before.
- The first name after each pause waits up to 3 s again; several names at the same moment wait at the same time.

## Test results
- The real `AppDns` against a local UDP server on port 53 that answers A and ignores AAAA, three new names (throwaway test, needs root, not
  committed). Before: 3,032, 3,005 and 3,005 ms, all three answers lost. With the change: 3,027, 0 and 0 ms, all three with the server's address.
- `DnsQueryLogicTest`: 11 tests.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,017 tests (11 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,888 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device, a DNS server over HTTPS, a real network with this fault.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Own DNS server: a server that answers for IPv4 but not for IPv6 is now used. Before, its answer was thrown away and every new address waited up to 3 seconds per server (T-544, B-824). Tested against a local server, not on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-824 The own DNS server is used when it answers only for IPv4 (T-544)

- Expected: with an own DNS server set, its IPv4 answer counts even when it does not reply to the IPv6 question. That question is then left out for 5 minutes for this server, so only one wait of up to 3 s remains instead of one for every new address. When both answers arrive, IPv4 addresses come first, then IPv6. A server that does not reply at all: the next server, then the DNS of the device.
- Marker: `ask(server, host, DnsLogic.TYPE_AAAA).also { pause.remove(server) }` in `app/src/main/java/com/ipvio/stream/DnsQueryLogic.kt`
- Marker: `DnsLogic.Answer(a.addresses + aaaa.addresses, minOf(a.ttlSec, aaaa.ttlSec))` in `app/src/main/java/com/ipvio/stream/DnsQueryLogic.kt`
- Marker: `try { questions.query(s, hostname) }` in `app/src/main/java/com/ipvio/stream/AppDns.kt`
- Marker: `return Dns.SYSTEM.lookup(hostname)   // the chosen server did not answer` in `app/src/main/java/com/ipvio/stream/AppDns.kt`
- Test steps (**not device tested**): 1. Settings > General, "DNS server": pick "Cloudflare (1.1.1.1)", press "Test DNS": "OK" with an address; load a playlist and open a detail page: everything loads as before. 2. Enter an own address that is no DNS server (for example an unused address of the home network): "Test DNS" shows no answer, the playlist still loads through the DNS of the device. 3. If a router or DNS server that ignores IPv6 questions is at hand: set it, "Test DNS" shows "OK", and pages load without a pause of 3 s for each new service.

### docs/TESTING.md
| T424 | Own DNS server that answers only for IPv4 (T-544): `DnsQueryLogicTest` (11: order and time with both answers, A kept when AAAA times out, one wait for 20 names, IPv6 back after the pause, one server only, new setting, clock set back, reply without IPv6, name with IPv6 only, no answer, unreachable server left at once) | exists; run with Gradle in the cloud session; not device tested, steps in B-824 |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-544 (B-824, TESTING T424): the own DNS server's IPv4 answer is kept when the IPv6 question gets no reply; that question then pauses for 5 minutes. Open: device test. A server that does not reply at all still costs up to 3 s per new address, as before.

## Status
Done in code, not device tested.
