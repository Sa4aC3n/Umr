package com.sa4ac3n.umr.prayer

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

const val KAABA_LATITUDE = 21.422487
const val KAABA_LONGITUDE = 39.826206

enum class AsrSchool { STANDARD, HANAFI }

/**
 * Standard regional prayer-time calculation conventions:
 * - UMM_AL_QURA: Fajr 18.5°, Isha +90 min after Maghrib (+120 min in Ramadan).
 * - EGYPTIAN: Egyptian General Authority of Survey — Fajr 19.5°, Isha 17.5°.
 * - MWL: Muslim World League — Fajr 18.0°, Isha 17.0°.
 * - SE_ASIA: JAKIM / KEMENAG / MUIS — Fajr 20.0°, Isha 18.0°.
 */
enum class CalculationMethod(
    @StringRes val labelRes: Int,
    val fajrAngleDeg: Double,
    val ishaAngleDeg: Double?,
    val ishaMinutesAfterMaghrib: Int?
) {
    UMM_AL_QURA(R.string.method_umm_al_qura, fajrAngleDeg = 18.5, ishaAngleDeg = null, ishaMinutesAfterMaghrib = 90),
    EGYPTIAN(R.string.method_egyptian, fajrAngleDeg = 19.5, ishaAngleDeg = 17.5, ishaMinutesAfterMaghrib = null),
    MWL(R.string.method_mwl, fajrAngleDeg = 18.0, ishaAngleDeg = 17.0, ishaMinutesAfterMaghrib = null),
    SE_ASIA(R.string.method_se_asia, fajrAngleDeg = 20.0, ishaAngleDeg = 18.0, ishaMinutesAfterMaghrib = null)
}

data class PrayerCity(
    val id: String,
    @StringRes val nameRes: Int,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val defaultMethod: CalculationMethod
)

