package com.sa4ac3n.umr.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalculatorTest {
    @Test
    fun makkahWinterPrayerTimesAreOrderedAndRealistic() {
        val times = PrayerCalculator.calculate(
            year = 2026,
            month = 12,
            day = 31,
            latitude = 21.4225,
            longitude = 39.8262,
            utcOffsetHours = 3.0
        )
        assertTrue(times.fajrMinutes < times.sunriseMinutes)
        assertTrue(times.sunriseMinutes < times.dhuhrMinutes)
        assertTrue(times.dhuhrMinutes < times.asrMinutes)
        assertTrue(times.asrMinutes < times.maghribMinutes)
        assertTrue(times.maghribMinutes < times.ishaMinutes)

        // Umm al-Qura convention: Isha is 90 minutes after Maghrib.
        assertEquals(90, times.ishaMinutes - times.maghribMinutes)

        // Makkah on Dec 31: Fajr ~05:38, Sunrise ~06:57, Dhuhr ~12:24, Maghrib ~17:48.
        assertTrue(times.fajrMinutes in (5 * 60 + 25)..(5 * 60 + 50))
        assertTrue(times.sunriseMinutes in (6 * 60 + 45)..(7 * 60 + 10))
        assertTrue(times.dhuhrMinutes in (12 * 60 + 15)..(12 * 60 + 35))
        assertTrue(times.maghribMinutes in (17 * 60 + 35)..(18 * 60 + 0))
    }

    @Test
    fun hanafiAsrIsLaterThanStandardAsr() {
        val standard = PrayerCalculator.calculate(2026, 6, 15, 24.4672, 39.6111, 3.0, AsrSchool.STANDARD)
        val hanafi = PrayerCalculator.calculate(2026, 6, 15, 24.4672, 39.6111, 3.0, AsrSchool.HANAFI)
        assertTrue(hanafi.asrMinutes > standard.asrMinutes + 30)
    }

    @Test
    fun qiblaBearingsMatchKnownCities() {
        // Cairo -> ~136° (SE)
        assertEquals(136.0, PrayerCalculator.qiblaBearingDegrees(30.0444, 31.2357), 2.0)
        // Madinah -> ~176° (nearly due South)
        assertEquals(176.0, PrayerCalculator.qiblaBearingDegrees(24.4672, 39.6111), 2.0)
        // Jakarta -> ~295° (WNW)
        assertEquals(295.0, PrayerCalculator.qiblaBearingDegrees(-6.2088, 106.8456), 2.0)
        // London -> ~119° (ESE)
        assertEquals(119.0, PrayerCalculator.qiblaBearingDegrees(51.5072, -0.1276), 2.0)

        // Distance from Madinah to Makkah is ~339 km straight-line.
        val dist = PrayerCalculator.distanceToKaabaKm(24.4672, 39.6111)
        assertTrue(dist in 325.0..355.0)
    }

    @Test
    fun formatsMinutesProperly() {
        assertEquals("05:09", PrayerCalculator.formatMinutes(5 * 60 + 9))
        assertEquals("00:00", PrayerCalculator.formatMinutes(1440))
    }

    @Test
    fun cairoOffsetFollowsDaylightSavingTime() {
        val cairo = presetPrayerCities.first { it.id == "cairo" }
        assertEquals(2.0, cairo.utcOffsetHours(2026, 1, 15), 0.0)
        assertEquals(3.0, cairo.utcOffsetHours(2026, 7, 15), 0.0)
        val london = presetPrayerCities.first { it.id == "london" }
        assertEquals(1.0, london.utcOffsetHours(2026, 7, 15), 0.0)
    }

    @Test
    fun ishaIsTwoHoursAfterMaghribInRamadan() {
        val times = PrayerCalculator.calculate(2027, 2, 15, 21.4225, 39.8262, 3.0, isRamadan = true)
        assertEquals(120, times.ishaMinutes - times.maghribMinutes)
    }

    @Test
    fun egyptianMethodHasEarlierFajrThanUmmAlQura() {
        val ummAlQura = PrayerCalculator.calculate(2026, 1, 15, 30.0444, 31.2357, 2.0)
        val egyptian = PrayerCalculator.calculate(
            2026, 1, 15, 30.0444, 31.2357, 2.0, method = PrayerMethod.EGYPTIAN
        )
        assertTrue(egyptian.fajrMinutes < ummAlQura.fajrMinutes)
    }
}
