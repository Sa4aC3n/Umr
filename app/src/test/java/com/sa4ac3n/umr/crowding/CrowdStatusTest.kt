package com.sa4ac3n.umr.crowding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrowdStatusTest {
    @Test
    fun missingCrowdLevelIsAlwaysUnavailable() {
        val status = LiveStatus(
            locationId = "mataf_sahn",
            crowdLevel = null,
            statusKind = StatusKind.LIVE,
            sourceId = "test",
            sourceUrl = HARAMAIN_MATAF_SOURCE_URL,
            observedAtMillis = 1000L,
            fetchedAtMillis = 1000L,
            expiresAtMillis = 5000L
        )
        assertEquals(StatusKind.UNAVAILABLE, resolveEffectiveStatus(status, 2000L))
    }

    @Test
    fun liveWithoutObservationTimestampDowngradesToEstimated() {
        val status = LiveStatus(
            locationId = "mataf_sahn",
            crowdLevel = CrowdLevel.MODERATE,
            statusKind = StatusKind.LIVE,
            sourceId = "test",
            sourceUrl = HARAMAIN_MATAF_SOURCE_URL,
            observedAtMillis = null,
            fetchedAtMillis = 1000L,
            expiresAtMillis = 5000L
        )
        assertEquals(StatusKind.ESTIMATED, resolveEffectiveStatus(status, 2000L))
    }

    @Test
    fun expiredLiveDowngradesToCached() {
        val status = LiveStatus(
            locationId = "mataf_sahn",
            crowdLevel = CrowdLevel.HIGH,
            statusKind = StatusKind.LIVE,
            sourceId = "test",
            sourceUrl = HARAMAIN_MATAF_SOURCE_URL,
            observedAtMillis = 1000L,
            fetchedAtMillis = 1500L,
            expiresAtMillis = 5000L
        )
        assertEquals(StatusKind.LIVE, resolveEffectiveStatus(status, 4000L))
        assertEquals(StatusKind.CACHED, resolveEffectiveStatus(status, 6000L))
        assertTrue(isStatusStale(status, 6000L))
    }

    @Test
    fun defaultRepositoryIsHonestUnavailableAndScopedForMadinah() {
        val repo = UnavailableCrowdRepository()
        val makkah = repo.zonesFor(HaramSite.MAKKAH)
        assertEquals(7, makkah.size)
        makkah.forEach {
            assertNull(it.status.crowdLevel)
            assertEquals(StatusKind.UNAVAILABLE, it.status.statusKind)
        }

        val madinah = repo.zonesFor(HaramSite.MADINAH)
        assertEquals(1, madinah.size)
        assertEquals("madinah_salam_corridor", madinah.first().zone.id)
        assertEquals(StatusKind.UNAVAILABLE, madinah.first().status.statusKind)
    }
}