val presetPrayerCities = listOf(
    PrayerCity("makkah", R.string.channel_makkah, 21.4225, 39.8262, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    PrayerCity("madinah", R.string.channel_madinah, 24.4672, 39.6111, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    PrayerCity("jeddah", R.string.city_jeddah, 21.4858, 39.1925, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    PrayerCity("riyadh", R.string.city_riyadh, 24.7136, 46.6753, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA),
    PrayerCity("cairo", R.string.city_cairo, 30.0444, 31.2357, "Africa/Cairo", CalculationMethod.EGYPTIAN),
    PrayerCity("istanbul", R.string.city_istanbul, 41.0082, 28.9784, "Europe/Istanbul", CalculationMethod.MWL),
    PrayerCity("jakarta", R.string.city_jakarta, -6.2088, 106.8456, "Asia/Jakarta", CalculationMethod.SE_ASIA),
    PrayerCity("kuala_lumpur", R.string.city_kuala_lumpur, 3.1390, 101.6869, "Asia/Kuala_Lumpur", CalculationMethod.SE_ASIA),
    PrayerCity("london", R.string.city_london, 51.5072, -0.1276, "Europe/London", CalculationMethod.MWL)
)

data class DailyPrayerTimes(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int,
    val utcOffsetHours: Double,
    val method: CalculationMethod,
    val isRamadanRuleApplied: Boolean
)

/**
 * Pure offline astronomical calculator supporting regional calculation methods,
 * dynamic IANA timezone/DST offsets, high-latitude angle-based fallback, and
 * Umm al-Qura's Ramadan 120-minute Isha interval.
 */
object PrayerCalculator {
    private const val SUNRISE_DEPRESSION_DEG = 0.833
    private const val UMM_AL_QURA_RAMADAN_ISHA_MIN = 120

    fun calculateForCity(
        city: PrayerCity,
        year: Int,
        month: Int,
        day: Int,
        method: CalculationMethod = city.defaultMethod,
        asrSchool: AsrSchool = AsrSchool.STANDARD,
        isRamadan: Boolean = isEstimatedRamadan(year, month, day)
    ): DailyPrayerTimes {
        val offsetHours = utcOffsetHoursForDate(city.timeZoneId, year, month, day)
        return calculate(
            year = year,
            month = month,
            day = day,
            latitude = city.latitude,
            longitude = city.longitude,
            utcOffsetHours = offsetHours,
            method = method,
            asrSchool = asrSchool,
            isRamadan = isRamadan
        )
    }

    fun calculate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        utcOffsetHours: Double,
        method: CalculationMethod = CalculationMethod.UMM_AL_QURA,
        asrSchool: AsrSchool = AsrSchool.STANDARD,
        isRamadan: Boolean = isEstimatedRamadan(year, month, day)
    ): DailyPrayerTimes {
        val jd = julianDay(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = normalizeDeg(357.529 + 0.98560028 * d)
        val q = normalizeDeg(280.459 + 0.98564736 * d)
        val l = normalizeDeg(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val raHours = normalizeHours(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val declDeg = asinDeg(sinDeg(e) * sinDeg(l))
        var eqtHours = q / 15.0 - raHours
        while (eqtHours > 12.0) eqtHours -= 24.0
        while (eqtHours < -12.0) eqtHours += 24.0

        val solarNoon = 12.0 + utcOffsetHours - longitude / 15.0 - eqtHours

        val sunriseOffset = hourAngleForDepression(SUNRISE_DEPRESSION_DEG, latitude, declDeg) ?: 6.0
        val sunriseHours = solarNoon - sunriseOffset
        val maghribHours = solarNoon + sunriseOffset
        val nightHours = (24.0 - (maghribHours - sunriseHours)).coerceIn(0.0, 24.0)

        val fajrAngleOffset = hourAngleForDepression(method.fajrAngleDeg, latitude, declDeg)
        val fajrHours = if (fajrAngleOffset != null) {
            solarNoon - fajrAngleOffset
        } else {
            // Angle-based high-latitude fallback when the sun never drops to fajrAngleDeg.
            sunriseHours - (method.fajrAngleDeg / 60.0) * nightHours
        }

        val dhuhrHours = solarNoon + 1.0 / 60.0
        val shadowFactor = if (asrSchool == AsrSchool.HANAFI) 2.0 else 1.0
        val asrHours = solarNoon + hourAngleForAsr(shadowFactor, latitude, declDeg)

        val ramadanRuleApplied = method == CalculationMethod.UMM_AL_QURA && isRamadan
        val ishaHours = when {
            method.ishaMinutesAfterMaghrib != null -> {
                val mins = if (ramadanRuleApplied) UMM_AL_QURA_RAMADAN_ISHA_MIN else method.ishaMinutesAfterMaghrib
                maghribHours + mins / 60.0
            }
            method.ishaAngleDeg != null -> {
                val ishaOffset = hourAngleForDepression(method.ishaAngleDeg, latitude, declDeg)
                if (ishaOffset != null) {
                    solarNoon + ishaOffset
                } else {
                    maghribHours + (method.ishaAngleDeg / 60.0) * nightHours
                }
            }
            else -> maghribHours + 1.5
        }

        return DailyPrayerTimes(
            fajrMinutes = hoursToMinutes(fajrHours),
            sunriseMinutes = hoursToMinutes(sunriseHours),
            dhuhrMinutes = hoursToMinutes(dhuhrHours),
            asrMinutes = hoursToMinutes(asrHours),
            maghribMinutes = hoursToMinutes(maghribHours),
            ishaMinutes = hoursToMinutes(ishaHours),
            utcOffsetHours = utcOffsetHours,
            method = method,
            isRamadanRuleApplied = ramadanRuleApplied
        )
    }

    /** Computes the actual UTC offset (including DST) for an IANA timezone on the given date. */
    fun utcOffsetHoursForDate(timeZoneId: String, year: Int, month: Int, day: Int): Double {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val utcNoon = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        return tz.getOffset(utcNoon.timeInMillis) / 3_600_000.0
    }

    fun formatUtcOffset(offsetHours: Double): String {
        val totalMinutes = (offsetHours * 60.0).roundToInt()
        val sign = if (totalMinutes >= 0) "+" else "-"
        val absMinutes = abs(totalMinutes)
        val hours = absMinutes / 60
        val mins = absMinutes % 60
        return if (mins == 0) "UTC$sign$hours" else "UTC$sign$hours:%02d".format(mins)
    }

    /**
     * Tabular Islamic calendar estimation of Hijri month (1..12, where Ramadan is 9).
     * Official Ramadan start/end depends on crescent sighting and may differ by ±1 day.
     */
    fun estimateHijriMonth(year: Int, month: Int, day: Int): Int {
        val jd = gregorianToJdn(year, month, day)
        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        val l1 = l0 - 10631 * n + 354
        val j = ((10985 - l1) / 5316) * ((50 * l1) / 17719) + (l1 / 5670) * ((43 * l1) / 15238)
        val l2 = l1 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        return (24 * l2) / 709
    }

    fun isEstimatedRamadan(year: Int, month: Int, day: Int): Boolean =
        estimateHijriMonth(year, month, day) == 9

    /** Great-circle initial bearing from (latitude, longitude) to the Ka'bah in degrees [0, 360). */
    fun qiblaBearingDegrees(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)
        val y = sin(deltaLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(deltaLambda)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    /** Great-circle Haversine distance to the Ka'bah in kilometers. */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2.0 * earthRadiusKm * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun formatMinutes(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return "%02d:%02d".format(h, m)
    }

    private fun gregorianToJdn(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /** Returns null if the sun does not reach the requested depression angle at this latitude/date. */
    private fun hourAngleForDepression(depressionDeg: Double, latDeg: Double, declDeg: Double): Double? {
        val cosH = (-sinDeg(depressionDeg) - sinDeg(latDeg) * sinDeg(declDeg)) /
            (cosDeg(latDeg) * cosDeg(declDeg))
        if (cosH < -1.0 || cosH > 1.0) return null
        return acosDeg(cosH) / 15.0
    }

    private fun hourAngleForAsr(shadowFactor: Double, latDeg: Double, declDeg: Double): Double {
        val angleRad = atan(1.0 / (shadowFactor + tan(Math.toRadians(abs(latDeg - declDeg)))))
        val sinAlt = sin(angleRad)
        val cosH = (sinAlt - sinDeg(latDeg) * sinDeg(declDeg)) /
            (cosDeg(latDeg) * cosDeg(declDeg))
        return acosDeg(cosH.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun hoursToMinutes(hours: Double): Int {
        val normalized = ((hours % 24.0) + 24.0) % 24.0
        return (normalized * 60.0).roundToInt() % 1440
    }

    private fun normalizeDeg(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
    private fun normalizeHours(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
    private fun sinDeg(deg: Double): Double = sin(deg * PI / 180.0)
    private fun cosDeg(deg: Double): Double = cos(deg * PI / 180.0)
    private fun asinDeg(x: Double): Double = asin(x) * 180.0 / PI
    private fun acosDeg(x: Double): Double = acos(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
}
