# Foundation implementation status

**Updated:** 31 December 2026  
**Branch:** `main`  
**Scope:** Android foundation only. Hadith ingestion is explicitly deferred.

## Product implementation rule

MANASEK must present the user experience inside the app. The map, live player, crowd-level display, Quran reader, and ritual guidance are native app screens/components; they must not be designed as a directory of external links.

This does not waive third-party rights or create access to private feeds/APIs. External services may supply data or media only through documented, permitted interfaces. A source URL may be shown for attribution, provenance, or support, but it is not the primary user experience.

## Explicitly deferred

### Hadith content

- Do not import, scrape, bundle, cache permanently, or publish hadith text from Dorar in this phase.
- The preferred future source remains the Dorar Al-Sunni encyclopedia, subject to written permission for the specific use: selected records, permanent local storage, and redistribution in the app.
- Keep hadith data tables/models out of the initial shipped content. Generic source-review architecture may remain, but no hadith records or sample religious text are to be fabricated.
- Revisit only when the project owner reopens this decision and the permission terms are verified.

## Quran content

- Product requirement: include only the Quran passages/features needed by MANASEK and make approved content available offline.
- The King Saud University Ayat project is the preferred research/source candidate, not an automatic redistribution license.
- Before copying any text, audio, page images, fonts, or metadata into the APK/database, verify the exact license and redistribution conditions for each asset type, or obtain written permission.
- Preserve the canonical Arabic text exactly. No normalization, punctuation changes, automated correction, or translation substitution in the canonical text.
- The Quran content pipeline must record source, edition/revision, retrieval date, license, checksum, surah/ayah identifiers, and human verification status.
- Until permissions are settled, build the reader/data interfaces with empty repositories and no bundled Quran text.

## Live media

The app must provide an in-app player UI (Media3/ExoPlayer is the Android implementation candidate), not send users to another app as the normal playback path.

**Owner decision, 31 December 2026:** the app plays these HLS streams in its built-in player. This replaces the earlier restriction to technical testing only.

- Makkah Quran channel (primary): `http://m.live.net.sa:1935/live/quran/playlist.m3u8`
- Makkah Quran channel (backup): `https://cdn-globecast.akamaized.net/live/eds/saudi_quran/hls_roku/index.m3u8`
- Madinah Sunnah channel (primary): `http://m.live.net.sa:1935/live/sunnah/playlist.m3u8`
- Madinah Sunnah channel (backup): `https://cdn-globecast.akamaized.net/live/eds/saudi_sunnah/hls_roku/index.m3u8`

Implementation notes:

- No written permission for in-app playback is documented as of this date.
- Cleartext HTTP is allowed only for `m.live.net.sa`.
- The backup URL is tried when the primary fails. Playback starts only on user action.
- The streams have not yet been verified on a device.

## Haram crowd levels

- The product requirement is to show crowd levels inside MANASEK's own map/screen for Mataf and Mas'a, including supported floors/zones.
- UI states: low, moderate, high, very high, and unavailable; show observation time, fetch time, source, and freshness.
- Use LIVE only when the source provides verifiable current observations. Otherwise use ESTIMATED, CACHED, or UNAVAILABLE.
- No scraping, reverse engineering of private endpoints, or copying website map tiles/indicators.
- The official Haram portal is a candidate source. Direct data integration remains blocked until an official API, data feed, or written integration permission is obtained.
- Do not substitute an embedded webpage for the intended native crowd-map experience.

## Offline maps

- MapLibre remains the rendering candidate.
- The tile/data provider is a separate procurement and licensing decision.
- Select a provider only after verifying offline downloads, local storage, in-app redistribution, attribution, update policy, coverage of Makkah/Madinah/the holy sites, and commercial terms.
- Never bulk-download from the public OpenStreetMap tile servers.
- Build a provider abstraction and offline-pack lifecycle; do not ship real map tiles until a provider is approved.

## Foundation architecture

- Kotlin + Jetpack Compose + Material 3.
- Single Android app module initially; keep package boundaries clean and split Gradle modules when there is a real dependency boundary.
- Offline-first: Room/local files are the read source; network refresh is optional and never blocks access to already available local content.
- DataStore for preferences; WorkManager for deferrable sync only.
- UI must support Arabic RTL first and true LTR for translated locales.
- No mandatory account, no trip-data upload, and no unnecessary location/background permissions.
- No hadith content is part of the initial foundation deliverable.

## Definition of done for this foundation slice

1. CI can install the Android SDK (API 36 baseline) and run a debug build successfully.
2. App opens to a native Arabic RTL foundation screen.
3. Theme and reusable UI tokens are centralized.
4. Navigation skeleton and feature placeholders are internal app destinations.
5. Local persistence foundation is added only after CI is green and dependency versions are verified.
6. No unlicensed religious text or map data is bundled.
7. CI status and unresolved external permissions are documented honestly.

## Next slice: ritual counters

- Separate Tawaf and Sa'i counters (0 to 7) with undo, confirmed reset, optional vibration and Sa'i direction.
- Saved locally with Preferences DataStore. Room is deferred until structured trip data is added.
- Unit tests cover the counter rules; CI runs them on each build.
- Not yet tested on a device. Religious review of the on-screen explanations is pending.

## Packing list (first part of the journey stage)

- Built-in and custom items by category, quantity, four statuses and packed progress, saved locally.
- Not yet done: separate lists by traveller type, ihram restriction notes, flights, hotels, transfers, timeline and PDF export.
- Unit tests pass in CI; not yet tested on a device.

## Umrah guide

- Eleven steps with saved progress, in the rituals tab. Wording is summarized; no book text is bundled.
- References: Ibn Baz, "Sifat al-Umrah" booklet; Ibn Uthaymin, "Sifat al-Hajj wal-Umrah"; the owner's own step list.
- Pending: review by a qualified person, per-step page references, and checking the other supplied books.
