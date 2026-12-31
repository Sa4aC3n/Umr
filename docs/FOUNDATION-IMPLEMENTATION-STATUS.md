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

- Built-in and custom items by category, traveller profile filter (all, men, women, children, seniors), quantity, four statuses, remaining counter, general ihram reminder note, and packed progress, saved locally with DataStore.
- Unit tests pass; not yet tested on a device.

## Umrah guide

- Eleven steps with saved progress, in the rituals tab. Wording is summarized; no book text is bundled.
- References: Ibn Baz, "Sifat al-Umrah" booklet; Ibn Uthaymin, "Sifat al-Hajj wal-Umrah"; the owner's own step list.
- Pending: review by a qualified person, per-step page references, and checking the other supplied books.

## Offline trip planner, timeline and PDF export (Room)

- Added Room (`2.8.5` with KSP `2.3.16`) for structured offline trip persistence (`trips`, `flight_segments`, `stays`, `transfers`) with foreign keys, cascading deletes, `exportSchema = true`, committed v1 schema JSON under `app/schemas/`, and explicit `ALL_MIGRATIONS` hook (no destructive fallback).
- Supports multiple trips (Umrah, Hajj, Ziyarah, Combined), Makkah-first / Madinah-first arrival order, active trip switching, archiving, flight segments (with miqat/flight disclaimer), hotel stays, transfers, and a chronological Timeline.
- Offline A4 PDF itinerary generation via Android `PdfDocument` and manual sharing through `FileProvider` + Android Sharesheet (no account, no cloud upload).
- Home screen now displays active trip status ("What should I do now?" / next timeline event) and local offline progress for guide, packing, and counters.
- Unit tests cover chronological sorting, next-event resolution, date parsing, and Room schema export guard; not yet tested on a device.

## Native Haram crowd status & offline map foundation

- Replaced the Maps placeholder with an in-app dual-tab screen:
  - **Haram crowd status:** native cards for Al-Masjid al-Haram (Mataf & Mas'a zones) and Al-Masjid an-Nabawi (explicitly scoped to Al-Salam Corridor only, never generalized to the entire mosque), showing symbol + text badges, freshness rules (`LIVE / ESTIMATED / CACHED / UNAVAILABLE`), observation/fetch timestamps, and official source attribution. Reports `UNAVAILABLE` honestly until an approved official API/feed is integrated (no scraping or invented crowd levels).
  - **Map & offline packs foundation:** provider abstraction (`OfflineMapPackRepository`) with `PROVIDER_PENDING` pack lifecycle (MapLibre candidate; no bundled tiles and no OSM bulk download) plus curated offline reference landmarks for Makkah, the Holy Sites, and Madinah.
- Unit tests verify freshness downgrades (missing timestamp, stale expiry, missing level) and Madinah scope guard; not yet tested on a device.

## Official agencies directory, Prayer & Qibla, and More hub

- Replaced the More placeholder with a structured hub linking Trips, Packing, Official Help, Prayer & Qibla, Religious Library governance status, and Settings/Privacy/Sources.
- **Official agencies directory (offline):** contacts and official sites taken from `docs/REQUIREMENTS.md` §3.9 (including PRH Answering the Questioners `8001222100`, `8001222400`, `8001111935`), category filter, search, `ACTION_DIAL` / copy / open-site actions, and toll-free outside-KSA notice. **Pending:** live dial/URL verification of each agency entry before public release.
- **Prayer times & Qibla (offline):** pure astronomical calculator using dynamic IANA timezones (automatic DST for Cairo, London, etc.), regional default calculation methods (Umm al-Qura with automatic/toggleable +120 min Ramadan Isha for KSA, Egyptian General Authority of Survey for Cairo, Muslim World League for London/Istanbul with high-latitude summer fallback, and SE Asia for Jakarta/Kuala Lumpur), Standard & Hanafi Asr, spherical Qibla bearing & distance, and device compass sensor dial with calibration disclaimer (zero extra permissions).
- **CI APK artifact:** `.github/workflows/android-build.yml` uploads `app-debug.apk` as `manasek-debug-apk` on every build for direct testing on a physical Android phone.
- **Religious library governance & accessibility settings:** transparent status screen confirming Quran (awaiting KSU Ayat / licensed asset approval) and Hadith (explicitly deferred pending Dorar written API permission) with zero unlicensed text bundled; DataStore-backed font scaling (`1.0x`, `1.15x`, `1.3x`) and high-contrast mode.
- Unit tests cover official directory integrity/filtering, DST/regional prayer methods, Ramadan Isha rule, and Qibla calculations; not yet tested on a device.
