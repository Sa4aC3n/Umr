package com.sa4ac3n.umr.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalculatorTest {
    @Test
    fun makkahWinterPrayerTimesAreOrderedAndUse90MinIshaOutsideRamadan() {
        val makkah = presetPrayerCities.first { it.id == "makkah" }
        val times = PrayerCalculator.calculateForCity(makkah, 2026, 12, 31)

        assertEquals(CalculationMethod.UMM_AL_QURA, times.method)
        assertEquals(3.0, times.utcOffsetHours, 0.001)
        assertFalse(times.isRamadanRuleApplied)

        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.asrMinutes)
        assertTrue(times.asrMinutes < times.maghribMinutes)
        assertTrue(times.maghribMinutes < times.ishaMinutes)

        assertEquals(90, times.ishaMinutes - times.maghribMinutes)
        assertTrue(times.fajrMinutes in (5 * 60 + 25)..(5 * 60 + 50))
        assertTrue(times.sunriseMinutes in (6 * 60 + 45)..(7 * 60 + 10))
        assertTrue(times.dhuhrMinutes in (12 * 60 + 15)..(12 * 60 + 35))
        assertTrue(times.maghribMinutes in (17 * 60 + 35)..(18 * 60 + 0))
    }

    @Test
    fun ummAlQuraUses120MinutesAfterMaghribInRamadan() {
        val makkah = presetPrayerCities.first { it.id == "makkah" }
        // Mid-Ramadan 1447 AH (March 5, 2026)
        assertTrue(PrayerCalculator.isEstimatedRamadan(2026, 3, 5))
        assertFalse(PrayerCalculator.isEstimatedRamadan(2026, 12, 31))

        val ramadanTimes = PrayerCalculator.calculateForCity(makkah, 2026, 3, 5)
        assertTrue(ramadanTimes.isRamadanRuleApplied)
        assertEquals(120, ramadanTimes.ishaMinutes - ramadanTimes.maghribMinutes)

        // Manual override works regardless of Gregorian date.
        val forcedNonRamadan = PrayerCalculator.calculateForCity(makkah, 2026, 3, 5, isRamadan = false)
        assertFalse(forcedNonRamadan.isRamadanRuleApplied)
        assertEquals(90, forcedNonRamadan.ishaMinutes - forcedNonRamadan.maghribMinutes)
    }

    @Test
    fun cairoUsesEgyptianMethodAndAdjustsForSummerDst() {
        val cairo = presetPrayerCities.first { it.id == "cairo" }
        assertEquals(CalculationMethod.EGYPTIAN, cairo.defaultMethod)

        val winter = PrayerCalculator.calculateForCity(cairo, 2026, 1, 15)
        val summer = PrayerCalculator.calculateForCity(cairo, 2026, 7, 15)

        assertEquals(2.0, winter.utcOffsetHours, 0.001)
        assertEquals(3.0, summer.utcOffsetHours, 0.001)
        assertEquals(CalculationMethod.EGYPTIAN, winter.method)

        // Under DST (UTC+3), Cairo Dhuhr in mid-July is ~13:01, not ~12:01.
        assertTrue(summer.dhuhrMinutes in (12 * 60 + 50)..(13 * 60 + 15))
        // In winter (UTC+2), Cairo Dhuhr in mid-January is ~12:05.
        assertTrue(winter.dhuhrMinutes in (11 * 60 + 55)..(12 * 60 + 15))
        // Egyptian Isha is 17.5° depression (~75-85 min after Maghrib in winter), not fixed 90 min.
        assertTrue(winter.ishaMinutes - winter.maghribMinutes in 70..86)
    }

    @Test
    fun londonAdjustsForBstAndHandlesHighLatitudeSummer() {
        val london = presetPrayerCities.first { it.id == "london" }
        assertEquals(CalculationMethod.MWL, london.defaultMethod)

        val winter = PrayerCalculator.calculateForCity(london, 2026, 1, 15)
        val summer = PrayerCalculator.calculateForCity(london, 2026, 6, 21)

        assertEquals(0.0, winter.utcOffsetHours, 0.001)
        assertEquals(1.0, summer.utcOffsetHours, 0.001)

        // Mid-June in London (BST): sunrise ~04:43, Dhuhr ~13:03, Maghrib ~21:21,
        // and high-latitude fallback keeps Fajr/Isha ordered and reasonable.
        assertTrue(summer.dhuhrMinutes in (12 * 60 + 50)..(13 * 60 + 15))
        assertTrue(summer.fajrMinutes < summer.sunriseMinutes)
        assertTrue(summer.maghribMinutes < summer.ishaMinutes)
        assertTrue(summer.fajrMinutes in (1 * 60 + 30)..(3 * 60 + 30))
    }

    @Test
    fun hanafiAsrIsLaterThanStandardAsr() {
        val madinah = presetPrayerCities.first { it.id == "madinah" }
        val standard = PrayerCalculator.calculateForCity(madinah, 2026, 6, 15, asrSchool = AsrSchool.STANDARD)
        val hanafi = PrayerCalculator.calculateForCity(madinah, 2026, 6, 15, asrSchool = AsrSchool.HANAFI)
        assertTrue(hanafi.asrMinutes > standard.asrMinutes + 30)
    }

    @Test
    fun qiblaBearingsAndUtcFormattingAreAccurate() {
        assertEquals(136.0, PrayerCalculator.qiblaBearingDegrees(30.0444, 31.2357), 2.0)
        assertEquals(176.0, PrayerCalculator.qiblaBearingDegrees(24.4672, 39.6111), 2.0)
        assertEquals(295.0, PrayerCalculator.qiblaBearingDegrees(-6.2088, 106.8456), 2.0)
        assertEquals(119.0, PrayerCalculator.qiblaBearingDegrees(51.5072, -0.1276), 2.0)

        val dist = PrayerCalculator.distanceToKaabaKm(24.4672, 39.6111)
        assertTrue(dist in 325.0..355.0)

        assertEquals("UTC+2", PrayerCalculator.formatUtcOffset(2.0))
        assertEquals("UTC+5:30", PrayerCalculator.formatUtcOffset(5.5))
        assertEquals("05:09", PrayerCalculator.formatMinutes(5 * 60 + 9))
        assertEquals("00:00", PrayerCalculator.formatMinutes(1440))
    }
}
