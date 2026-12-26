# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Two situations count equally: the TV with a remote, and the phone (with tablets in between) by touch. General Android and Material conventions do not cover TV use, so they never decide the TV layout; the TV layout is never shrunk to make the phone layout.

On the TV: people with their own IPTV playlist (Xtream Codes login, M3U address or file, Stalker portal) who watch on Android TV, Google TV or Fire TV with the TV remote, from the sofa at about 3 m. The job: find a channel, movie or series quickly and watch it, with the remote only.

On phone and tablet: the same people use the full app by touch, in portrait and landscape. The phone also serves as remote and as input for adding playlists on the TV. A family member with limited tech skills uses the Simple mode (big channel numbers and names); one person usually sets the app up for the others.

## Product Purpose

IPVIO Stream is a free, open-source (GPL-3.0) IPTV player. It plays playlists the user adds. It provides no content of its own. Success is a person who adds a playlist once and then watches daily, with the remote or by touch, without help.

## Positioning

Three things together, in this order of weight:
1. Free and open, and it stays free: no ads, no subscription, no paid unlock, no service that would cost running money.
2. Built for the TV remote and for touch: each has its own finished layout. On the TV that means focus, 3 m reading distance and remote-only use.
3. The user's own data: favourites and history sync through the user's own Google Drive, with no account or server of ours.

## Operating Context

Living room, TV at about 3 m, remote with D-pad and OK. Often a weak device (Fire TV stick). Playlists can be very large (a 562 MB list exists). Setup is slow with a remote, so adding a playlist offers the phone first (QR code, local network). The app is in active use; existing users must keep their settings and data.

## Capabilities and Constraints

- Live TV with TV guide, catch-up, rewind, recording; movies and series; sports hub; profiles with parental PIN; backup and transfer; Google Drive sync; phone as remote. See `docs/FEATURES.md`.
- Android 7.0 (API 24) or newer. Stack: Kotlin, Jetpack Compose without material3, Media3/ExoPlayer. Material 3 components are not used. The visual authority is `docs/DESIGN.md`. Platform rules that still apply: 48 dp touch targets, sp units, system Back always works.
- The app never ships channels, playlists, films or series.
- Protected areas (player, IPTV core, stored names and keys, UI string keys) change only with an approved plan (CLAUDE.md section 5).
- Size classes TV, tablet, phone exist since T-140; the tablet and phone still show the TV layout with touch adjustments, landscape by default. Own layouts are part of the redesign.
- The UI text key is German, the English column is the visible English text (dictionaries); repository text is English.

## Brand Commitments

Name "IPVIO Stream". The redesign is done and is the standard of the app; `docs/DESIGN.md` is the binding reference for every new or changed element.

## Evidence on Hand

- `docs/screenshots/` (home screen screenshot), `docs/FEATURES.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/redesign/INVENTORY.md`.
- No user research, no usage analytics. Device tests are done by the maintainer on a Fire TV, a tablet and a phone; most recent changes are not yet device tested.

## Product Principles

1. Every function works with D-pad and OK alone on the TV, and by touch alone on phone and tablet.
2. Readable from 3 m on the TV: text at least 15 sp, enough contrast on every accent colour, text size stays adjustable.
3. User data is never lost by a design or code change.
4. Free means free: nothing that needs a paid service, an ad or an account of ours.
5. Show the player, not content: the app never presents itself as a source of channels or films.

## Accessibility & Inclusion

- Readable from 3 m (minimum 15 sp for small text, adjustable text and display size, contrast also on dark accent colours).
- Fully usable with the remote only on the TV, and without a remote on phone and tablet.
- Simple mode for people with limited tech skills.
- Touch targets of at least 48 dp on tablet and phone.
- Not yet checked: screen reader support (TalkBack) on TV. Marked unknown.
