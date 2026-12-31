package com.sa4ac3n.umr.crowding

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R

enum class HaramSite { MAKKAH, MADINAH }

enum class CrowdLevel { LOW, MODERATE, HIGH, VERY_HIGH }

enum class StatusKind { LIVE, ESTIMATED, CACHED, UNAVAILABLE }

data class CrowdZone(
    val id: String,
    val site: HaramSite,
    @StringRes val nameRes: Int,
    @StringRes val scopeNoteRes: Int? = null
)

data class LiveStatus(
    val locationId: String,
    val crowdLevel: CrowdLevel?,
    val statusKind: StatusKind,
    val sourceId: String,
    val sourceUrl: String,
    val observedAtMillis: Long? = null,
    val fetchedAtMillis: Long? = null,
    val expiresAtMillis: Long? = null
)

/**
 * Evaluates the effective freshness status according to project provenance rules:
 * - Never report LIVE without a verifiable observation timestamp.
 * - Never report expired/stale observations as LIVE.
 * - Missing level is always UNAVAILABLE.
 */
fun resolveEffectiveStatus(status: LiveStatus, nowMillis: Long): StatusKind {
    if (status.crowdLevel == null || status.statusKind == StatusKind.UNAVAILABLE) {
        return StatusKind.UNAVAILABLE
    }
    if (status.statusKind == StatusKind.LIVE && status.observedAtMillis == null) {
        return StatusKind.ESTIMATED
    }
    if (isStatusStale(status, nowMillis) && status.statusKind == StatusKind.LIVE) {
        return StatusKind.CACHED
    }
    return status.statusKind
}

fun isStatusStale(status: LiveStatus, nowMillis: Long): Boolean {
    val expires = status.expiresAtMillis ?: return false
    return nowMillis > expires
}

data class ZoneCrowdSnapshot(
    val zone: CrowdZone,
    val status: LiveStatus
)

interface CrowdRepository {
    fun zonesFor(site: HaramSite): List<ZoneCrowdSnapshot>
}

const val HARAMAIN_MATAF_SOURCE_URL = "https://alharamain.gov.sa/public/?module=mataf_say_ar"
const val HARAMAIN_SALAM_SOURCE_URL =
    "https://alharamain.gov.sa/public/?module=salam_to_the_messenger_of_Allah_ar"

/**
 * Default repository used until an official, permitted API/data feed is approved.
 * Reports UNAVAILABLE honestly without scraping or fabricating crowd levels.
 */
class UnavailableCrowdRepository : CrowdRepository {
    private val makkahZones = listOf(
        CrowdZone("mataf_sahn", HaramSite.MAKKAH, R.string.zone_mataf_sahn),
        CrowdZone("mataf_ground", HaramSite.MAKKAH, R.string.zone_mataf_ground),
        CrowdZone("mataf_first", HaramSite.MAKKAH, R.string.zone_mataf_first),
        CrowdZone("mataf_roof", HaramSite.MAKKAH, R.string.zone_mataf_roof),
        CrowdZone("masa_ground", HaramSite.MAKKAH, R.string.zone_masa_ground),
        CrowdZone("masa_first", HaramSite.MAKKAH, R.string.zone_masa_first),
        CrowdZone("masa_roof", HaramSite.MAKKAH, R.string.zone_masa_roof)
    )

    // Official Madinah service covers Al-Salam Corridor only, never the entire Prophet's Mosque.
    private val madinahZones = listOf(
        CrowdZone(
            id = "madinah_salam_corridor",
            site = HaramSite.MADINAH,
            nameRes = R.string.zone_madinah_salam,
            scopeNoteRes = R.string.crowd_madinah_scope_note
        )
    )

    override fun zonesFor(site: HaramSite): List<ZoneCrowdSnapshot> {
        val zones = if (site == HaramSite.MAKKAH) makkahZones else madinahZones
        val url = if (site == HaramSite.MAKKAH) HARAMAIN_MATAF_SOURCE_URL else HARAMAIN_SALAM_SOURCE_URL
        val sourceId = if (site == HaramSite.MAKKAH) "alharamain_mataf_say" else "alharamain_salam_corridor"
        return zones.map { zone ->
            ZoneCrowdSnapshot(
                zone = zone,
                status = LiveStatus(
                    locationId = zone.id,
                    crowdLevel = null,
                    statusKind = StatusKind.UNAVAILABLE,
                    sourceId = sourceId,
                    sourceUrl = url
                )
            )
        }
    }
}
